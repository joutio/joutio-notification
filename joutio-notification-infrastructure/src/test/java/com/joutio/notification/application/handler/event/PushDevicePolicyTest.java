package com.joutio.notification.application.handler.event;

import com.joutio.notification.domain.command.PushDeviceCommand.UnregisterPushDeviceCommand;
import com.joutio.notification.domain.event.PushDeviceEvent;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.model.PushDevice;
import com.joutio.notification.domain.model.PushPlatform;
import com.joutio.notification.domain.model.PushToken;
import com.joutio.notification.domain.port.out.PushDeviceRepositoryPort;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PushDevicePolicyTest {

    private static final Instant AT = Instant.parse("2026-12-15T10:00:00Z");
    private static final PlayerIdentifier ALICE = new PlayerIdentifier("alice");
    private static final PlayerIdentifier BOB = new PlayerIdentifier("bob");
    private static final InstallationIdentifier PHONE = new InstallationIdentifier("installation-0001");
    private static final InstallationIdentifier OLD_PHONE = new InstallationIdentifier("installation-0002");
    private static final PushToken TOKEN = new PushToken("ExponentPushToken[abc]");

    private final PushDeviceRepositoryPort devices = mock(PushDeviceRepositoryPort.class);
    private final CommandGateway commands = mock(CommandGateway.class);
    private final PushDevicePolicy policy = new PushDevicePolicy(devices, commands);

    @Test
    void registration_takesTheInstallationAndTheTokenFromTheirPreviousHolders() {
        when(devices.findByInstallationOrToken(PHONE, TOKEN)).thenReturn(List.of(
                new PushDevice(BOB, PHONE, TOKEN, PushPlatform.IOS, AT),
                new PushDevice(ALICE, OLD_PHONE, TOKEN, PushPlatform.IOS, AT),
                new PushDevice(ALICE, PHONE, TOKEN, PushPlatform.IOS, AT)));

        policy.on(new PushDeviceEvent.PushDeviceRegisteredEvent(ALICE, PHONE, TOKEN, PushPlatform.IOS, AT));

        verify(commands).send(UnregisterPushDeviceCommand.of(BOB, PHONE, AT));
        verify(commands).send(UnregisterPushDeviceCommand.of(ALICE, OLD_PHONE, AT));
        verifyNoMoreInteractions(commands);
    }
}
