package io.github.digitalsmile.gwent.rules.replay;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.List;
import java.util.Objects;

/// A match as data: seed + both decks + the action list (plan section 4.1). Because the engine
/// is deterministic, this reproduces every state of the match. The ruleset is not stored; the
/// replay is valid for the ruleset it was recorded with (format version 1: [RuleSet#STANDARD]).
///
/// @param seed     seed of the match PRNG
/// @param deck0    deck of player 0
/// @param deck1    deck of player 1
/// @param actions  actions in application order
public record Replay(long seed, DeckList deck0, DeckList deck1, List<Action> actions) {

    public Replay {
        Objects.requireNonNull(deck0, "deck0");
        Objects.requireNonNull(deck1, "deck1");
        actions = List.copyOf(actions);
    }

    /// The match setup this replay starts from.
    public MatchSetup setup(RuleSet rules, CardCatalog catalog) {
        return new MatchSetup(rules, seed, deck0.resolve(catalog), deck1.resolve(catalog));
    }
}
