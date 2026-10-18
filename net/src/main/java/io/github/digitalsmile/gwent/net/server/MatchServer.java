package io.github.digitalsmile.gwent.net.server;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.host.clock.TimerRules;
import io.github.digitalsmile.gwent.host.match.Audit;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Concede;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.server.clock.HostClock;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/// One match served over the network on a socket of its own (M13, ADR 0197): a [MatchTable] whose
/// peers are the clients that connect. Clients say `Hello` to take their Seat or to watch; the table
/// does the rest (the timers, reconnects and no-shows of ADR 0198). Once the match is over the server
/// takes nobody new and lets every client go.
public final class MatchServer implements AutoCloseable {

    /// Game-flow 7.5's grace and no-show time.
    public static final Duration GRACE = MatchTable.GRACE;

    private final String cards;
    private final HostThread thread;
    private final MatchTable table;
    private final Acceptor acceptor;
    private final Map<Connection<ClientMessage, ServerMessage>, Peer> peers = new HashMap<>();

    private MatchServer(Builder builder) throws IOException {
        cards = builder.cards;
        thread = new HostThread("match", this::broke, builder.clock);
        table = builder.table.open(thread);
        acceptor = new Acceptor(builder.transport, builder.address, Protocol.codec(builder.engine.catalog()), thread,
                new Acceptor.Guests() {
                    @Override
                    public void opened(Connection<ClientMessage, ServerMessage> guest) {
                        peers.put(guest, Peer.closingAtEnd(guest));
                    }

                    @Override
                    public void received(Connection<ClientMessage, ServerMessage> guest, ClientMessage message) {
                        heard(guest, message);
                    }

                    @Override
                    public void closed(Connection<ClientMessage, ServerMessage> guest) {
                        var peer = peers.remove(guest);
                        if (peer != null) {
                            table.left(peer);
                        }
                    }
                });
        table.finished().whenComplete((_, _) -> acceptor.close());
    }

    /// A server for `setup` run by `engine`; every Seat must be remote or a Character.
    public static Builder builder(Engine engine, MatchSetup setup) {
        return new Builder(engine, setup);
    }

    /// Where clients connect.
    public InetSocketAddress address() {
        return acceptor.address();
    }

    /// Completes with the replay once the match is over; fails with a [NoShowException] when nobody
    /// came, or otherwise if the server closes first or the match breaks.
    public CompletableFuture<Replay> finished() {
        return table.finished();
    }

    /// Stops accepting, drops every connection and ends the match where it is.
    @Override
    public void close() {
        acceptor.close();
        thread.post(() -> {
            peers.keySet().forEach(Connection::close);
            table.abandon(new IllegalStateException("the server closed"));
        });
        thread.close();
    }

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var peer = peers.get(from);
        if (peer == null) {
            return;
        }
        boolean seated = table.seats(peer);
        switch (message) {
            case Hello hello when !seated -> welcome(from, peer, hello);
            case Act(int sequence, var action) when seated -> table.act(peer, sequence, action);
            case Concede _ when seated -> table.concede(peer);
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
    }

    private void welcome(Connection<ClientMessage, ServerMessage> guest, Peer peer, Hello hello) {
        var refusal = Acceptor.refusal(hello, cards);
        if (refusal.isPresent()) {
            guest.sendAndClose(new Refused(refusal.get()));
        } else if (table.done()) {
            guest.sendAndClose(new Refused("the match is over"));
        } else if (hello.watch()) {
            table.watch(peer);
        } else if (table.join(hello.identity().id(), peer).isEmpty()) {
            guest.sendAndClose(new Refused("no Seat is free for " + hello.identity().name()));
        }
    }

    private void broke(RuntimeException e) {
        table.abandon(e);
        acceptor.close();
        peers.keySet().forEach(Connection::close);
    }

    /// Fills the Seats, then binds the server.
    public static final class Builder {

        private final Engine engine;
        private final MatchTable.Builder table;
        private Transport transport = Transport.PLAIN;
        private InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        private String cards;
        private HostClock clock = HostClock.system();

        private Builder(Engine engine, MatchSetup setup) {
            this.engine = Objects.requireNonNull(engine, "engine");
            table = MatchTable.builder(engine, setup);
        }

        /// `seat` is played by whoever connects first.
        public Builder remote(Seat seat) {
            table.remote(seat);
            return this;
        }

        /// `seat` is kept for the person of `identity`.
        public Builder remote(Seat seat, UUID identity) {
            table.remote(seat, identity);
            return this;
        }

        /// The server plays `seat` with `agent`.
        public Builder character(Seat seat, Agent agent) {
            table.character(seat, agent);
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
            table.viewSeed(seed);
            return this;
        }

        public Builder audit(Audit audit) {
            table.audit(audit);
            return this;
        }

        public Builder verifyViews(boolean verify) {
            table.verifyViews(verify);
            return this;
        }

        /// The players' timers; none unless set.
        public Builder timers(TimerRules timers) {
            table.timers(timers);
            return this;
        }

        /// How long a player who left may take to come back; [#GRACE] unless set.
        public Builder grace(Duration grace) {
            table.grace(grace);
            return this;
        }

        /// How long after the server starts an empty Seat forfeits; [#GRACE] unless set.
        public Builder showUp(Duration showUp) {
            table.showUp(showUp);
            return this;
        }

        /// The clock of the timers and their deadlines (ADR 0209); the system's unless set.
        public Builder clock(HostClock clock) {
            this.clock = Objects.requireNonNull(clock, "clock");
            return this;
        }

        /// The threads the Character Seats think on; the server's own unless set (ADR 0202).
        public Builder thinking(Executor threads) {
            table.thinking(threads);
            return this;
        }

        /// Binds the server and starts accepting.
        public MatchServer start() throws IOException {
            table.check();
            if (cards == null) {
                throw new IllegalStateException("no card fingerprint");
            }
            return new MatchServer(this);
        }
    }
}
