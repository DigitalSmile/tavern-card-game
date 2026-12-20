package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.net.protocol.CardFingerprint;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.Optional;

/// Where a server listens and whom it lets in, as its builder sets them: the [Transport], the address it binds,
/// the host others are told when it is not the bound one, and the host's [CardFingerprint]. The match server,
/// the lobby and the control channel each start from [#LOOPBACK].
///
/// @param transport how clients connect
/// @param address   the address bound
/// @param shared    the host others are told, on the bound port; the bound address when empty
/// @param cards     the host's card fingerprint; a server needs one to start ([#fingerprint()])
public record Endpoint(Transport transport, InetSocketAddress address, Optional<InetAddress> shared,
                       Optional<String> cards) {

    /// Plain TCP on the loopback address, a free port, no card fingerprint yet.
    public static final Endpoint LOOPBACK = new Endpoint(Transport.PLAIN,
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), Optional.empty(), Optional.empty());

    public Endpoint {
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(address, "address");
        Objects.requireNonNull(shared, "shared");
        Objects.requireNonNull(cards, "cards");
    }

    public Endpoint withTransport(Transport value) {
        return new Endpoint(Objects.requireNonNull(value, "transport"), address, shared, cards);
    }

    public Endpoint withAddress(InetSocketAddress value) {
        return new Endpoint(transport, Objects.requireNonNull(value, "address"), shared, cards);
    }

    public Endpoint withShared(InetAddress host) {
        return new Endpoint(transport, address, Optional.of(Objects.requireNonNull(host, "host")), cards);
    }

    public Endpoint withCards(String fingerprint) {
        return new Endpoint(transport, address, shared,
                Optional.of(Objects.requireNonNull(fingerprint, "fingerprint")));
    }

    /// The host's card fingerprint.
    ///
    /// @throws IllegalStateException when none was set
    public String fingerprint() {
        return cards.orElseThrow(() -> new IllegalStateException("no card fingerprint"));
    }

    /// Binds [#address] over [#transport] and starts accepting, the messages read by `catalog`'s
    /// [Protocol#codec] and handed to `guests` on `thread`.
    public Acceptor accept(CardCatalog catalog, HostThread thread, Acceptor.Guests guests) throws IOException {
        return new Acceptor(transport, address, Protocol.codec(catalog), thread, guests);
    }

    /// Why the server refuses `hello` whatever it hosts ([Acceptor#refusal]); empty when it may come in.
    public Optional<String> refusal(Hello hello) {
        return Acceptor.refusal(hello, fingerprint());
    }

    /// The address others are told for `bound`: [#shared] on its port, else `bound` itself.
    public InetSocketAddress told(InetSocketAddress bound) {
        return shared.map(host -> new InetSocketAddress(host, bound.getPort())).orElse(bound);
    }
}
