package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.invariant.InvariantViolationException;

import java.util.Objects;

/// Re-applies a [Replay] from its setup, under its own ruleset, and reports the final state hash
/// (plan section 10: golden replays). Optionally checks the invariants after every action.
public final class ReplayRunner {

    private final Engine engine;
    private final CardCatalog catalog;

    public ReplayRunner(Engine engine, CardCatalog catalog) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    /// Runs the replay without invariant checks.
    ///
    /// @throws IllegalActionException if an action does not apply
    public ReplayResult run(Replay replay) {
        return run(replay, false);
    }

    /// Runs the replay; with `checkInvariants` every intermediate state is checked.
    ///
    /// @throws InvariantViolationException on a violation
    public ReplayResult run(Replay replay, boolean checkInvariants) {
        var match = engine.newMatch(replay.setup(catalog));
        var state = match.state();
        int events = match.events().size();
        if (checkInvariants) {
            InvariantChecker.requireValid(state);
        }
        for (var action : replay.actions()) {
            events += engine.apply(state, action).size();
            if (checkInvariants) {
                InvariantChecker.requireValid(state);
            }
        }
        if (replay.conceded().isPresent()) {
            events += engine.concede(state, replay.conceded().getAsInt()).size();
            if (checkInvariants) {
                InvariantChecker.requireValid(state);
            }
        }
        return new ReplayResult(state, state.hash(), events);
    }
}
