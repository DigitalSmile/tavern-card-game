package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/// Collects the actions of a running match; record each action after `Engine.apply` accepted it,
/// and a concession after `Engine.concede`.
public final class ReplayRecorder {

    private final RuleSet rules;
    private final long seed;
    private final DeckList deck0;
    private final DeckList deck1;
    private final List<Action> actions = new ArrayList<>();
    private OptionalInt conceded = OptionalInt.empty();

    public ReplayRecorder(MatchSetup setup) {
        rules = setup.rules();
        seed = setup.seed();
        deck0 = DeckList.of(setup.deck0());
        deck1 = DeckList.of(setup.deck1());
    }

    /// Appends an applied action.
    public void record(Action action) {
        if (conceded.isPresent()) {
            throw new IllegalStateException("the match was conceded");
        }
        actions.add(Objects.requireNonNull(action, "action"));
    }

    /// Notes that `player` conceded; nothing can follow.
    public void concede(int player) {
        if (conceded.isPresent()) {
            throw new IllegalStateException("the match was conceded");
        }
        conceded = OptionalInt.of(player);
    }

    /// Number of recorded actions.
    public int size() {
        return actions.size();
    }

    /// The replay of everything recorded so far.
    public Replay toReplay() {
        return new Replay(rules, seed, deck0, deck1, actions, conceded);
    }
}
