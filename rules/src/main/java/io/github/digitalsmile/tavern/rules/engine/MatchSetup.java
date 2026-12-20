package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.Objects;

/// Everything that defines a match besides the actions: ruleset, PRNG seed and both decks.
///
/// @param rules  ruleset
/// @param seed   seed of the match PRNG (coin flip, shuffles, mulligan reinsertion)
/// @param deck0  deck of player 0
/// @param deck1  deck of player 1
public record MatchSetup(RuleSet rules, long seed, Deck deck0, Deck deck1) {

    public MatchSetup {
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(deck0, "deck0");
        Objects.requireNonNull(deck1, "deck1");
    }
}
