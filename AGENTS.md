# AGENTS.md — joutio-notification

**Inbox par joueur** et préférences de notification, alimentées par les événements de domaine
des autres services. Package `com.joutio.notification`, base `joutio_notification`, port local
8093. Service headless : le BFF pousse et expose
([`docs/api/compte.md`](../../docs/api/compte.md#notifications)).

Lire : `../../AGENTS.md`, [`docs/backend/`](../../docs/backend/hexagonal.md).

## Agrégats

- **`NotificationAggregate`** :
  - `CreateNotificationCommand` (système) ;
  - `MarkNotificationRead/UnreadCommand` et `DeleteNotificationCommand` (destinataire seulement ;
    la suppression émet `NotificationDeletedEvent` puis `markDeleted()`) ;
  - fan-out sans état : `MarkAllNotificationsReadCommand`, `DeleteAllNotificationsCommand`.
- **`NotificationPreferenceAggregate`** : `UpdateNotificationPreferenceCommand`
  (`CREATE_IF_MISSING`).
  - Catégories `FOLLOW|ROOM|REMATCH|QUESTION` réglables, activées par défaut. Un `CHALLENGE_RECEIVED` portant un
    `gameId` (revanche) relève de `REMATCH` (`NotificationType.category(gameId)`).
  - `ACCOUNT` est obligatoire et ignore les préférences.
  - Une notification d'une catégorie coupée n'est pas créée.
- Le service publie `NotificationCreatedEvent`, que le BFF pousse en STOMP, Web Push et push Expo.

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

- Toutes les notifications de salle ont `sourceId = roomId`. Les autres événements de salle et
  l'appariement public ne vont pas dans l'inbox (temps réel seulement).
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
  client. Un signalement reste anonyme. La suppression d'un compte efface aussi les notifications dont il était
  l'acteur.

## Lectures fournies

- `GetNotificationsQuery` : page de `NotificationResponse` (`NotificationPageResponse`, avec `first` et `last`), relue
  à l'ouverture de la boîte ;
- `GetUnreadNotificationsQuery` : ressource `unread-notifications` du catalogue (pastille),
  `UnreadNotificationsResponse { userId, count, version }`, valeur entière émise par `UnreadNotifications` au commit de
  chaque changement de l'inbox ; version = compteur `unread_notifications_version`, effacé avec le compte, qui
  n'émet plus rien ;
- `GetNotificationPreferencesQuery`.

Read models `notification_entry` et `notification_preference_entry`.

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
