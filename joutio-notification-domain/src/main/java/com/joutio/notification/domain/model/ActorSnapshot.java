package com.joutio.notification.domain.model;

import com.joutio.notification.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * L'auteur d'une notification, figé à sa création : son id, et son pseudonyme pour le texte du push ({@code null} tant
 * que player ne l'a pas fait connaître).
 */
public record ActorSnapshot(PlayerIdentifier playerId, @Nullable ActorPseudonym pseudonym) implements ValueObject {
}
