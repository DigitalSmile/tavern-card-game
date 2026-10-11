package io.github.digitalsmile.gwent.net.lobby;

import java.util.Objects;

/// One entrant as the lobby lists them to everyone (game-flow 7.5): a name and states, never the
/// identity's id (ADR 0198: the id is what takes a Seat) and never a Lineup's decks.
///
/// @param name    the display name
/// @param owner   whether they host the game
/// @param present whether they are connected
/// @param ready   whether they said they are ready
/// @param lineup  whether their Lineup is in
/// @param rating  their multiplayer rating, as they gave it (ADR 0200)
public record EntrantView(String name, boolean owner, boolean present, boolean ready, boolean lineup, int rating) {

    public EntrantView {
        Objects.requireNonNull(name, "name");
    }
}
