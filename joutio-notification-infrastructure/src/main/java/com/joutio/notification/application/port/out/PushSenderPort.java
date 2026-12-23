package com.joutio.notification.application.port.out;

import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushOutcome;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Le service de push (Expo). */
@SecondaryPort
public interface PushSenderPort {

    PushOutcome send(PushDelivery delivery);

    PushOutcome receipt(String ticket);
}
