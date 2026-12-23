# AGENTS.md — joutio-notification

**Inbox par joueur** et préférences de notification, tirées des faits des autres services. Package
`com.joutio.notification`, base `joutio_notification`, port local 8093. Service headless : le BFF relaie et expose
([`docs/api/compte.md`](../../docs/api/compte.md#notifications)) ; le service envoie lui-même le push mobile (Expo).

Lire : `../../AGENTS.md`, [`docs/backend/`](../../docs/backend/hexagonal.md),
[ADR 0004](../../docs/backend/decisions/0004-modelisation-ddd.md).

## Agrégats (ADR 0004)

Les événements sont des faits : aucun ne porte l'état servi. Les identifiants sont typés (`domain/identifier`). Les
commandes ne portent pas d'instant : le handler le fixe (`GenericEventMessage.clock`) ; seule l'échéance métier
`expiresAt` d'une notification voyage dans `CreateNotificationCommand`.

- **`NotificationAggregate`** (`NotificationIdentifier` = UUID de `type:source:destinataire`, plus l'instant pour une
  source qui se répète : relance, dépublication) :
  - `CreateNotificationCommand` (ingestion) → `NotificationCreatedEvent` (`actor` = `ActorSnapshot { playerId,
    pseudonym? }`, figé pour le push) ; un type anonyme (`QUESTION_REPORTED`) avec un acteur est refusé ;
  - `MarkNotificationReadCommand`, `DeleteNotificationCommand` (destinataire seulement,
    `NotNotificationRecipientProblem`) → `NotificationRead/DeletedEvent`, puis `markDeleted()` ;
  - `ExpireNotificationCommand` (sans effet si son échéance est déjà passée) ;
  - fan-out sans état (`NotificationCommandService`) : `MarkAllNotificationsReadCommand`, `DeleteAllNotificationsCommand`.
- **`NotificationPreferenceAggregate`** (`notification-preference:<joueur>`, `CREATE_IF_MISSING`) :
  `Enable/DisableNotificationCategoryCommand` → `NotificationCategoryEnabled/DisabledEvent`, seulement si l'état change ;
  `ACCOUNT` ne se coupe pas (`MandatoryCategoryProblem`). Catégories `FOLLOW|ROOM|REMATCH|QUESTION` actives par
  défaut ; un `CHALLENGE_RECEIVED` portant un `gameId` (revanche) relève de `REMATCH`.
  Il porte aussi les **appareils push** du joueur (`PushDevices` : installation → `PushToken` Expo) :
  `RegisterPushDeviceCommand` → `PushDeviceRegisteredEvent` (sans effet si même installation et même jeton),
  `UnregisterPushDeviceCommand` → `PushDeviceUnregisteredEvent` (sans effet si l'installation est absente) ; jeton
  invalide : `InvalidPushTokenProblem`. Actions du BFF `PUT`/`DELETE /api/me/push-devices/{installationId}`.
- Types obligatoires (ignorent les préférences) : `ACCOUNT_SUSPENDED`, `TOPIC_UNPUBLISHED`.
- Le BFF pousse chaque notification créée, assemblée, sur `/user/queue/notifications` pour les toasts (requête
  d'abonnement `WatchNotificationsQuery`, sans groupe Kafka côté BFF) ; le push Expo part d'ici ([ci-dessous](#push-expo)).

## Ingestion (`NotificationIngestionHandler`, groupe `notification-ingestion`)

| Événement | Effet |
|---|---|
| `PlayerFollowedEvent` (player) | `FOLLOW` pour le joueur suivi (source = le suiveur) |
| `ChallengeIssuedEvent` (matchmaking) | `CHALLENGE_RECEIVED` pour l'adversaire (`gameId` d'origine si revanche, échéance du défi) |
| `ChallengeRemindedEvent` | l'invitation précédente supprimée, une nouvelle `CHALLENGE_RECEIVED` non lue (push) |
| `ChallengeAcceptedEvent` | invitation expirée |
| `ChallengeRoomOpenedEvent` | `CHALLENGE_ACCEPTED` pour le lanceur, une fois le salon ouvert |
| `ChallengeDeclinedEvent` | invitation expirée ; `CHALLENGE_DECLINED` pour le lanceur |
| `ChallengeCancelledEvent` | invitation **supprimée** (le client ferme sa modale) |
| `ChallengeExpired/PurgedEvent` | invitation expirée |
| `RoomRemindedEvent` (matchmaking) | le `WIZZ` précédent supprimé, un nouveau |
| `RoomEnteredEvent` | expire le `WIZZ` du joueur entré |
| `RoomCompleted/Cancelled/Expired/Failed/PurgedEvent` | `WIZZ` expiré |
| `QuestionReportedEvent` (theme) | `QUESTION_REPORTED` pour le créateur du sujet, **anonyme** |
| `TopicUnpublishedEvent` (theme) | `TOPIC_UNPUBLISHED` avec son motif (`NOT_ENOUGH_QUESTIONS`, `ACCOUNT_DELETION`) si ce n'est pas le créateur qui l'a décidé |
| `UserSuspendedEvent` (identity) | `ACCOUNT_SUSPENDED` (source = la suspension) |

- Notifications de défi : `sourceId = challengeId` ; de salle (`WIZZ`) : `sourceId = roomId`. Expirer et supprimer
  passent par une commande par
  notification trouvée (`findBySource`), jamais par une écriture du read model.
- **Idempotence** : identifiant tiré de la source, garde du read model puis de l'event store
  (`NotificationEventStorePort`) pour une notification déjà supprimée.
- **Pseudonyme de l'acteur** : `ActorPseudonymProjection` copie `PlayerProfileCreatedEvent` et
  `PlayerPseudonymUpdatedEvent` (table `actor_pseudonym`) ; seule copie d'un autre domaine admise ici (sortie serveur
  sans client).
- **Suppression de compte** (`AccountDeletionHandler`, ports et requêtes dérivées) : ses notifications, celles dont il
  était l'acteur, sa boîte, ses préférences, ses appareils, ses livraisons push et son pseudonyme ; les boîtes des autres destinataires sont recomptées ;
  les agrégats sont effacés de l'event store.

## Push Expo

- `PushDeviceProjection` (`push-device-projection`) tient la table `push_device` (clé `joueur:installation`).
- `PushDevicePolicy` (`push-device-policy`, `@DisallowReplay`) : une installation ou un jeton inscrits par un autre
  joueur lui sont retirés (un appareil n'appartient qu'à un joueur) ; `UserSuspendedEvent` retire tous les appareils
  du joueur.
- `PushDeliveryHandler` (`push-delivery`, `@DisallowReplay`) : `NotificationCreatedEvent` d'un type poussé
  (`CHALLENGE_RECEIVED`, `WIZZ`, `PushRules`) met une livraison par appareil dans `push_delivery` ;
  `NotificationDeletedEvent` annule celles pas encore envoyées.
- `PushDeliveryService`, appelé par `PushDeliveryScheduler` (`joutio.push.expo.poll-interval`, 2 s) : réserve une
  livraison (`SKIP LOCKED`, bail 60 s), vérifie à l'envoi l'appareil (même jeton, inscrit avant la notification) et la
  préférence, envoie par `ExpoPushAdapter`, relit le reçu 15 min plus tard ; 5 essais avec recul exponentiel ; un
  jeton invalide désinscrit l'appareil par commande. Purge des livraisons de plus de 7 jours, une fois par jour.
- Désactivé par défaut : `joutio.push.expo.enabled` (`JOUTIO_EXPO_PUSH_ENABLED`), jeton d'accès
  `JOUTIO_EXPO_PUSH_ACCESS_TOKEN` (sécurité renforcée d'Expo). Validation sur appareil :
  `mobile-applications/joutio-mobile/docs/push-notifications.md`.

## Read models et lectures

| Projection (groupe) | Table | Ressource |
|---|---|---|
| `NotificationProjection` (`notification-projection`) | `notification_entry` (ligne purgée à la suppression), `notification_inbox` | `GetNotificationInboxQuery` → `NotificationInbox` (version -1 vide), puis poussée entière à chaque changement (pastille de la coque, signal `NOTIFICATIONS` du fil du BFF) ; chaque `NotificationCreatedEvent` poussé à `WatchNotificationsQuery(recipientId)`, veille des toasts du BFF (aucune valeur initiale) |
| `NotificationPreferencesProjection` (`notification-preferences-projection`) | `notification_preferences` (`disabled` en jsonb) | `GetNotificationPreferencesQuery` → `NotificationPreferences` (version -1 avant tout changement), lecture ponctuelle ; chaque changement est poussé entier à `WatchNotificationPreferencesQuery(playerId)`, veille du fil du BFF (aucune valeur initiale) |
| `ActorPseudonymProjection` (`actor-pseudonym-projection`) | `actor_pseudonym` | — |

- La boîte est **recomptée** (`NotificationInboxCounter`, `countUnread` dérivé) après chaque fait, dans le groupe
  ordonné de `NotificationProjection` : version de la ligne, +1 seulement si le compte change.
- `SearchNotificationsQuery(recipientId, SearchRequest)` → `SearchResponse<Notification>` (filtre `unread`, la plus
  récente d'abord, destinataire imposé par l'adaptateur).

Contrats consommés : `joutio-player-domain`, `joutio-matchmaking-domain`, `joutio-theme-domain`,
`joutio-identity-domain`.

## Commandes

```bash
mvn -q -pl joutio-notification-domain install
mvn -pl joutio-notification-infrastructure test   # Testcontainers PostgreSQL, ArchUnit
```

## Pièges

- Vérifier qu'un agrégat existe par `NotificationEventStorePort`, jamais par l'`EventStore` lui-même.
- Une notification effacée avec le compte de son acteur n'émet rien : la boîte relue la fait disparaître.
- Repository : requêtes dérivées seulement (`DerivedQueriesTest`). La réservation d'une livraison est une requête dérivée
  verrouillée (`@Lock(PESSIMISTIC_WRITE)` et `jakarta.persistence.lock.timeout = -2`, soit `SKIP LOCKED`), dans une
  transaction.
