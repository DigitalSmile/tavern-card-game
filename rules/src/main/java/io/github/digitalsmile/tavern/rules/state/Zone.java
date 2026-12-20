package io.github.digitalsmile.tavern.rules.state;

import java.util.Optional;

/// Zones a card instance can be in (plan section 4.2). Every instance is in exactly one zone
/// of exactly one side at any time; the ordinal is part of the state hash, so append new
/// constants at the end only.
public enum Zone {
    DECK,
    HAND,
    MELEE,
    RANGED,
    GRAVEYARD,
    BANISHED,
    /// Off-board slot of the leader ability and the stratagem until it is placed.
    COMMAND;

    /// Whether the zone is a board row.
    public boolean isRow() {
        return this == MELEE || this == RANGED;
    }

    /// The row this zone represents, empty for non-row zones.
    public Optional<Row> row() {
        return switch (this) {
            case MELEE -> Optional.of(Row.MELEE);
            case RANGED -> Optional.of(Row.RANGED);
            case DECK, HAND, GRAVEYARD, BANISHED, COMMAND -> Optional.empty();
        };
    }
}
