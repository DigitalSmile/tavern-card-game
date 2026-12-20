package io.github.digitalsmile.tavern.rules.card;

/// Card types of the standalone game (plan section 3).
public enum CardType {
    UNIT,
    SPECIAL,
    ARTIFACT,
    STRATAGEM,
    LEADER_ABILITY;

    /// Whether a card of this type occupies a row slot when played.
    public boolean isBoardCard() {
        return this == UNIT || this == ARTIFACT;
    }
}
