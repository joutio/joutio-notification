package com.joutio.notification.application.aggregate;

import com.joutio.notification.domain.command.NotificationPreferenceCommand;
import com.joutio.notification.domain.command.PushDeviceCommand;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.event.PushDeviceEvent;
import com.joutio.notification.domain.exception.NotificationProblems;
import com.joutio.notification.domain.identifier.NotificationPreferenceIdentifier;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import com.joutio.notification.domain.model.PushDevices;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventhandling.GenericEventMessage;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;

/**
 * Les préférences de notification d'un joueur : toutes les catégories sont actives tant qu'il ne les coupe pas, et
 * {@code ACCOUNT} ne se coupe pas. Elles portent aussi les appareils du joueur inscrits au push. Un fait par changement
 * réel.
 */
@Aggregate
public class NotificationPreferenceAggregate
        implements AggregateRoot<NotificationPreferenceAggregate, NotificationPreferenceIdentifier> {

    @AggregateIdentifier
    private NotificationPreferenceIdentifier preferenceId;
    private DisabledCategories disabled = DisabledCategories.none();
    private PushDevices devices = PushDevices.none();

    protected NotificationPreferenceAggregate() {
    }

    @Override
    public NotificationPreferenceIdentifier getId() {
        return preferenceId;
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(NotificationPreferenceCommand.DisableNotificationCategoryCommand command) {
        NotificationCategory category = command.category();
        if (!category.optional()) {
            throw new NotificationProblems.MandatoryCategoryProblem(category.name());
        }
        if (disabled.contains(category)) {
            return;
        }
        AggregateLifecycle.apply(new NotificationPreferenceEvent.NotificationCategoryDisabledEvent(
                command.playerId(),
                category,
                GenericEventMessage.clock.instant()));
    }

    /** Une catégorie jamais coupée est déjà active : rien à faire. */
    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(NotificationPreferenceCommand.EnableNotificationCategoryCommand command) {
        if (!disabled.contains(command.category())) {
            return;
        }
        AggregateLifecycle.apply(new NotificationPreferenceEvent.NotificationCategoryEnabledEvent(
                command.playerId(),
                command.category(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(PushDeviceCommand.RegisterPushDeviceCommand command) {
        if (devices.has(command.installationId(), command.token())) {
            return;
        }
        AggregateLifecycle.apply(new PushDeviceEvent.PushDeviceRegisteredEvent(
                command.playerId(),
                command.installationId(),
                command.token(),
                command.platform(),
                GenericEventMessage.clock.instant()));
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(PushDeviceCommand.UnregisterPushDeviceCommand command) {
        if (!devices.has(command.installationId())) {
            return;
        }
        AggregateLifecycle.apply(new PushDeviceEvent.PushDeviceUnregisteredEvent(
                command.playerId(),
                command.installationId(),
                GenericEventMessage.clock.instant()));
    }

    @EventSourcingHandler
    void on(NotificationPreferenceEvent.NotificationCategoryDisabledEvent event) {
        this.preferenceId = NotificationPreferenceIdentifier.of(event.playerId());
        this.disabled = disabled.with(event.category());
    }

    @EventSourcingHandler
    void on(NotificationPreferenceEvent.NotificationCategoryEnabledEvent event) {
        this.disabled = disabled.without(event.category());
    }

    @EventSourcingHandler
    void on(PushDeviceEvent.PushDeviceRegisteredEvent event) {
        this.preferenceId = NotificationPreferenceIdentifier.of(event.playerId());
        this.devices = devices.with(event.installationId(), event.token());
    }

    @EventSourcingHandler
    void on(PushDeviceEvent.PushDeviceUnregisteredEvent event) {
        this.devices = devices.without(event.installationId());
    }
}
