package io.github.digitalsmile.tavern.rules.fixture;

import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.replay.ReplayRecorder;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.function.Consumer;

/// Plays a match with uniformly random legal actions; the rules-level stand-in for the `:sim`
/// random agent.
public final class RandomPlay {

    /// A finished match and its replay.
    public record Played(GameState state, Replay replay) {
    }

    private RandomPlay() {
    }

    /// Plays the standard test decks with match seed `seed` and policy seed `policySeed`;
    /// `afterEach` sees the state after every action.
    public static Played play(Engine engine, long seed, long policySeed, Consumer<GameState> afterEach) {
        var setup = new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(), TestCards.standardDeck1());
        var recorder = new ReplayRecorder(setup);
        var state = engine.newMatch(setup).state();
        afterEach.accept(state);
        var policy = Pcg32.seeded(policySeed);
        while (!state.isOver()) {
            var legal = engine.legalActions(state);
            var action = legal.get(policy.nextInt(legal.size()));
            engine.apply(state, action);
            recorder.record(action);
            afterEach.accept(state);
        }
        return new Played(state, recorder.toReplay());
    }
}
