package io.github.digitalsmile.gwent.net.lobby.client;

import io.github.digitalsmile.gwent.net.client.Joining;
import io.github.digitalsmile.gwent.net.client.RefusedException;
import io.github.digitalsmile.gwent.net.lobby.LobbyView;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Ready;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Start;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.SubmitLineup;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.transport.Connection;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/// A person's, or a spectator's, connection to a lobby (game-flow 7.5, ADR 0199). Every change of the
/// lobby reaches the listener as a [LobbyView], on the connection's reading thread.
public final class LobbyClient implements AutoCloseable {

    private final Connection<ServerMessage, ClientMessage> connection;
    private final Consumer<LobbyView> listener;
    private final CompletableFuture<LobbyView> first = new CompletableFuture<>();
    private final CompletableFuture<Void> closed = new CompletableFuture<>();
    private final Queue<CompletableFuture<List<LineupProblem>>> checks = new ConcurrentLinkedQueue<>();
    private volatile Optional<LobbyView> latest = Optional.empty();

    private LobbyClient(Joining joining, Consumer<LobbyView> listener, boolean watch) throws IOException {
        this.listener = Objects.requireNonNull(listener, "listener");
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

    /// Enters the lobby `joining` names as an entrant, or comes back to one's place in it.
    public static LobbyClient join(Joining joining, Consumer<LobbyView> listener) throws IOException {
        return new LobbyClient(joining, listener, false);
    }

    /// Watches the lobby `joining` names; its owner may start the game from here.
    public static LobbyClient watch(Joining joining, Consumer<LobbyView> listener) throws IOException {
        return new LobbyClient(joining, listener, true);
    }

    /// Completes with the first view of the lobby; fails if the host refused ([RefusedException]) or
    /// the connection closed first.
    public CompletableFuture<LobbyView> entered() {
        return first;
    }

    /// Completes when the connection closes.
    public CompletableFuture<Void> closed() {
        return closed;
    }

    /// The lobby as last seen.
    public Optional<LobbyView> latest() {
        return latest;
    }

    public void ready(boolean ready) {
        connection.send(new Ready(ready));
    }

    /// Starts the game; the host's owner only, once every person is ready.
    public void start() {
        connection.send(new Start());
    }

    /// Sends the Lineup; completes with the host's problems with it, none when it is taken.
    public CompletableFuture<List<LineupProblem>> submit(List<DeckChoice> decks) {
        var answer = new CompletableFuture<List<LineupProblem>>();
        checks.add(answer);
        connection.send(new SubmitLineup(decks));
        return answer;
    }

    @Override
    public void close() {
        connection.close();
    }

    private void heard(ServerMessage message) {
        switch (message) {
            case Lobby(var view) -> {
                latest = Optional.of(view);
                listener.accept(view);
                first.complete(view);
            }
            case LineupChecked(var problems) -> {
                var waiting = checks.poll();
                if (waiting != null) {
                    waiting.complete(problems);
                }
            }
            case Refused(var reason) -> first.completeExceptionally(new RefusedException(reason));
            default -> {
                // a match's: the Series' matches come with slice 3b
            }
        }
    }

    private void ended(Optional<Throwable> why) {
        var cause = why.orElseGet(() -> new IOException("the host closed the connection"));
        first.completeExceptionally(cause);
        for (var waiting = checks.poll(); waiting != null; waiting = checks.poll()) {
            waiting.completeExceptionally(cause);
        }
        closed.complete(null);
    }
}
