package com.joutio.notification.application.projection;

import com.joutio.notification.application.port.out.PushDeviceRepositoryPort;
import com.joutio.notification.domain.event.PushDeviceEvent;
import com.joutio.notification.domain.model.PushDevice;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Les appareils inscrits au push ({@code push_device}), une ligne par installation d'un joueur. */
@Component
@ProcessingGroup("push-device-projection")
public class PushDeviceProjection {

    private final PushDeviceRepositoryPort devices;

    public PushDeviceProjection(PushDeviceRepositoryPort devices) {
        this.devices = devices;
    }

    @EventHandler
    @Transactional
    public void on(PushDeviceEvent.PushDeviceRegisteredEvent event) {
        devices.save(new PushDevice(
                event.playerId(),
                event.installationId(),
                event.token(),
                event.platform(),
                event.registeredAt()));
    }

    @EventHandler
    @Transactional
    public void on(PushDeviceEvent.PushDeviceUnregisteredEvent event) {
        devices.delete(event.playerId(), event.installationId());
    }

    @ResetHandler
    @Transactional
    public void reset() {
        devices.deleteAll();
    }
}
