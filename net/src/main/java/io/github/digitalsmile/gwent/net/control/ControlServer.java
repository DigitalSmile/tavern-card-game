package io.github.digitalsmile.gwent.net.control;

import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.server.LobbyServer;
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.CloseGame;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.HostGame;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Hosted;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.server.Acceptor;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;

/// A dedicated host's control channel (game-flow 7.5: "`gwent-host` is the same engine jar started
/// headless, so it adds a launcher and a control channel, not a second implementation"; ADR 0201).
///
/// The host's client connects, says `Hello` and asks with the host's control key to host a game
/// ([HostGame]): the server opens a [LobbyServer] of its own on a free port, owned by that client's
/// identity, and answers with the port and the code to share ([Hosted]). The same key closes it
/// ([CloseGame]); a game nobody is connected to closes itself and frees its place (ADR 0207). The players
/// then go to the lobby; no client ever holds another Seat's state. A wrong key ends the connection. Everything runs on one thread ([HostThread]).
public final class ControlServer implements AutoCloseable {

    private final Engine engine;
    private final DeckPool pool;
    private final RuleSet rules;
    private final byte[] key;
    private final String cards;
    private final Transport transport;
    private final InetAddress lobbies;
    private final Optional<InetAddress> shared;
    private final int maxGames;
    private final UnaryOperator<LobbyServer.Builder> configure;
    private final HostThread thread;
    private final Acceptor acceptor;
    private final Map<Connection<ClientMessage, ServerMessage>, UUID> owners = new HashMap<>();
    private final List<LobbyServer> games = new ArrayList<>();

    private ControlServer(Builder builder) throws IOException {
        engine = builder.engine;
        pool = builder.pool;
        rules = builder.rules;
        key = builder.key.getBytes(StandardCharsets.UTF_8);
        cards = builder.cards;
        transport = builder.transport;
        lobbies = builder.address.getAddress();
        shared = builder.shared;
        maxGames = builder.maxGames;
        configure = builder.configure;
        thread = new HostThread("control", _ -> closeAll());
        acceptor = new Acceptor(transport, builder.address, Protocol.codec(engine.catalog()), thread,
                new Acceptor.Guests() {
                    @Override
                    public void opened(Connection<ClientMessage, ServerMessage> guest) {
                    }

                    @Override
                    public void received(Connection<ClientMessage, ServerMessage> guest, ClientMessage message) {
                        heard(guest, message);
                    }

                    @Override
                    public void closed(Connection<ClientMessage, ServerMessage> guest) {
                        owners.remove(guest);
                    }
                });
    }

    /// A control channel hosting games whose Matches `engine` runs, their decks checked against
    /// `pool` under `rules`, opened with `key`.
    public static Builder builder(Engine engine, DeckPool pool, RuleSet rules, String key) {
        return new Builder(engine, pool, rules, key);
    }

    /// Where the host's client connects.
    public InetSocketAddress address() {
        return acceptor.address();
    }

    /// The games open now.
    public List<LobbyServer> games() {
        var answer = new CompletableFuture<List<LobbyServer>>();
        thread.post(() -> answer.complete(List.copyOf(games)));
        return answer.completeOnTimeout(List.of(), 5, TimeUnit.SECONDS).join();
    }

    /// Closes the control channel and every game.
    @Override
    public void close() {
        acceptor.close();
        thread.post(this::closeAll);
        thread.close();
    }

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var owner = Optional.ofNullable(owners.get(from));
        switch (message) {
            case Hello hello when owner.isEmpty() -> {
                var refusal = Acceptor.refusal(hello, cards);
                if (refusal.isPresent()) {
                    from.sendAndClose(new Refused(refusal.get()));
                } else {
                    owners.put(from, hello.identity().id());
                }
            }
            case HostGame(var given, var setup) when owner.isPresent() && keyed(given) -> host(from, owner.get(), setup);
            case CloseGame(var given, int port) when owner.isPresent() && keyed(given) -> closeGame(from, port);
            default -> from.sendAndClose(new Refused("not a control message, or not the host's key"));
        }
    }

    private boolean keyed(String given) {
        return MessageDigest.isEqual(key, given.getBytes(StandardCharsets.UTF_8));
    }

    private void host(Connection<ClientMessage, ServerMessage> from, UUID owner, GameSetup setup) {
        if (games.size() >= maxGames) {
            from.send(new Refused("the host runs " + maxGames + " games already"));
            return;
        }
        try {
            var builder = LobbyServer.builder(setup, engine, pool, rules, owner).cards(cards).transport(transport)
                    .address(new InetSocketAddress(lobbies, 0));
            shared.ifPresent(builder::shared);
            var game = configure.apply(builder).start();
            games.add(game);
            game.closed().whenComplete((_, _) -> thread.post(() -> games.remove(game)));
            from.send(new Hosted(game.address().getPort(), game.code(), true));
        } catch (IOException | RuntimeException e) {
            from.send(new Refused("cannot host the game: " + e.getMessage()));
        }
    }

    private void closeGame(Connection<ClientMessage, ServerMessage> from, int port) {
        var game = games.stream().filter(each -> each.address().getPort() == port).findFirst();
        game.ifPresent(found -> {
            found.close();
            games.remove(found);
        });
        from.send(new Hosted(port, Optional.empty(), false));
    }

    private void closeAll() {
        games.forEach(LobbyServer::close);
        games.clear();
        owners.keySet().forEach(Connection::close);
    }

    /// Sets the control channel up, then binds it.
    public static final class Builder {

        private final Engine engine;
        private final DeckPool pool;
        private final RuleSet rules;
        private final String key;
        private Transport transport = Transport.PLAIN;
        private InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        private Optional<InetAddress> shared = Optional.empty();
        private String cards;
        private int maxGames = 8;
        private UnaryOperator<LobbyServer.Builder> configure = UnaryOperator.identity();

        private Builder(Engine engine, DeckPool pool, RuleSet rules, String key) {
            this.engine = Objects.requireNonNull(engine, "engine");
            this.pool = Objects.requireNonNull(pool, "pool");
            this.rules = Objects.requireNonNull(rules, "rules");
            this.key = Objects.requireNonNull(key, "key");
            if (key.length() < 8) {
                throw new IllegalArgumentException("a control key of fewer than 8 characters");
            }
        }

        /// Plain TCP unless set; the games' lobbies take the same.
        public Builder transport(Transport transport) {
            this.transport = Objects.requireNonNull(transport, "transport");
            return this;
        }

        /// The control channel's address, the loopback on a free port unless set; the games' lobbies
        /// bind the same host on free ports.
        public Builder address(InetSocketAddress address) {
            this.address = Objects.requireNonNull(address, "address");
            return this;
        }

        /// The host the games' codes tell the players, when it is not the bound one.
        public Builder shared(InetAddress host) {
            shared = Optional.of(Objects.requireNonNull(host, "host"));
            return this;
        }

        /// The host's [CardFingerprint].
        public Builder cards(String fingerprint) {
            cards = Objects.requireNonNull(fingerprint, "fingerprint");
            return this;
        }

        /// The most games open at once; 8 unless set.
        public Builder maxGames(int value) {
            if (value < 1) {
                throw new IllegalArgumentException("at most " + value + " games");
            }
            maxGames = value;
            return this;
        }

        /// Sets every game's lobby further: its timers' clocks, grace and checks (tests).
        public Builder lobbies(UnaryOperator<LobbyServer.Builder> value) {
            configure = Objects.requireNonNull(value, "value");
            return this;
        }

        /// Binds the control channel and starts accepting.
        public ControlServer start() throws IOException {
            if (cards == null) {
                throw new IllegalStateException("no card fingerprint");
            }
            return new ControlServer(this);
        }
    }
}
