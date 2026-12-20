package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.state.Zone;

/// Where an instance is, as far as hiding it goes: in a deck (hidden from both players), in a hand
/// (seen by its holder), or anywhere public (rows, graveyards, banished, the command zone).
enum Place {
    DECK,
    HAND,
    PUBLIC;

    static Place of(Zone zone) {
        return switch (zone) {
            case DECK -> DECK;
            case HAND -> HAND;
            case MELEE, RANGED, GRAVEYARD, BANISHED, COMMAND -> PUBLIC;
        };
    }
}
