package io.github.digitalsmile.tavern.net.transport;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.util.Objects;

/// How the bytes travel (game-flow 7.5): plain TCP, or TCP under TLS. No NAT traversal: a LAN, a
/// forwarded port or a dedicated host on a reachable machine.
public sealed interface Transport {

    /// Plain TCP.
    Transport PLAIN = new Plain();

    /// A server socket bound to `address` (port 0 for any free one).
    ServerSocket listen(InetSocketAddress address) throws IOException;

    /// A socket connected to `address` within `timeout`.
    Socket connect(InetSocketAddress address, Duration timeout) throws IOException;

    /// TCP under TLS with `context`: the host's has its key, a client's trusts the host's
    /// certificate ([TlsContexts]).
    static Transport tls(SSLContext context) {
        return new Tls(context);
    }

    /// Plain TCP.
    record Plain() implements Transport {

        @Override
        public ServerSocket listen(InetSocketAddress address) throws IOException {
            var server = new ServerSocket();
            server.setReuseAddress(true);
            server.bind(address);
            return server;
        }

        @Override
        public Socket connect(InetSocketAddress address, Duration timeout) throws IOException {
            var socket = new Socket();
            try {
                socket.connect(address, Math.toIntExact(timeout.toMillis()));
            } catch (IOException e) {
                socket.close();
                throw e;
            }
            return socket;
        }
    }

    /// TCP under TLS 1.3.
    record Tls(SSLContext context) implements Transport {

        private static final String[] PROTOCOLS = {"TLSv1.3"};

        public Tls {
            Objects.requireNonNull(context, "context");
        }

        @Override
        public ServerSocket listen(InetSocketAddress address) throws IOException {
            var server = (SSLServerSocket) context.getServerSocketFactory().createServerSocket();
            server.setEnabledProtocols(PROTOCOLS);
            server.setReuseAddress(true);
            server.bind(address);
            return server;
        }

        @Override
        public Socket connect(InetSocketAddress address, Duration timeout) throws IOException {
            var plain = PLAIN.connect(address, timeout);
            try {
                var socket = (SSLSocket) context.getSocketFactory()
                        .createSocket(plain, address.getHostString(), address.getPort(), true);
                socket.setEnabledProtocols(PROTOCOLS);
                socket.startHandshake();
                return socket;
            } catch (IOException e) {
                plain.close();
                throw e;
            }
        }
    }
}
