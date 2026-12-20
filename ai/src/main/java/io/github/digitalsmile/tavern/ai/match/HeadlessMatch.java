package io.github.digitalsmile.tavern.ai.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/// A whole match between two agents, headless: on the engine alone, with no Match Host, no Views and no
/// clock of its own. The Deck builder's trials, the calibration's round-robins and the Series played in the
/// background all play their Matches here.
///
/// The agents are made by the caller, so the caller decides who plays and from which seeds; whatever the
/// engine or an agent throws goes to the caller as well, who decides what a broken match counts. An agent
/// that [watches][Agent#watches()] hears every action applied, as on a Match Host.
public final class HeadlessMatch {

    private HeadlessMatch() {
    }

    /// How a match is played.
    ///
    /// @param cap    the most actions it applies: a match that has not ended by then stops unfinished
    /// @param copies whether an agent chooses on a copy of the state, as on a Match Host, rather than on the
    ///               state itself
    public record Options(int cap, boolean copies) {

        public Options {
            if (cap < 0) {
                throw new IllegalArgumentException("a negative cap: " + cap);
            }
        }

        /// The agents choose on the state itself, up to `cap` actions.
        public static Options onState(int cap) {
            return new Options(cap, false);
        }

        /// The agents choose on a copy of the state, up to `cap` actions.
        public static Options onCopies(int cap) {
            return new Options(cap, true);
        }
    }

    /// A match played as far as it went.
    ///
    /// @param setup   what it started from
    /// @param state   where it stopped: over, or the cap's number of actions in
    /// @param actions the actions applied, in order
    public record Played(MatchSetup setup, GameState state, List<Action> actions) {

        public Played {
            Objects.requireNonNull(setup, "setup");
            Objects.requireNonNull(state, "state");
            actions = List.copyOf(actions);
        }

        /// Whether the match ended within the cap.
        public boolean over() {
            return state.isOver();
        }

        /// The winner, player 0 or 1, or -1 for a draw; empty for a match that did not end.
        public OptionalInt winner() {
            return state.result().map(outcome -> OptionalInt.of(outcome.winner())).orElse(OptionalInt.empty());
        }

        /// The match as a replay: its setup and the actions applied.
        public Replay replay() {
            return new Replay(setup.rules(), setup.seed(), DeckList.of(setup.deck0()), DeckList.of(setup.deck1()),
                    actions, OptionalInt.empty());
        }
    }

    /// The match of `setup` on `engine`, `first` playing player 0 and `second` player 1, until it ends or
    /// `options`' cap of actions is applied.
    ///
    /// @throws RuntimeException whatever the engine or an agent throws
    public static Played play(Engine engine, MatchSetup setup, Agent first, Agent second, Options options) {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        var state = engine.newMatch(setup).state();
        var agents = new Agent[]{first, second};
        boolean watched = first.watches() || second.watches();
        var actions = new ArrayList<Action>();
        while (!state.isOver() && actions.size() < options.cap()) {
            var seen = options.copies() ? state.copy() : state;
            var action = agents[state.activePlayer()].choose(seen, engine.legalActions(state));
            var before = watched ? state.copy() : null;
            engine.apply(state, action);
            actions.add(action);
            for (var agent : agents) {
                if (agent.watches()) {
                    agent.observed(before, action, state);
                }
            }
        }
        return new Played(setup, state, actions);
    }
}
