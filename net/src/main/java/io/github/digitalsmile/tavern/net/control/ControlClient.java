package io.github.digitalsmile.tavern.net.control;

import io.github.digitalsmile.tavern.net.client.Joining;
import io.github.digitalsmile.tavern.net.client.RefusedException;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.CloseGame;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.HostGame;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.LoadGame;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Hosted;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.tavern.net.transport.Connection;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;

/// The host's client on a dedicated host's control channel (ADR 0201): it hosts games there and
/// closes them, with the host's control key. Its identity owns the games it hosts.
public final class ControlClient implements AutoCloseable {

    private final Connection<ServerMessage, ClientMessage> connection;
    private final String key;
    private final Queue<CompletableFuture<Hosted>> answers = new ConcurrentLinkedQueue<>();

    private ControlClient(Joining joining, String key) throws IOException {
        this.key = Objects.requireNonNull(key, "key");
        var socket = joining.transport().connect(joining.address(), joining.timeout());
        connection = new Connection<>(socket, Protocol.codec(joining.catalog()), ServerMessage.class,
                ClientMessage.class, Protocol.SERVER_FRAME_LIMIT);
        connection.start(new Connection.Listener<>() {
            @Override
            public void received(ServerMessage message) {
                var waiting = answers.poll();
                if (waiting == null) {
                    return;
                }
                switch (message) {
                    case Hosted hosted -> waiting.complete(hosted);
                    case Refused(var reason) -> waiting.completeExceptionally(new RefusedException(reason));
                    default -> waiting.completeExceptionally(new IOException("not an answer: " + message));
                }
            }

            @Override
            public void closed(Optional<Throwable> why) {
                var cause = why.orElseGet(() -> new IOException("the host closed the control channel"));
                for (var waiting = answers.poll(); waiting != null; waiting = answers.poll()) {
                    waiting.completeExceptionally(cause);
                }
            }
        });
        connection.send(new Hello(Protocol.VERSION, joining.identity(), joining.fingerprint(), false));
    }

    /// Connects to the control channel `joining` names, as `joining`'s identity, with `key`.
    public static ControlClient connect(Joining joining, String key) throws IOException {
        return new ControlClient(joining, key);
    }

    /// Hosts a game of `setup`; completes with its lobby's port and code.
    public CompletableFuture<Hosted> host(GameSetup setup) {
        return ask(new HostGame(key, setup));
    }

    /// Reopens the lobby of the paused game the host keeps as `game` (ADR 0232); completes with its port and code.
    public CompletableFuture<Hosted> loadGame(String game) {
        return ask(new LoadGame(key, game));
    }

    /// Closes the game whose lobby listens on `port`.
    public CompletableFuture<Hosted> closeGame(int port) {
        return ask(new CloseGame(key, port));
    }

    @Override
    public void close() {
        connection.close();
    }

    private CompletableFuture<Hosted> ask(ClientMessage message) {
        var answer = new CompletableFuture<Hosted>();
        answers.add(answer);
        connection.send(message);
        return answer;
    }
}
