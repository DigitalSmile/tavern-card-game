package io.github.digitalsmile.tavern.net.lobby;

import java.util.Objects;
import java.util.Optional;

/// One entrant as the lobby lists them to everyone (game-flow 7.5): a name and states, never the
/// identity's id (ADR 0198: the id is what takes a Seat) and never a Lineup's decks. A Character a Cup's
/// host added is always present and ready, its Lineup its own (ADR 0202).
///
/// @param name    the display name: a Character's English name
/// @param owner   whether they host the game
/// @param present whether they are connected
/// @param ready   whether they said they are ready
/// @param lineup  whether their Lineup is in
/// @param rating    their multiplayer rating, as they gave it (ADR 0200); a Character's calibrated Elo
/// @param character the Character's id; empty for a person
public record EntrantView(String name, boolean owner, boolean present, boolean ready, boolean lineup, int rating,
                          Optional<String> character) {

    public EntrantView {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(character, "character");
    }
}
