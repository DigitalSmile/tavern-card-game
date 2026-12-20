package io.github.digitalsmile.tavern.net.client;

import io.github.digitalsmile.tavern.host.match.Verdict;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.io.IOException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/// A Seat played from this process on a host elsewhere (ADR 0197), or a spectator's seat by
/// the table. The client hands the host's Views and prompts to a [PlayerOccupant] ([SeatPlay]), as a
/// Match Host in-process would: whatever plays a Seat in-process (the match screen's local player, a
/// `RandomPlayer`) plays it over the network unchanged. An action the occupant answers at once goes
/// to the host by itself; one decided later goes with [#submit(Action)].
///
/// The occupant is called on the connection's reading thread, in the host's order. To come back to a
/// match after a lost connection, join again with the same identity (ADR 0198): the occupant then
/// gets the latest View, which may skip steps (its snapshot is the whole table), and the open prompt.
public final class MatchClient implements AutoCloseable {

    private final Connection<ServerMessage, ClientMessage> connection;
    private final CompletableFuture<Viewer> welcome = new CompletableFuture<>();
    private final CompletableFuture<Replay> replay = new CompletableFuture<>();
    private final SeatPlay play;

    private MatchClient(Joining joining, PlayerOccupant player, boolean watch) throws IOException {
        Objects.requireNonNull(player, "player");
        var socket = joining.transport().connect(joining.address(), joining.timeout());
        connection = new Connection<>(socket, Protocol.codec(joining.catalog()), ServerMessage.class,
                ClientMessage.class, Protocol.SERVER_FRAME_LIMIT);
        play = new SeatPlay(player, connection::send, new SeatPlay.Events() {
            @Override
            public void welcomed(Viewer viewer) {
                welcome.complete(viewer);
            }

            @Override
            public void released(Replay played) {
                replay.complete(played);
            }

            @Override
            public void broken(Exception e) {
                replay.completeExceptionally(e);
            }
        });
        connection.start(new Connection.Listener<>() {
            @Override
            public void received(ServerMessage message) {
                if (!play.heard(message) && message instanceof Refused(var reason)) {
                    welcome.completeExceptionally(new RefusedException(reason));
                }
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
        return play.prompt();
    }

    /// When the open prompt's time runs out, as this machine's clock tells it; empty without a timer
    /// or a prompt. The host plays for the Seat then (ADR 0198).
    public Optional<Instant> deadline() {
        return play.deadline();
    }

    /// Sends `action` as the answer to the open prompt; completes with the host's verdict.
    ///
    /// @throws IllegalStateException if the Seat has no open prompt
    public CompletableFuture<Verdict> submit(Action action) {
        return play.submit(action);
    }

    /// Gives the match up.
    public void concede() {
        play.concede();
    }

    public boolean closed() {
        return connection.closed();
    }

    @Override
    public void close() {
        connection.close();
    }

    private void ended(Optional<Throwable> why) {
        var cause = why.orElseGet(() -> new IOException("the host closed the connection"));
        welcome.completeExceptionally(cause);
        replay.completeExceptionally(cause);
        play.closed(cause);
    }
}
