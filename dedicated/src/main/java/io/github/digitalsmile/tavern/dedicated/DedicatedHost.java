package io.github.digitalsmile.tavern.dedicated;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.net.control.ControlServer;
import io.github.digitalsmile.tavern.net.lobby.save.FileGameStore;
import io.github.digitalsmile.tavern.net.lobby.server.LobbyServer;
import io.github.digitalsmile.tavern.net.protocol.CardFingerprint;
import io.github.digitalsmile.tavern.net.transport.TlsContexts;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.io.IOException;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Objects;
import java.util.function.UnaryOperator;

/// A running `tavern-host` (game-flow 7.5, ADR 0201): the game's engine, its cards and deck pool loaded
/// headless, and the control channel through which the host's client hosts games. Every game runs in
/// this process, so no client holds another Seat's state.
public final class DedicatedHost implements AutoCloseable {

    private final ControlServer control;
    private final String key;

    private DedicatedHost(ControlServer control, String key) {
        this.control = control;
        this.key = key;
    }

    /// Starts a host with `options`, saying where it listens and its key on `out`.
    public static DedicatedHost start(HostOptions options, PrintStream out) throws IOException, GeneralSecurityException {
        return start(options, out, UnaryOperator.identity());
    }

    /// Like [#start(HostOptions, PrintStream)], every game's lobby set further by `lobbies` (tests).
    public static DedicatedHost start(HostOptions options, PrintStream out, UnaryOperator<LobbyServer.Builder> lobbies)
            throws IOException, GeneralSecurityException {
        Objects.requireNonNull(out, "out");
        options.data().ifPresent(path -> System.setProperty(DataFile.PROPERTY, path.toString()));
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var cards = CardFingerprint.of(data.pool().entries().map(PoolEntry::def).toList());
        var key = options.key().orElseGet(DedicatedHost::randomKey);
        var transport = options.tls().isPresent()
                ? Transport.tls(TlsContexts.server(options.tls().get(), options.password().orElseThrow().toCharArray()))
                : Transport.PLAIN;
        var builder = ControlServer.builder(engine, DeckPool.standard(), RuleSet.STANDARD, key).cards(cards)
                .transport(transport).address(new InetSocketAddress(InetAddress.getByName(options.bind()), options.port()))
                .maxGames(options.maxGames()).collectible(data.pool().collectible().map(PoolEntry::def).toList())
                .lobbies(lobbies);
        options.saves().ifPresent(directory -> builder.store(new FileGameStore(directory)));
        if (options.shared().isPresent()) {
            builder.shared(InetAddress.getByName(options.shared().get()));
        }
        var control = builder.start();
        var bound = control.address();
        out.println("tavern-host: control channel on " + bound.getHostString() + ":" + bound.getPort()
                + (options.tls().isPresent() ? " (TLS)" : "")
                + ", " + data.pool().size() + " cards, at most " + options.maxGames() + " games");
        out.println("tavern-host: control key " + key);
        return new DedicatedHost(control, key);
    }

    /// Where the host's client connects.
    public InetSocketAddress address() {
        return control.address();
    }

    /// The control key.
    public String key() {
        return key;
    }

    /// The control channel, and through it the games.
    public ControlServer control() {
        return control;
    }

    @Override
    public void close() {
        control.close();
    }

    /// Sixteen random bytes in hex.
    private static String randomKey() {
        var bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
