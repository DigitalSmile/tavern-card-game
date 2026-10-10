package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;

import java.util.List;
import java.util.Objects;

/// A Cup a Run has played (game-flow 7.3, Cup result): its rules and seed, the entrants as they finished,
/// and the player's placing and Cup bonus.
///
/// @param rules     how it was played
/// @param seed      its seed
/// @param standings the entrants' ids, the winner first
/// @param placing   where the player finished
/// @param bonus     the player's Cup bonus
public record FinishedCup(CupRules rules, long seed, List<String> standings, Placing placing, int bonus) {

    public FinishedCup {
        Objects.requireNonNull(rules, "rules");
        standings = List.copyOf(standings);
        Objects.requireNonNull(placing, "placing");
        if (bonus < 0) {
            throw new IllegalArgumentException("a negative bonus: " + bonus);
        }
    }
}
