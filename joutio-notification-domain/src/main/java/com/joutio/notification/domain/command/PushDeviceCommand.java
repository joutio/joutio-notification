package com.joutio.notification.domain.command;

import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.NotificationPreferenceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushPlatform;
import com.joutio.notification.domain.model.PushToken;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

/** Les appareils d'un joueur inscrits au push, portés par ses préférences de notification. */
public sealed interface PushDeviceCommand {

    /** Inscrit une installation, ou change son jeton ; sans effet si elle a déjà ce jeton. */
    @Command
    record RegisterPushDeviceCommand(
            @TargetAggregateIdentifier NotificationPreferenceIdentifier preferenceId,
            PlayerIdentifier playerId,
            InstallationIdentifier installationId,
            PushToken token,
            PushPlatform platform,
            Instant registeredAt
    ) implements PushDeviceCommand {

        public static RegisterPushDeviceCommand of(PlayerIdentifier playerId,
                                                   InstallationIdentifier installationId,
                                                   PushToken token,
                                                   PushPlatform platform,
                                                   Instant registeredAt) {
            return new RegisterPushDeviceCommand(
                    NotificationPreferenceIdentifier.of(playerId),
                    playerId,
                    installationId,
                    token,
                    platform,
                    registeredAt);
        }
    }

    /** Retire une installation du joueur ; sans effet si elle n'est pas la sienne. */
    @Command
    record UnregisterPushDeviceCommand(
            @TargetAggregateIdentifier NotificationPreferenceIdentifier preferenceId,
            PlayerIdentifier playerId,
            InstallationIdentifier installationId,
            Instant unregisteredAt
    ) implements PushDeviceCommand {

        public static UnregisterPushDeviceCommand of(PlayerIdentifier playerId,
                                                     InstallationIdentifier installationId,
                                                     Instant unregisteredAt) {
            return new UnregisterPushDeviceCommand(
                    NotificationPreferenceIdentifier.of(playerId),
                    playerId,
                    installationId,
                    unregisteredAt);
        }
    }
}
