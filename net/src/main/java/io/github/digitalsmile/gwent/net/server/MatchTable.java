package io.github.digitalsmile.gwent.net.server;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.host.clock.SeatClocks;
import io.github.digitalsmile.gwent.host.clock.TimerRules;
import io.github.digitalsmile.gwent.host.match.Audit;
import io.github.digitalsmile.gwent.host.match.Deliberation;
import io.github.digitalsmile.gwent.host.match.Intent;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.match.Verdict;
import io.github.digitalsmile.gwent.host.match.Verdict.Applied;
import io.github.digitalsmile.gwent.host.match.Verdict.Rejected;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.host.view.Viewer;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Answered;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Expired;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/// One match between peers (ADR 0197, ADR 0198, ADR 0200): a [MatchHost] whose player Seats are taken
/// by clients and whose Character Seats it runs itself, with the rules of the connection of game-flow
/// 7.5. It owns no socket: a server or a lobby hands it its peers and their messages, on the
/// [HostThread] it was opened on, and it answers through them.
///
/// - The match starts when every remote Seat is taken. A Seat nobody took [Builder#showUp] after the
///   table opened (the Match was called) forfeits it; when every remote Seat is empty, the match is
///   void ([NoShowException]).
/// - A player who leaves has [Builder#grace] to come back with the same identity: they get the
///   latest View, whose snapshot is the whole table, and their open prompt with its time left.
/// - A prompt not answered in time ([Builder#timers]) is played by the host (`Timeout`), and the
///   client is told ([Expired]). The timers run while the player is away.
/// - Spectators get the public View, from the latest one on.
/// - When the match is over both players get the replay ([Released]), and the peers are let go.
/// - A Character Seat thinks on the table's thread unless [Builder#thinking] gives it other threads (ADR 0202): a
///   lobby's tables share one thread, which a Character's search would hold up.
public final class MatchTable {

    /// Most actions applied between two network messages: Characters playing each other's turns.
    private static final int STEP_LIMIT = 10_000;
    /// Game-flow 7.5's grace and no-show time.
    public static final Duration GRACE = Duration.ofSeconds(120);

    private final Engine engine;
    private final MatchSetup setup;
    private final Map<Seat, CharacterOccupant> characters;
    private final Map<Seat, RemoteSeat> remotes;
    private final long viewSeed;
    private final Audit audit;
    private final boolean verifyViews;
    private final Duration grace;
    private final InstantSource time;
    private final SeatClocks clocks;
    private final HostThread thread;
    private final Optional<Executor> thinking;
    private final List<Peer> spectators = new ArrayList<>();
    private final Set<Seat> forfeited = EnumSet.noneOf(Seat.class);
    private final CompletableFuture<Replay> finished = new CompletableFuture<>();
    private MatchHost host;
    private Optional<View> lastPublic = Optional.empty();
    /// The View sequence a Character's search under way was asked after.
    private OptionalInt deliberating = OptionalInt.empty();

    private MatchTable(Builder builder, HostThread thread) {
        engine = builder.engine;
        setup = builder.setup;
        characters = new EnumMap<>(builder.characters);
        viewSeed = builder.viewSeed;
        audit = builder.audit;
        verifyViews = builder.verifyViews;
        grace = builder.grace;
        time = builder.time;
        clocks = new SeatClocks(builder.timers);
        thinking = builder.thinking;
        this.thread = thread;
        var clock = new PromptClock();
        remotes = new EnumMap<>(Seat.class);
        builder.remotes.forEach((seat, expected) -> remotes.put(seat, new RemoteSeat(seat, expected, clock)));
        thread.later(builder.showUp, this::called);
    }

    /// A table for `setup` run by `engine`; every Seat must be remote or a Character.
    public static Builder builder(Engine engine, MatchSetup setup) {
        return new Builder(engine, setup);
    }

    /// Completes with the replay once the match is over; fails with a [NoShowException] when nobody
    /// came, or with the reason the table was abandoned or broke.
    public CompletableFuture<Replay> finished() {
        return finished;
    }

    /// Whether the match is over, or void.
    public boolean done() {
        return finished.isDone();
    }

    /// The Seats that forfeited: not there when the match was called, or away past the grace. A
    /// player who concedes does not forfeit; they lose.
    public Set<Seat> forfeited() {
        return Set.copyOf(forfeited);
    }

    // ---------------------------------------------------------------- peers, on the table's thread

    /// The person of `id` takes their Seat over `peer`, or comes back to it: the viewer they play,
    /// welcomed; empty when no Seat is theirs, and the caller refuses them.
    public Optional<Viewer> join(UUID id, Peer peer) {
        if (done()) {
            return Optional.empty();
        }
        // their own Seat first: a player coming back
        var seat = remotes.values().stream().filter(remote -> remote.taken() && remote.admits(id)).findFirst()
                .or(() -> host != null ? Optional.empty()
                        : remotes.values().stream().filter(remote -> !remote.taken() && remote.admits(id)).findFirst());
        if (seat.isEmpty()) {
            return Optional.empty();
        }
        var remote = seat.get();
        remote.take(id, peer);
        peer.send(new Welcome(remote.seat().viewer()));
        if (host != null) {
            remote.resume(time.instant());
        } else if (remotes.values().stream().allMatch(RemoteSeat::taken)) {
            begin(EnumSet.noneOf(Seat.class));
        }
        return Optional.of(remote.seat().viewer());
    }

    /// `peer` watches the match from the latest public View on.
    public void watch(Peer peer) {
        spectators.add(peer);
        peer.send(new Welcome(Viewer.SPECTATOR));
        lastPublic.ifPresent(view -> peer.send(new Shown(view)));
    }

    /// Whether `peer` plays a Seat here.
    public boolean seats(Peer peer) {
        return seatOf(peer).isPresent();
    }

    /// `peer`'s Intent: `action` for its prompt after View `sequence`.
    public void act(Peer peer, int sequence, Action action) {
        var remote = seatOf(peer).orElseThrow(() -> new IllegalArgumentException("no Seat of the peer's"));
        Verdict verdict;
        if (host == null || host.over()) {
            verdict = new Rejected("the match is not on");
        } else if (remote.prompt().isEmpty() || remote.prompt().get().sequence() != sequence) {
            verdict = new Rejected("no prompt after View " + sequence);
        } else {
            verdict = host.submit(new Intent(remote.seat(), action));
            if (verdict instanceof Applied) {
                remote.answered();
            }
        }
        remote.send(new Answered(verdict));
        if (verdict instanceof Applied) {
            settle();
        }
    }

    /// `peer`'s Seat gives the match up.
    public void concede(Peer peer) {
        var remote = seatOf(peer).orElseThrow(() -> new IllegalArgumentException("no Seat of the peer's"));
        if (host == null || host.over()) {
            remote.send(new Answered(new Rejected("the match is not on")));
            return;
        }
        host.concede(remote.seat());
        settle();
    }

    /// `peer`'s connection closed: a spectator is gone, a player is away for the grace, or frees their
    /// Seat before the start.
    public void left(Peer peer) {
        spectators.remove(peer);
        seatOf(peer).ifPresent(remote -> {
            if (host == null) {
                remote.free();
            } else if (!host.over()) {
                int absence = remote.leave();
                thread.later(grace, () -> {
                    if (remote.awayIn(absence)) {
                        forfeit(remote.seat());
                    }
                });
            }
        });
    }

    /// Ends the table where it is: the server or lobby closed.
    public void abandon(Throwable why) {
        finished.completeExceptionally(why);
    }

    private Optional<RemoteSeat> seatOf(Peer peer) {
        return remotes.values().stream().filter(remote -> remote.heldBy(peer)).findFirst();
    }

    // ---------------------------------------------------------------- the match

    /// The match was called [Builder#showUp] ago: an empty Seat forfeits it.
    private void called() {
        if (host != null || done()) {
            return;
        }
        var absent = EnumSet.noneOf(Seat.class);
        remotes.values().stream().filter(remote -> !remote.taken()).forEach(remote -> absent.add(remote.seat()));
        if (absent.size() == remotes.size()) {
            forfeited.addAll(absent);
            finished.completeExceptionally(new NoShowException(absent));
            spectators.forEach(Peer::end);
            return;
        }
        begin(absent);
    }

    private void begin(Set<Seat> absent) {
        var builder = MatchHost.builder(engine, setup)
                .watch(Viewer.SPECTATOR, this::showPublic)
                .viewSeed(viewSeed)
                .audit(audit)
                .verifyViews(verifyViews);
        characters.forEach(builder::seat);
        remotes.forEach(builder::seat);
        host = builder.start();
        absent.forEach(this::forfeit);
        settle();
    }

    /// `seat` forfeits the match: a no-show, or a player who did not come back in time.
    private void forfeit(Seat seat) {
        forfeited.add(seat);
        if (!host.over()) {
            host.concede(seat);
            settle();
        }
    }

    /// The time of `remote`'s prompt after View `sequence` ran out: the host plays for it.
    private void expire(RemoteSeat remote, int sequence) {
        if (host == null || host.over() || remote.prompt().isEmpty() || remote.prompt().get().sequence() != sequence) {
            return;
        }
        remote.answered();
        remote.send(new Expired(sequence));
        if (host.timeout(remote.seat()) instanceof Applied) {
            settle();
        }
    }

    /// Lets the Characters play until a player is to act, then ends the match if it is over.
    private void settle() {
        if (thinking.isEmpty()) {
            while (!host.over() && host.run(STEP_LIMIT) == STEP_LIMIT) {
                // a long run of Characters' actions: go on
            }
        } else {
            while (!host.over()) {
                var deliberation = host.deliberation();
                if (deliberation.isPresent()) {
                    think(deliberation.get(), thinking.get());
                    break;
                }
                if (!host.step()) {
                    break;
                }
            }
        }
        if (host.over() && !done()) {
            var replay = host.replay();
            var text = ReplayFormat.write(replay);
            remotes.values().forEach(remote -> remote.sendLast(new Released(text)));
            spectators.forEach(Peer::end);
            finished.complete(replay);
        }
    }

    /// The Character to act thinks on `threads`; its answer comes back to this table's thread. A step applied
    /// meanwhile (a player conceding) makes it stale, and the host drops it.
    private void think(Deliberation deliberation, Executor threads) {
        if (deliberating.equals(OptionalInt.of(deliberation.sequence()))) {
            return;
        }
        deliberating = OptionalInt.of(deliberation.sequence());
        CompletableFuture.supplyAsync(deliberation.search(), threads).whenComplete((action, error) -> thread.post(() -> {
            if (deliberating.equals(OptionalInt.of(deliberation.sequence()))) {
                deliberating = OptionalInt.empty();
            }
            if (done()) {
                return;
            }
            if (error != null) {
                finished.completeExceptionally(error);
                return;
            }
            host.decide(deliberation, action);
            settle();
        }));
    }

    private void showPublic(View view) {
        lastPublic = Optional.of(view);
        clocks.observe(view.events());
        spectators.forEach(spectator -> spectator.send(new Shown(view)));
    }

    /// The deadlines of the remote Seats' prompts, each with its timeout scheduled.
    private final class PromptClock implements RemoteSeat.Clock {

        @Override
        public Instant now() {
            return time.instant();
        }

        @Override
        public Optional<Instant> asked(RemoteSeat seat, Prompt prompt) {
            var now = time.instant();
            var deadline = clocks.asked(seat.seat(), host.phase(), now);
            deadline.ifPresent(end -> thread.later(Duration.between(now, end), () -> expire(seat, prompt.sequence())));
            return deadline;
        }
    }

    /// Fills the Seats and sets the rules, then opens the table.
    public static final class Builder {

        private final Engine engine;
        private final MatchSetup setup;
        private final Map<Seat, CharacterOccupant> characters = new EnumMap<>(Seat.class);
        private final Map<Seat, Optional<UUID>> remotes = new EnumMap<>(Seat.class);
        private long viewSeed = new SecureRandom().nextLong();
        private Audit audit = _ -> {
        };
        private boolean verifyViews;
        private TimerRules timers = TimerRules.NONE;
        private Duration grace = GRACE;
        private Duration showUp = GRACE;
        private InstantSource time = InstantSource.system();
        private Optional<Executor> thinking = Optional.empty();

        private Builder(Engine engine, MatchSetup setup) {
            this.engine = Objects.requireNonNull(engine, "engine");
            this.setup = Objects.requireNonNull(setup, "setup");
        }

        /// `seat` is played by whoever comes first.
        public Builder remote(Seat seat) {
            return put(seat, Optional.empty());
        }

        /// `seat` is kept for the person of `identity`.
        public Builder remote(Seat seat, UUID identity) {
            return put(seat, Optional.of(identity));
        }

        private Builder put(Seat seat, Optional<UUID> expected) {
            characters.remove(Objects.requireNonNull(seat, "seat"));
            remotes.put(seat, expected);
            return this;
        }

        /// The table plays `seat` with `agent`.
        public Builder character(Seat seat, Agent agent) {
            remotes.remove(Objects.requireNonNull(seat, "seat"));
            characters.put(seat, new CharacterOccupant(agent));
            return this;
        }

        /// The View aliases' seed, from a secure source unless set (tests).
        public Builder viewSeed(long seed) {
            viewSeed = seed;
            return this;
        }

        public Builder audit(Audit audit) {
            this.audit = Objects.requireNonNull(audit, "audit");
            return this;
        }

        public Builder verifyViews(boolean verify) {
            verifyViews = verify;
            return this;
        }

        /// The players' timers; none unless set.
        public Builder timers(TimerRules timers) {
            this.timers = Objects.requireNonNull(timers, "timers");
            return this;
        }

        /// How long a player who left may take to come back; [MatchTable#GRACE] unless set.
        public Builder grace(Duration grace) {
            this.grace = positive(grace);
            return this;
        }

        /// How long after the table opens an empty Seat forfeits; [MatchTable#GRACE] unless set.
        public Builder showUp(Duration showUp) {
            this.showUp = positive(showUp);
            return this;
        }

        /// The clock of the timers' deadlines; the system's unless set.
        public Builder time(InstantSource time) {
            this.time = Objects.requireNonNull(time, "time");
            return this;
        }

        /// The threads the Character Seats think on; the table's own unless set.
        public Builder thinking(Executor threads) {
            thinking = Optional.of(Objects.requireNonNull(threads, "threads"));
            return this;
        }

        private static Duration positive(Duration duration) {
            if (duration.isNegative() || duration.isZero()) {
                throw new IllegalArgumentException("a time of " + duration);
            }
            return duration;
        }

        /// Checks the Seats: each filled, one remote at least.
        void check() {
            for (var seat : Seat.values()) {
                if (!characters.containsKey(seat) && !remotes.containsKey(seat)) {
                    throw new IllegalStateException("nobody sits at " + seat);
                }
            }
            if (remotes.isEmpty()) {
                throw new IllegalStateException("no remote Seat: play a match of Characters on a MatchHost");
            }
        }

        /// Opens the table on `thread`, where every later call to it must come from: the Match is
        /// called now.
        public MatchTable open(HostThread thread) {
            check();
            return new MatchTable(this, Objects.requireNonNull(thread, "thread"));
        }
    }
}
