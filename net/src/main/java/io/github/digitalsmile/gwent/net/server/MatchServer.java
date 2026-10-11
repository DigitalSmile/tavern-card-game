package io.github.digitalsmile.gwent.net.server;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.host.clock.SeatClocks;
import io.github.digitalsmile.gwent.host.clock.TimerRules;
import io.github.digitalsmile.gwent.host.match.Audit;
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
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Concede;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Answered;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Expired;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.net.wire.WireCodec;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/// One match served over the network (M13, ADR 0197): a [MatchHost] whose player Seats are taken by
/// clients that connect, and whose Character Seats it runs itself. The match starts when every
/// remote Seat is taken; clients then get their Views and prompts and answer with Intents, and
/// spectators get the public View. When it is over, both players get the replay.
///
/// The rules of the connection (game-flow 7.5, ADR 0198):
///
/// - **No-shows.** A Seat nobody took when the match is called plus [Builder#showUp] forfeits it;
///   when every remote Seat is empty, the match is void ([NoShowException]).
/// - **Reconnects.** A player who leaves has [Builder#grace] to come back with the same identity:
///   they get the latest View, whose snapshot is the whole table, and their open prompt with its
///   time left. After that they forfeit.
/// - **Timers** ([Builder#timers]): a prompt not answered in time is played by the host
///   (`Timeout`), and the client is told ([Expired]). They run while the player is away.
///
/// Everything that touches the match runs on one thread of its own, so the host stays
/// single-threaded as it is in-process; the connections and the timers only post to it.
public final class MatchServer implements AutoCloseable {

    /// Most actions applied between two network messages: Characters playing each other's turns.
    private static final int STEP_LIMIT = 10_000;
    /// Game-flow 7.5's grace and no-show time.
    public static final Duration GRACE = Duration.ofSeconds(120);

    private final Engine engine;
    private final MatchSetup setup;
    private final Map<Seat, CharacterOccupant> characters;
    private final Map<Seat, RemoteSeat> remotes;
    private final String cards;
    private final long viewSeed;
    private final Audit audit;
    private final boolean verifyViews;
    private final Duration grace;
    private final InstantSource time;
    private final SeatClocks clocks;
    private final WireCodec codec;
    private final ServerSocket socket;
    private final ScheduledExecutorService match;
    private final Set<Connection<ClientMessage, ServerMessage>> guests = new HashSet<>();
    private final List<Connection<ClientMessage, ServerMessage>> spectators = new ArrayList<>();
    private final CompletableFuture<Replay> finished = new CompletableFuture<>();
    private MatchHost host;
    private Optional<View> lastPublic = Optional.empty();

    private MatchServer(Builder builder) throws IOException {
        engine = builder.engine;
        setup = builder.setup;
        characters = new EnumMap<>(builder.characters);
        cards = builder.cards;
        viewSeed = builder.viewSeed;
        audit = builder.audit;
        verifyViews = builder.verifyViews;
        grace = builder.grace;
        time = builder.time;
        clocks = new SeatClocks(builder.timers);
        var clock = new PromptClock();
        remotes = new EnumMap<>(Seat.class);
        builder.remotes.forEach((seat, expected) -> remotes.put(seat, new RemoteSeat(seat, expected, clock)));
        codec = Protocol.codec(engine.catalog());
        var executor = new ScheduledThreadPoolExecutor(1, Thread.ofVirtual().name("match").factory());
        // a closed server's timers and graces do not run, nor hold a thread
        executor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        executor.setRemoveOnCancelPolicy(true);
        match = executor;
        socket = builder.transport.listen(builder.address);
        Thread.ofVirtual().name("accept " + socket.getLocalSocketAddress()).start(this::acceptLoop);
        later(builder.showUp, this::called);
    }

    /// A server for `setup` run by `engine`; every Seat must be remote or a Character.
    public static Builder builder(Engine engine, MatchSetup setup) {
        return new Builder(engine, setup);
    }

    /// Where clients connect.
    public InetSocketAddress address() {
        return (InetSocketAddress) socket.getLocalSocketAddress();
    }

    /// Completes with the replay once the match is over; fails with a [NoShowException] when nobody
    /// came, or otherwise if the server closes first or the match breaks.
    public CompletableFuture<Replay> finished() {
        return finished;
    }

    /// Stops accepting, drops every connection and ends the match where it is.
    @Override
    public void close() {
        closeSocket();
        post(() -> {
            guests.forEach(Connection::close);
            spectators.forEach(Connection::close);
            finished.completeExceptionally(new IllegalStateException("the server closed"));
        });
        match.shutdown();
    }

    // ---------------------------------------------------------------- connections

    private void acceptLoop() {
        while (!socket.isClosed()) {
            try {
                var peer = socket.accept();
                var connection = new Connection<>(peer, codec, ClientMessage.class, ServerMessage.class,
                        Protocol.CLIENT_FRAME_LIMIT);
                post(() -> guests.add(connection));
                connection.start(new Connection.Listener<>() {
                    @Override
                    public void received(ClientMessage message) {
                        post(() -> heard(connection, message));
                    }

                    @Override
                    public void closed(Optional<Throwable> why) {
                        post(() -> left(connection));
                    }
                });
            } catch (SocketException _) {
                return;
            } catch (IOException _) {
                // one failed handshake; keep accepting
            }
        }
    }

    /// Runs `task` on the match's thread; nothing once the server closed.
    private void post(Runnable task) {
        try {
            match.execute(() -> guarded(task));
        } catch (RejectedExecutionException _) {
            // closed
        }
    }

    /// Runs `task` on the match's thread after `delay`.
    private void later(Duration delay, Runnable task) {
        try {
            match.schedule(() -> guarded(task), delay.toNanos(), TimeUnit.NANOSECONDS);
        } catch (RejectedExecutionException _) {
            // closed
        }
    }

    private void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            broke(e);
        }
    }

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        if (from.closed()) {
            return;
        }
        var seat = seatOf(from);
        switch (message) {
            case Hello hello when seat.isEmpty() && !spectators.contains(from) -> welcome(from, hello);
            case Act(int sequence, var action) when seat.isPresent() -> act(seat.get(), sequence, action);
            case Concede _ when seat.isPresent() && host != null && !host.over() -> {
                host.concede(seat.get().seat());
                settle();
            }
            case Concede _ when seat.isPresent() -> seat.get().send(new Answered(new Rejected("the match is not on")));
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
    }

    private void welcome(Connection<ClientMessage, ServerMessage> guest, Hello hello) {
        if (hello.protocol() != Protocol.VERSION) {
            guest.sendAndClose(new Refused("protocol " + hello.protocol() + ", the host speaks " + Protocol.VERSION));
            return;
        }
        if (!hello.cards().equals(cards)) {
            guest.sendAndClose(new Refused("other cards than the host's"));
            return;
        }
        if (finished.isDone()) {
            guest.sendAndClose(new Refused("the match is over"));
            return;
        }
        if (hello.watch()) {
            spectators.add(guest);
            guest.send(new Welcome(Viewer.SPECTATOR));
            lastPublic.ifPresent(view -> guest.send(new Shown(view)));
            return;
        }
        var id = hello.identity().id();
        // their own Seat first: a player coming back
        var seat = remotes.values().stream().filter(remote -> remote.taken() && remote.admits(id)).findFirst()
                .or(() -> host != null ? Optional.empty()
                        : remotes.values().stream().filter(remote -> !remote.taken() && remote.admits(id)).findFirst());
        if (seat.isEmpty()) {
            guest.sendAndClose(new Refused("no Seat is free for " + hello.identity().name()));
            return;
        }
        var remote = seat.get();
        remote.take(id, guest);
        guest.send(new Welcome(remote.seat().viewer()));
        if (host != null) {
            remote.resume(time.instant());
        } else if (remotes.values().stream().allMatch(RemoteSeat::taken)) {
            begin(EnumSet.noneOf(Seat.class));
        }
    }

    private void left(Connection<ClientMessage, ServerMessage> peer) {
        guests.remove(peer);
        spectators.remove(peer);
        seatOf(peer).ifPresent(remote -> {
            if (host == null) {
                remote.free();
            } else if (!host.over()) {
                int absence = remote.leave();
                later(grace, () -> {
                    if (remote.awayIn(absence)) {
                        forfeit(remote.seat());
                    }
                });
            }
        });
    }

    private Optional<RemoteSeat> seatOf(Connection<ClientMessage, ServerMessage> peer) {
        return remotes.values().stream().filter(remote -> remote.heldBy(peer)).findFirst();
    }

    // ---------------------------------------------------------------- the match

    /// The match was called [Builder#showUp] ago: an empty Seat forfeits it.
    private void called() {
        if (host != null || finished.isDone()) {
            return;
        }
        var absent = EnumSet.noneOf(Seat.class);
        remotes.values().stream().filter(remote -> !remote.taken()).forEach(remote -> absent.add(remote.seat()));
        if (absent.size() == remotes.size()) {
            finished.completeExceptionally(new NoShowException(absent));
            remotes.values().forEach(remote -> remote.sendAndClose(new Refused("nobody came")));
            closeSocket();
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
        if (!host.over()) {
            host.concede(seat);
            settle();
        }
    }

    private void act(RemoteSeat remote, int sequence, Action action) {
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
        while (!host.over() && host.run(STEP_LIMIT) == STEP_LIMIT) {
            // a long run of Characters' actions: go on
        }
        if (host.over() && !finished.isDone()) {
            var replay = host.replay();
            var text = ReplayFormat.write(replay);
            remotes.values().forEach(remote -> remote.sendAndClose(new Released(text)));
            spectators.forEach(Connection::closeWhenSent);
            finished.complete(replay);
            closeSocket();
        }
    }

    private void showPublic(View view) {
        lastPublic = Optional.of(view);
        clocks.observe(view.events());
        spectators.forEach(spectator -> spectator.send(new Shown(view)));
    }

    private void broke(RuntimeException e) {
        finished.completeExceptionally(e);
        guests.forEach(Connection::close);
        closeSocket();
    }

    private void closeSocket() {
        try {
            socket.close();
        } catch (IOException _) {
            // closing anyway
        }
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
            deadline.ifPresent(end -> later(Duration.between(now, end), () -> expire(seat, prompt.sequence())));
            return deadline;
        }
    }

    /// Fills the Seats, then binds the server.
    public static final class Builder {

        private final Engine engine;
        private final MatchSetup setup;
        private final Map<Seat, CharacterOccupant> characters = new EnumMap<>(Seat.class);
        private final Map<Seat, Optional<UUID>> remotes = new EnumMap<>(Seat.class);
        private Transport transport = Transport.PLAIN;
        private InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        private String cards;
        private long viewSeed = new SecureRandom().nextLong();
        private Audit audit = _ -> {
        };
        private boolean verifyViews;
        private TimerRules timers = TimerRules.NONE;
        private Duration grace = GRACE;
        private Duration showUp = GRACE;
        private InstantSource time = InstantSource.system();

        private Builder(Engine engine, MatchSetup setup) {
            this.engine = Objects.requireNonNull(engine, "engine");
            this.setup = Objects.requireNonNull(setup, "setup");
        }

        /// `seat` is played by whoever connects first.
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

        /// The server plays `seat` with `agent`.
        public Builder character(Seat seat, Agent agent) {
            remotes.remove(Objects.requireNonNull(seat, "seat"));
            characters.put(seat, new CharacterOccupant(agent));
            return this;
        }

        /// Plain TCP unless set.
        public Builder transport(Transport transport) {
            this.transport = Objects.requireNonNull(transport, "transport");
            return this;
        }

        /// The loopback address on a free port unless set.
        public Builder address(InetSocketAddress address) {
            this.address = Objects.requireNonNull(address, "address");
            return this;
        }

        /// The host's [CardFingerprint]; a client with other cards is refused.
        public Builder cards(String fingerprint) {
            cards = Objects.requireNonNull(fingerprint, "fingerprint");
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

        /// How long a player who left may take to come back; [MatchServer#GRACE] unless set.
        public Builder grace(Duration grace) {
            this.grace = positive(grace);
            return this;
        }

        /// How long after the server starts an empty Seat forfeits; [MatchServer#GRACE] unless set.
        public Builder showUp(Duration showUp) {
            this.showUp = positive(showUp);
            return this;
        }

        /// The clock of the timers' deadlines; the system's unless set.
        public Builder time(InstantSource time) {
            this.time = Objects.requireNonNull(time, "time");
            return this;
        }

        private static Duration positive(Duration duration) {
            if (duration.isNegative() || duration.isZero()) {
                throw new IllegalArgumentException("a time of " + duration);
            }
            return duration;
        }

        /// Binds the server and starts accepting.
        public MatchServer start() throws IOException {
            for (var seat : Seat.values()) {
                if (!characters.containsKey(seat) && !remotes.containsKey(seat)) {
                    throw new IllegalStateException("nobody sits at " + seat);
                }
            }
            if (remotes.isEmpty()) {
                throw new IllegalStateException("no remote Seat: play a match of Characters on a MatchHost");
            }
            if (cards == null) {
                throw new IllegalStateException("no card fingerprint");
            }
            return new MatchServer(this);
        }
    }
}
