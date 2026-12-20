package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.net.transport.Transport;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketException;
import java.util.Objects;
import java.util.Optional;

/// Takes clients in for a host (ADR 0197, ADR 0199): it accepts connections on a socket of its own and
/// hands each one's opening, messages and end to the host's [Guests], on the host's thread.
public final class Acceptor implements AutoCloseable {

    private final ServerSocket socket;
    private final WireCodec codec;
    private final HostThread thread;
    private final Guests guests;

    /// Binds `address` over `transport` and starts accepting.
    public Acceptor(Transport transport, InetSocketAddress address, WireCodec codec, HostThread thread, Guests guests)
            throws IOException {
        this.codec = Objects.requireNonNull(codec, "codec");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.guests = Objects.requireNonNull(guests, "guests");
        socket = transport.listen(address);
        Thread.ofVirtual().name("accept " + socket.getLocalSocketAddress()).start(this::acceptLoop);
    }

    /// Why a host refuses `hello` whatever it hosts: another protocol, other cards; empty when it may
    /// come in.
    public static Optional<String> refusal(Hello hello, String cards) {
        if (hello.protocol() != Protocol.VERSION) {
            return Optional.of("protocol " + hello.protocol() + ", the host speaks " + Protocol.VERSION);
        }
        if (!hello.cards().equals(cards)) {
            return Optional.of("other cards than the host's");
        }
        return Optional.empty();
    }

    public InetSocketAddress address() {
        return (InetSocketAddress) socket.getLocalSocketAddress();
    }

    /// Stops accepting; the connections already in stay.
    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException _) {
            // closing anyway
        }
    }

    private void acceptLoop() {
        while (!socket.isClosed()) {
            try {
                var peer = socket.accept();
                var connection = new Connection<>(peer, codec, ClientMessage.class, ServerMessage.class,
                        Protocol.CLIENT_FRAME_LIMIT);
                thread.post(() -> guests.opened(connection));
                connection.start(new Connection.Listener<>() {
                    @Override
                    public void received(ClientMessage message) {
                        thread.post(() -> {
                            if (!connection.closed()) {
                                guests.received(connection, message);
                            }
                        });
                    }

                    @Override
                    public void closed(Optional<Throwable> why) {
                        thread.post(() -> guests.closed(connection));
                    }
                });
            } catch (SocketException _) {
                return;
            } catch (IOException _) {
                // one failed handshake; keep accepting
            }
        }
    }

    /// What a host does with its clients, on its thread.
    public interface Guests {

        void opened(Connection<ClientMessage, ServerMessage> guest);

        void received(Connection<ClientMessage, ServerMessage> guest, ClientMessage message);

        void closed(Connection<ClientMessage, ServerMessage> guest);
    }
}
