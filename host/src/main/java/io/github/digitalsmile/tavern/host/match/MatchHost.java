package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.host.clock.Timeout;
import io.github.digitalsmile.tavern.host.match.Verdict.Applied;
import io.github.digitalsmile.tavern.host.match.Verdict.Rejected;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Occupant;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Redactor;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.replay.ReplayRecorder;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/// One match behind the Intent / View boundary (game-flow section 8, ADR 0093): it owns the state,
/// applies a Seat's [Intent] when it is legal and rejects it otherwise, answers both Seats and the
/// spectators with their [View] of every step, and records the replay.
///
/// Character Seats are run by the host itself ([#step()]), or worked out elsewhere through
/// [#deliberation()] and [#decide] (a screen keeps its thread free, ADR 0094); a [PlayerOccupant] is
/// prompted and answers at once or later through [#submit(Intent)]. Views are made only for the
/// viewers someone takes them for: a player at a Seat or a watcher. In-process and single-threaded:
/// the owner calls it from one thread.
public final class MatchHost {

    /// The stream of the timeouts' random picks, apart from the aliases'.
    private static final long TIMEOUT_STREAM = 0x74696d656f7574L;

    private final Engine engine;
    private final Map<Seat, Occupant> occupants;
    private final Map<Viewer, List<Consumer<View>>> watchers;
    private final Audit audit;
    private final boolean verifyViews;
    private final Redactor redactor;
    private final ReplayRecorder recorder;
    private final GameState state;
    private final Pcg32 timeouts;
    private int sequence;
    private boolean prompted;

    private MatchHost(Builder builder) {
        engine = builder.engine;
        occupants = new EnumMap<>(builder.occupants);
        watchers = new EnumMap<>(Viewer.class);
        builder.watchers.forEach((viewer, list) -> watchers.put(viewer, List.copyOf(list)));
        audit = builder.audit;
        verifyViews = builder.verifyViews;
        var served = EnumSet.noneOf(Viewer.class);
        served.addAll(watchers.keySet());
        occupants.forEach((seat, occupant) -> {
            if (occupant instanceof PlayerOccupant) {
                served.add(seat.viewer());
            }
        });
        redactor = new Redactor(builder.setup, builder.viewSeed, served);
        recorder = new ReplayRecorder(builder.setup);
        timeouts = Pcg32.seeded(builder.viewSeed, TIMEOUT_STREAM);
        var opening = engine.newMatch(builder.setup);
        state = opening.state();
        audit.check(state);
        publish(redactor.open(opening.events(), state));
        for (var action : builder.resume) {
            try {
                apply(action);
            } catch (IllegalActionException e) {
                throw new IllegalArgumentException("the saved match does not go on at action " + recorder.size()
                        + ": " + e.reason(), e);
            }
        }
    }

    /// A host for `setup` run by `engine`; both Seats must be filled before [Builder#start()].
    public static Builder builder(Engine engine, MatchSetup setup) {
        return new Builder(engine, setup);
    }

    /// Applies `intent` if its Seat is player-controlled and to act, and its action is legal.
    public Verdict submit(Intent intent) {
        Objects.requireNonNull(intent, "intent");
        if (over()) {
            return new Rejected("the match is over");
        }
        if (intent.seat() != toAct()) {
            return new Rejected(intent.seat() + " is not to act");
        }
        if (!(occupants.get(intent.seat()) instanceof PlayerOccupant)) {
            return new Rejected(intent.seat() + " is controlled by AI");
        }
        var real = redactor.toReal(intent.action(), pending());
        if (real.isEmpty()) {
            return new Rejected("no card has the alias in " + intent.action());
        }
        try {
            apply(real.get());
        } catch (IllegalActionException e) {
            return new Rejected(e.reason());
        }
        return new Applied(sequence - 1);
    }

    /// Hands a player's Seat to `agent` at the current position. The replay, View sequence and any
    /// deliberation for the other Seat stay valid. View subscribers registered with the builder
    /// still receive their Views. Stop any active [#pondering()] before the handoff.
    public void handOffToAi(Seat seat, Agent agent) {
        Objects.requireNonNull(seat, "seat");
        if (over() || !(occupants.get(seat) instanceof PlayerOccupant)) {
            throw new IllegalStateException("only a player in an unfinished match can hand off to AI");
        }
        occupants.put(seat, new CharacterOccupant(agent));
        if (seat == toAct()) {
            prompted = false;
        }
    }

    /// `seat` gives the match up (ADR 0095): any Seat, whoever is to act; the other wins, and the
    /// replay ends with the concession.
    public Verdict concede(Seat seat) {
        Objects.requireNonNull(seat, "seat");
        if (over()) {
            return new Rejected("the match is over");
        }
        var events = engine.concede(state, seat.player());
        recorder.concede(seat.player());
        prompted = false;
        audit.check(state);
        publish(redactor.redact(events, state));
        return new Applied(sequence - 1);
    }

    /// `seat`'s time ran out (ADR 0198): the host plays [Timeout]'s action for it. Rejected unless
    /// `seat` is a player who is to act and was prompted.
    public Verdict timeout(Seat seat) {
        Objects.requireNonNull(seat, "seat");
        if (over()) {
            return new Rejected("the match is over");
        }
        if (seat != toAct() || !(occupants.get(seat) instanceof PlayerOccupant) || !prompted) {
            return new Rejected(seat + " is not asked to act");
        }
        apply(Timeout.action(engine.legalActions(state), timeouts));
        return new Applied(sequence - 1);
    }

    /// The decision of the Character to act, to be worked out anywhere; empty when the match is over
    /// or a player is to act.
    public Optional<Deliberation> deliberation() {
        if (over() || !(occupants.get(toAct()) instanceof CharacterOccupant(var agent))) {
            return Optional.empty();
        }
        var copy = state.copy();
        var legal = engine.legalActions(state);
        return Optional.of(new Deliberation(toAct(), sequence - 1, () -> agent.choose(copy, legal)));
    }

    /// A Character thinking ahead while a player is to act (ADR 0106); empty when the match is over, a
    /// Character is to act, or no Character ponders.
    public Optional<Pondering> pondering() {
        if (over() || !(occupants.get(toAct()) instanceof PlayerOccupant)) {
            return Optional.empty();
        }
        for (var seat : Seat.values()) {
            if (occupants.get(seat) instanceof CharacterOccupant(var agent) && agent.watches()) {
                var copy = state.copy();
                return Optional.of(new Pondering(seat, sequence - 1, stop -> agent.ponder(copy, seat.player(), stop)));
            }
        }
        return Optional.empty();
    }

    /// The Characters' agents that follow the match action by action.
    private List<Agent> watching() {
        var agents = new ArrayList<Agent>(2);
        for (var occupant : occupants.values()) {
            if (occupant instanceof CharacterOccupant(var agent) && agent.watches()) {
                agents.add(agent);
            }
        }
        return agents;
    }

    /// Applies the answer to `deliberation`: `action` names the real cards, as the Character saw them.
    /// Rejected when a step was applied since, or when the action is not legal.
    public Verdict decide(Deliberation deliberation, Action action) {
        Objects.requireNonNull(action, "action");
        if (over() || deliberation.sequence() != sequence - 1 || deliberation.seat() != toAct()
                || !(occupants.get(deliberation.seat()) instanceof CharacterOccupant)) {
            return new Rejected("the deliberation is stale");
        }
        try {
            apply(action);
        } catch (IllegalActionException e) {
            return new Rejected(e.reason());
        }
        return new Applied(sequence - 1);
    }

    /// Lets the Seat to act decide if it can now: a Character always, a player when its prompt is
    /// answered at once. Returns whether an action was applied; false when the match is over or a
    /// player was prompted and answers later.
    public boolean step() {
        if (over()) {
            return false;
        }
        var seat = toAct();
        return switch (occupants.get(seat)) {
            case CharacterOccupant _ -> {
                var deliberation = deliberation().orElseThrow();
                apply(deliberation.search().get());
                yield true;
            }
            case PlayerOccupant player -> {
                if (prompted) {
                    yield false;
                }
                prompted = true;
                var legal = engine.legalActions(state).stream().map(action -> redactor.toView(action, pending())).toList();
                yield player.act(new Prompt(seat, sequence - 1, legal))
                        .map(action -> submit(new Intent(seat, action)) instanceof Applied)
                        .orElse(false);
            }
        };
    }

    /// Steps until the match is over, a player answers later, or `limit` actions were applied in
    /// this call. Returns the number applied.
    public int run(int limit) {
        int applied = 0;
        while (applied < limit && step()) {
            applied++;
        }
        return applied;
    }

    /// The Seat to act; meaningless once the match is over.
    public Seat toAct() {
        return Seat.of(state.activePlayer());
    }

    public boolean over() {
        return state.isOver();
    }

    /// The match's phase: a mulligan, the turns, or over.
    public Phase phase() {
        return state.phase();
    }

    /// The result once the match is over.
    public Optional<Outcome> result() {
        return state.result();
    }

    /// The round being played (the last one once over).
    public int round() {
        return state.round();
    }

    /// Number of applied Intents.
    public int applied() {
        return recorder.size();
    }

    /// The stable hash of the real state, to compare a replay with.
    public long hash() {
        return state.hash();
    }

    /// Seed, decks and every applied action so far, in real ids.
    public Replay replay() {
        return recorder.toReplay();
    }

    private Optional<ChoiceKind> pending() {
        return state.pendingChoice().map(PendingChoice::kind);
    }

    private void apply(Action action) {
        var watching = watching();
        var before = watching.isEmpty() ? null : state.copy();
        List<Event> events = engine.apply(state, action);
        for (var agent : watching) {
            agent.observed(before, action, state);
        }
        recorder.record(action);
        prompted = false;
        audit.check(state);
        publish(redactor.redact(events, state));
    }

    private void publish(Map<Viewer, View> views) {
        if (verifyViews) {
            redactor.verify(state).ifPresent(difference -> {
                throw new IllegalStateException("the views lost track of a card: " + difference);
            });
        }
        sequence++;
        for (var seat : Seat.values()) {
            if (occupants.get(seat) instanceof PlayerOccupant player) {
                player.see(views.get(seat.viewer()));
            }
        }
        watchers.forEach((viewer, list) -> list.forEach(watcher -> watcher.accept(views.get(viewer))));
    }

    /// Fills the Seats and the watchers, then starts the match.
    public static final class Builder {

        private final Engine engine;
        private final MatchSetup setup;
        private final Map<Seat, Occupant> occupants = new EnumMap<>(Seat.class);
        private final Map<Viewer, List<Consumer<View>>> watchers = new EnumMap<>(Viewer.class);
        private Audit audit = _ -> {
        };
        private boolean verifyViews;
        private long viewSeed;
        private List<Action> resume = List.of();

        private Builder(Engine engine, MatchSetup setup) {
            this.engine = Objects.requireNonNull(engine, "engine");
            this.setup = Objects.requireNonNull(setup, "setup");
        }

        /// Puts `occupant` at `seat`.
        public Builder seat(Seat seat, Occupant occupant) {
            occupants.put(Objects.requireNonNull(seat, "seat"), Objects.requireNonNull(occupant, "occupant"));
            return this;
        }

        /// Also hands `viewer`'s View of every step to `watcher`: a spectator, a log, a test.
        public Builder watch(Viewer viewer, Consumer<View> watcher) {
            watchers.computeIfAbsent(Objects.requireNonNull(viewer, "viewer"), _ -> new ArrayList<>())
                    .add(Objects.requireNonNull(watcher, "watcher"));
            return this;
        }

        /// Seed of the View aliases. A real game draws it from a secure source; a test or the sim
        /// fixes it to repeat a match's Views.
        public Builder viewSeed(long seed) {
            viewSeed = seed;
            return this;
        }

        /// Runs `audit` on the real state after the start and after every applied Intent.
        public Builder audit(Audit audit) {
            this.audit = Objects.requireNonNull(audit, "audit");
            return this;
        }

        /// Checks after every step that the redactor still follows every card (the sim's fuzzing).
        public Builder verifyViews(boolean verify) {
            verifyViews = verify;
            return this;
        }

        /// Plays `actions` (real ids, a saved match's replay) right after the opening, as the Seats
        /// once chose them: every step's Views go out, nobody is asked, and the match goes on from
        /// there (ADR 0102). An action that does not apply fails [#start()].
        public Builder resume(List<Action> actions) {
            resume = List.copyOf(actions);
            return this;
        }

        /// Starts the match: its opening Views go out now; nobody is prompted before [#step()].
        public MatchHost start() {
            for (var seat : Seat.values()) {
                if (!occupants.containsKey(seat)) {
                    throw new IllegalStateException("nobody sits at " + seat);
                }
            }
            return new MatchHost(this);
        }
    }
}
