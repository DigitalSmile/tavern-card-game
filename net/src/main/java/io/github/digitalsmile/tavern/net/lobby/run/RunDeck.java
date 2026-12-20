package io.github.digitalsmile.tavern.net.lobby.run;

import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.Objects;

/// A deck of a person's Lineup in a multiplayer `run`, as the host holds it now (ADR 0231): repaired after a Series
/// that took one of its cards, and flagged while a hole is left that the person must fill before their next Series.
///
/// @param id      the deck's id in the Lineup, which a repair names
/// @param name    its name
/// @param list    its cards
/// @param flagged whether it cannot be played until the person repairs it
public record RunDeck(String id, String name, DeckList list, boolean flagged) {

    public RunDeck {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(list, "list");
    }
}
