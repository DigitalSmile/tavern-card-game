package io.github.digitalsmile.tavern.profile.record;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// One Cup of a finished Run as the Record keeps it (game-flow 7.6: "finished Runs with final standings and
/// Score", ADR 0173). The Record does not know the Tournament's rules, so a preset Cup is kept by its word
/// (`tavern-cup`, `high-stakes`, `masters`): enough to show its name and to remember a won Masters (6.6).
///
/// @param preset    the preset's word; empty for a custom Cup
/// @param standings the entrants' ids as they finished, the winner first; the player's is `player`
/// @param place     where the player finished, from 1
/// @param bonus     the player's Cup bonus
public record RunCup(Optional<String> preset, List<String> standings, int place, int bonus) {

    /// The player's id in [#standings()].
    public static final String PLAYER = "player";

    public RunCup {
        Objects.requireNonNull(preset, "preset");
        standings = List.copyOf(standings);
        if (place < 1 || place > standings.size()) {
            throw new IllegalArgumentException("place " + place + " of " + standings.size());
        }
        if (bonus < 0) {
            throw new IllegalArgumentException("a negative bonus: " + bonus);
        }
    }

    /// Whether the player won it.
    public boolean won() {
        return place == 1;
    }

    /// The winner's id.
    public String winner() {
        return standings.getFirst();
    }
}
