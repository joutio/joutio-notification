package com.joutio.notification.application.handler.event;

import com.joutio.notification.application.service.PushDeliveryService;
import com.joutio.notification.domain.event.NotificationEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/** Met en file le push d'une notification créée, l'abandonne si elle est supprimée avant l'envoi. */
@Component
@ProcessingGroup("push-delivery")
@DisallowReplay
public class PushDeliveryHandler {

    private final PushDeliveryService delivery;

    public PushDeliveryHandler(PushDeliveryService delivery) {
        this.delivery = delivery;
    }

    @EventHandler
    public void on(NotificationEvent.NotificationCreatedEvent event) {
        delivery.enqueue(event);
    }

    @EventHandler
    public void on(NotificationEvent.NotificationDeletedEvent event) {
        delivery.cancel(event.notificationId());
    }
}
