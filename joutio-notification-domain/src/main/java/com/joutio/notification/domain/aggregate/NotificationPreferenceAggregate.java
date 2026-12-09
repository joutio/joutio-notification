package com.joutio.notification.domain.aggregate;

import com.joutio.notification.domain.command.NotificationPreferenceCommand;
import com.joutio.notification.domain.event.NotificationPreferenceEvent;
import com.joutio.notification.domain.exception.NotificationProblems;
import com.joutio.notification.domain.identifier.NotificationPreferenceIdentifier;
import com.joutio.notification.domain.model.DisabledCategories;
import com.joutio.notification.domain.model.NotificationCategory;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import org.jmolecules.ddd.types.AggregateRoot;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.CreationPolicy;

/**
 * Les préférences de notification d'un joueur : toutes les catégories sont actives tant qu'il ne les coupe pas, et
 * {@code ACCOUNT} ne se coupe pas. Un fait par changement réel.
 */
@Aggregate
public class NotificationPreferenceAggregate
        implements AggregateRoot<NotificationPreferenceAggregate, NotificationPreferenceIdentifier> {

    @AggregateIdentifier
    private NotificationPreferenceIdentifier preferenceId;
    private DisabledCategories disabled = DisabledCategories.none();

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
                command.disabledAt()));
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
                command.enabledAt()));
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
}
