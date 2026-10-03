package io.github.digitalsmile.gwent.rules.replay;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// Collects the actions of a running match; record each action after `Engine.apply` accepted it.
public final class ReplayRecorder {

    private final long seed;
    private final DeckList deck0;
    private final DeckList deck1;
    private final List<Action> actions = new ArrayList<>();

    public ReplayRecorder(MatchSetup setup) {
        seed = setup.seed();
        deck0 = DeckList.of(setup.deck0());
        deck1 = DeckList.of(setup.deck1());
    }

    /// Appends an applied action.
    public void record(Action action) {
        actions.add(Objects.requireNonNull(action, "action"));
    }

    /// Number of recorded actions.
    public int size() {
        return actions.size();
    }

    /// The replay of everything recorded so far.
    public Replay toReplay() {
        return new Replay(seed, deck0, deck1, actions);
    }
}
