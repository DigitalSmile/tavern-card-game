package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.util.List;
import java.util.Objects;

/// A Cup a Run has played (game-flow 7.3, Cup result): its rules and seed, the entrants as they finished,
/// and the player's placing and Cup bonus; a Modern Cup's Pot as it was paid out (ADR 0185).
///
/// @param rules     how it was played
/// @param seed      its seed
/// @param standings the entrants' ids, the winner first
/// @param placing   where the player finished
/// @param bonus     the player's Cup bonus
/// @param pot       the Pot's cards to the entrants that won them; none without a Pot
public record FinishedCup(CupRules rules, long seed, List<String> standings, Placing placing, int bonus,
                          List<Transfer> pot) {

    public FinishedCup {
        Objects.requireNonNull(rules, "rules");
        standings = List.copyOf(standings);
        pot = List.copyOf(pot);
        Objects.requireNonNull(placing, "placing");
        if (bonus < 0) {
            throw new IllegalArgumentException("a negative bonus: " + bonus);
        }
    }
}
