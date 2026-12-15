package com.joutio.notification.application.handler.event;

import com.joutio.identity.domain.event.UserEvent;
import com.joutio.notification.domain.command.PushDeviceCommand.UnregisterPushDeviceCommand;
import com.joutio.notification.domain.event.PushDeviceEvent;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.port.out.PushDeviceRepositoryPort;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Un appareil n'appartient qu'à un joueur : l'installation ou le jeton inscrits par un autre joueur (changement de
 * compte sur le téléphone) ou sous une autre installation (réinstallation) sont retirés à leur ancien titulaire. Un
 * compte suspendu perd ses appareils.
 */
@Component
@ProcessingGroup("push-device-policy")
@DisallowReplay
public class PushDevicePolicy {

    private final PushDeviceRepositoryPort devices;
    private final CommandGateway commands;

    public PushDevicePolicy(PushDeviceRepositoryPort devices, CommandGateway commands) {
        this.devices = devices;
        this.commands = commands;
    }

    @EventHandler
    public void on(PushDeviceEvent.PushDeviceRegisteredEvent event) {
        for (PushDevice holder : devices.findByInstallationOrToken(event.installationId(), event.token())) {
            if (holder.isOther(event.playerId(), event.installationId())) {
                unregister(holder, event);
            }
        }
    }

    @EventHandler
    public void on(UserEvent.UserSuspendedEvent event) {
        PlayerIdentifier player = new PlayerIdentifier(event.userId().value());
        for (PushDevice device : devices.findByPlayer(player)) {
            commands.send(UnregisterPushDeviceCommand.of(
                    device.playerId(),
                    device.installationId(),
                    event.suspendedAt()));
        }
    }

    private void unregister(PushDevice holder, PushDeviceEvent.PushDeviceRegisteredEvent event) {
        commands.send(UnregisterPushDeviceCommand.of(
                holder.playerId(),
                holder.installationId(),
                event.registeredAt()));
    }
}
