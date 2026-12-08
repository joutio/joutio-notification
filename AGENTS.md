# AGENTS.md — joutio-notification

**Inbox par joueur** et préférences de notification, alimentées par les événements de domaine
des autres services. Package `com.joutio.notification`, base `joutio_notification`, port local
8093. Service headless : le BFF pousse et expose
([`docs/api/compte.md`](../../docs/api/compte.md#notifications)).

Lire : `../../AGENTS.md`, [`docs/backend/`](../../docs/backend/hexagonal.md).

## Agrégats

Chaque événement d'un agrégat servi porte l'**état entier** après le changement, à la version de son événement
(`AggregateLifecycle.getVersion()`) : le record de l'événement est celui que sert la requête.

- **`NotificationAggregate`** (id = `notificationId`), porte `Notification` ; événements scellés `NotificationEvent` :
  - `CreateNotificationCommand` (système) → `NotificationCreatedEvent` (champs à plat lus par le BFF, dont
    `actorPseudonym`, et `notification`) ; un signalement ne garde jamais son acteur ;
  - `MarkNotificationRead/UnreadCommand` (destinataire seulement) → `NotificationRead/UnreadEvent` ;
  - `ExpireNotificationCommand` (ingestion, sans effet si déjà expirée à cette date) → `NotificationExpiredEvent` ;
  - `AttachNotificationGameCommand` (ingestion) → `NotificationGameAttachedEvent` ;
  - `DeleteNotificationCommand` (destinataire seulement) → `NotificationDeletedEvent` (`notification()` nulle), puis
    `markDeleted()` ;
  - fan-out sans état : `MarkAllNotificationsReadCommand`, `DeleteAllNotificationsCommand`.
- **`NotificationInboxAggregate`** (`inbox:<userId>`) : les notifications non lues du joueur, comptées par
  `CountUnreadNotificationCommand` (idempotente, nomme sa notification) → `NotificationInboxChangedEvent` (état entier
  `NotificationInbox`). Envoyées par `NotificationInboxPolicy` (`@DisallowReplay`, sans état) sur la création, la
  lecture, la remise en non lue et la suppression d'une notification.
- **`NotificationPreferenceAggregate`** : `UpdateNotificationPreferenceCommand`
  (`CREATE_IF_MISSING`).
  - Catégories `FOLLOW|ROOM|REMATCH|QUESTION` réglables, activées par défaut. Un `CHALLENGE_RECEIVED` portant un
    `gameId` (revanche) relève de `REMATCH` (`NotificationType.category(gameId)`).
  - `ACCOUNT` est obligatoire et ignore les préférences.
  - Une notification d'une catégorie coupée n'est pas créée.
- Le BFF pousse `NotificationCreatedEvent` en STOMP, Web Push et push Expo.

## Ingestion (`NotificationIngestionHandler`, groupe `notification-ingestion`)

| Événement | Effet |
|---|---|
| `PlayerFollowedEvent` (player) | `FOLLOW` pour le joueur suivi |
| `RoomCreatedEvent` (`CHALLENGE`/`REMATCH`, salle `INVITED`) | `CHALLENGE_RECEIVED` pour l'invité (`gameId` d'origine et expiration 10 s si revanche) |
| `RoomRemindedEvent` `INVITATION` | invitation remplacée : l'ancienne supprimée, une nouvelle `CHALLENGE_RECEIVED` non lue (push) |
| `RoomRemindedEvent` `PRESENCE` | `WIZZ` : une entrée par salle, remplacée à chaque relance |
| `RoomAcceptedEvent` | invitation expirée ; `ROOM_ACCEPTED` pour le lanceur |
| `RoomDeclinedEvent` | invitation expirée ; `CHALLENGE_DECLINED` pour le lanceur |
| `RoomCancelledEvent` | invitation **supprimée** ; relance expirée |
| `RoomExpired/PurgedEvent` | invitation et relance expirées |
| `RoomEnteredEvent`, `RoomFailedEvent` | expirent la relance en attente |
| `RoomCompletedEvent` | relance expirée ; rattache le `gameId` aux `ROOM_ACCEPTED` (lien vers l'arène après la purge de la salle) |
| `QuestionReportedEvent` | `QUESTION_REPORTED` pour le créateur du sujet, **anonyme** (sans acteur) |
| `UserSuspendedEvent` | `ACCOUNT_SUSPENDED` (catégorie `ACCOUNT`) |
| `TopicUnpublishedAfterAccountDeletionEvent` | `TOPIC_DRAFTED` pour le propriétaire du sujet |

- Toutes les notifications de salle ont `sourceId = roomId`. Expirer et rattacher la partie passent par des commandes
  à l'agrégat, une par notification trouvée dans l'inbox (`findBySourceIdAndType`), jamais par une écriture directe
  du read model. Les autres événements de salle et l'appariement public ne vont pas dans l'inbox (temps réel
  seulement).
- **Idempotence** :
  - `notificationId = UUID(type:sourceId:userId)`, avec garde d'existence et contrainte unique
    `uq_notification_source` ;
  - une relecture postérieure à une suppression est ignorée (lecture de l'event store), sinon
    `AggregateStreamCreationException` empoisonnerait le processor.
- Chaque événement porte ses destinataires : aucun index de routage, aucune requête sortante.
- **Pseudonyme de l'acteur** : `ActorPseudonymProjection` copie les pseudonymes depuis les événements du profil
  (`PlayerProfileEvent`, table `actor_pseudonym`) ; l'ingestion le pose dans `CreateNotificationCommand`, et
  `NotificationCreatedEvent.actorPseudonym` donne au BFF le texte du push sans lecture. Seule copie d'un autre domaine
  admise ici ([ADR 0002 § 5](../../docs/backend/decisions/0002-vues-servies-bff-passerelle.md)) : sortie serveur sans
  client. Un signalement reste anonyme.
- **Suppression de compte** (`AccountDeletionHandler`) : inbox, boîte, préférences et pseudonyme du joueur, et les
  notifications dont il était l'acteur ; leurs agrégats (dont `inbox:<userId>` et l'agrégat de préférences) sont
  effacés de l'event store. Les destinataires ne comptent plus celles de ces notifications qui étaient non lues
  (`CountUnreadNotificationCommand`).

## Read models et ressources

Le `@QueryHandler` renvoie le record du domaine tel qu'il est stocké ; la projection émet ensuite chaque événement du
domaine en `EventEnvelope` ([ADR 0002](../../docs/backend/decisions/0002-vues-servies-bff-passerelle.md), avenant du
2026-12-03).

| Projection (groupe) | Table | Ressource |
|---|---|---|
| `NotificationProjection` (`notification-projection`) | `notification_entry` (ligne purgée à la suppression) | `notification` (`GetNotificationQuery`, clé `<userId>:<notificationId>`) → `Notification`, `null` si elle n'existe pas ou plus ou n'est pas au lecteur, puis `NotificationEvent` |
| `NotificationInboxProjection` (`notification-inbox-projection`) | `notification_inbox` | `notification-inbox` (`GetNotificationInboxQuery(userId)`) → `NotificationInbox { userId, unread, version }` (vide à la version -1 avant toute notification), puis `NotificationInboxEvent` |
| `NotificationPreferenceProjection` | `notification_preference_entry` | — |

Autres lectures : `GetNotificationsQuery` → `NotificationPage` de `Notification` (avec `first` et `last`), lue
une fois à l'ouverture de la boîte ; `GetNotificationPreferencesQuery`.

Contrats consommés : `joutio-player-domain`, `joutio-matchmaking-domain`, `joutio-theme-domain`,
`joutio-identity-domain`.

## Commandes

```bash
mvn -q -pl joutio-notification-domain test
mvn -pl joutio-notification-infrastructure test
```

## Pièges

- `NotificationIngestionHandler` vérifie qu'un agrégat existe par `NotificationEventStorePort` (adaptateur
  `NotificationEventStoreAdapter`), jamais par l'`EventStore` lui-même.
- Une notification effacée avec le compte de son acteur n'émet rien sur sa ressource `notification` : la page relue
  à l'ouverture la fait disparaître.
