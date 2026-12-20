package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/// A match as data: ruleset, seed, both decks, the action list and a concession, if any (plan
/// section 4.1, ADR 0095). Because the engine is deterministic, this reproduces every state of the
/// match. A format 1 replay stored no ruleset and reads as [RuleSet#STANDARD].
///
/// @param rules     the ruleset the match was played under
/// @param seed      seed of the match PRNG
/// @param deck0     deck of player 0
/// @param deck1     deck of player 1
/// @param actions   actions in application order
/// @param conceded  the player who conceded after the last action, if one did
public record Replay(RuleSet rules, long seed, DeckList deck0, DeckList deck1, List<Action> actions,
                     OptionalInt conceded) {

    public Replay {
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(deck0, "deck0");
        Objects.requireNonNull(deck1, "deck1");
        actions = List.copyOf(actions);
        Objects.requireNonNull(conceded, "conceded");
        if (conceded.isPresent() && conceded.getAsInt() != 0 && conceded.getAsInt() != 1) {
            throw new IllegalArgumentException("no player " + conceded.getAsInt());
        }
    }

    /// A replay under the standard ruleset without a concession.
    public Replay(long seed, DeckList deck0, DeckList deck1, List<Action> actions) {
        this(RuleSet.STANDARD, seed, deck0, deck1, actions, OptionalInt.empty());
    }

    /// The match setup this replay starts from.
    public MatchSetup setup(CardCatalog catalog) {
        return new MatchSetup(rules, seed, deck0.resolve(catalog), deck1.resolve(catalog));
    }
}
