package io.github.digitalsmile.gwent.net.client;

import io.github.digitalsmile.gwent.host.match.Verdict;
import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.host.view.Viewer;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Concede;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Answered;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Expired;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormatException;

import java.io.IOException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/// A Seat played from this process on a host elsewhere (M13, ADR 0197), or a spectator's seat by
/// the table. The client hands the host's Views and prompts to a [PlayerOccupant], as a Match Host
/// in-process would: whatever plays a Seat in-process (the match screen's local player, a
/// `RandomPlayer`) plays it over the network unchanged. An action the occupant answers at once goes
/// to the host by itself; one decided later goes with [#submit(Action)].
///
/// The occupant is called on the connection's reading thread, in the host's order. To come back to a
/// match after a lost connection, join again with the same identity (ADR 0198): the occupant then
/// gets the latest View, which may skip steps (its snapshot is the whole table), and the open prompt.
public final class MatchClient implements AutoCloseable {

    private final Connection<ServerMessage, ClientMessage> connection;
    private final PlayerOccupant player;
    private final CompletableFuture<Viewer> welcome = new CompletableFuture<>();
    private final CompletableFuture<Replay> replay = new CompletableFuture<>();
    private final Queue<CompletableFuture<Verdict>> pending = new ConcurrentLinkedQueue<>();
    private volatile Optional<Prompt> prompt = Optional.empty();
    private volatile Optional<Instant> deadline = Optional.empty();

    private MatchClient(Joining joining, PlayerOccupant player, boolean watch) throws IOException {
        this.player = Objects.requireNonNull(player, "player");
        var socket = joining.transport().connect(joining.address(), joining.timeout());
        connection = new Connection<>(socket, Protocol.codec(joining.catalog()), ServerMessage.class,
                ClientMessage.class, Protocol.SERVER_FRAME_LIMIT);
        connection.start(new Connection.Listener<>() {
            @Override
            public void received(ServerMessage message) {
                heard(message);
            }

            @Override
            public void closed(Optional<Throwable> why) {
                ended(why);
            }
        });
        connection.send(new Hello(Protocol.VERSION, joining.identity(), joining.fingerprint(), watch));
    }

    /// Takes a Seat on the host `joining` names, played by `player`. [#welcome()] says which.
    public static MatchClient join(Joining joining, PlayerOccupant player) throws IOException {
        return new MatchClient(joining, player, false);
    }

    /// Watches the match on the host `joining` names: `watcher` gets the public View of every step.
    public static MatchClient watch(Joining joining, Consumer<View> watcher) throws IOException {
        Objects.requireNonNull(watcher, "watcher");
        return new MatchClient(joining, watcher::accept, true);
    }

    /// Completes with the viewer the host took this client in as; fails if it refused
    /// ([RefusedException]) or the connection closed first.
    public CompletableFuture<Viewer> welcome() {
        return welcome;
    }

    /// Completes with the match's replay once it is over (players only); fails if the connection
    /// closed first.
    public CompletableFuture<Replay> replay() {
        return replay;
    }

    /// The prompt this client's Seat has not answered yet.
    public Optional<Prompt> prompt() {
        return prompt;
    }

    /// When the open prompt's time runs out, as this machine's clock tells it; empty without a timer
    /// or a prompt. The host plays for the Seat then (ADR 0198).
    public Optional<Instant> deadline() {
        return deadline;
    }

    /// Sends `action` as the answer to the open prompt; completes with the host's verdict.
    ///
    /// @throws IllegalStateException if the Seat has no open prompt
    public CompletableFuture<Verdict> submit(Action action) {
        var open = prompt.orElseThrow(() -> new IllegalStateException("the Seat is not asked to act"));
        return send(open, action);
    }

    /// Gives the match up.
    public void concede() {
        connection.send(new Concede());
    }

    public boolean closed() {
        return connection.closed();
    }

    @Override
    public void close() {
        connection.close();
    }

    private CompletableFuture<Verdict> send(Prompt open, Action action) {
        var verdict = new CompletableFuture<Verdict>();
        pending.add(verdict);
        connection.send(new Act(open.sequence(), action));
        return verdict;
    }

    private void heard(ServerMessage message) {
        switch (message) {
            case Welcome(var viewer) -> welcome.complete(viewer);
            case Refused(var reason) -> welcome.completeExceptionally(new RefusedException(reason));
            case Shown(var view) -> player.see(view);
            case Asked(var asked, var timeLeft) -> {
                deadline = timeLeft.map(Instant.now()::plus);
                prompt = Optional.of(asked);
                player.act(asked).ifPresent(action -> send(asked, action));
            }
            case Expired(int sequence) -> {
                if (prompt.map(open -> open.sequence() == sequence).orElse(false)) {
                    closePrompt();
                }
            }
            case Answered(var verdict) -> {
                if (verdict instanceof Verdict.Applied) {
                    closePrompt();
                }
                var waiting = pending.poll();
                if (waiting != null) {
                    waiting.complete(verdict);
                }
            }
            case Lobby _, LineupChecked _ -> {
                // a lobby's: a MatchClient plays one match served alone
            }
            case Released(var text) -> {
                closePrompt();
                try {
                    replay.complete(ReplayFormat.parse(text));
                } catch (ReplayFormatException e) {
                    replay.completeExceptionally(e);
                }
            }
        }
    }

    private void closePrompt() {
        prompt = Optional.empty();
        deadline = Optional.empty();
    }

    private void ended(Optional<Throwable> why) {
        var cause = why.orElseGet(() -> new IOException("the host closed the connection"));
        welcome.completeExceptionally(cause);
        replay.completeExceptionally(cause);
        for (var waiting = pending.poll(); waiting != null; waiting = pending.poll()) {
            waiting.completeExceptionally(cause);
        }
    }
}
