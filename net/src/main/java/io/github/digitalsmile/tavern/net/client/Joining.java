package io.github.digitalsmile.tavern.net.client;

import io.github.digitalsmile.tavern.net.protocol.CardFingerprint;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Collection;
import java.util.Objects;

/// Where and as whom a [MatchClient] connects.
///
/// @param catalog     the cards the host's Views name by id
/// @param fingerprint their [CardFingerprint], which the host compares with its own
/// @param timeout     how long connecting may take
public record Joining(Transport transport, InetSocketAddress address, Identity identity, CardCatalog catalog,
                      String fingerprint, Duration timeout) {

    /// How long connecting may take unless set.
    public static final Duration TIMEOUT = Duration.ofSeconds(10);

    public Joining {
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(address, "address");
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(fingerprint, "fingerprint");
        Objects.requireNonNull(timeout, "timeout");
    }

    /// Joining `address` over `transport` as `identity`, with the game's `cards`.
    public static Joining of(Transport transport, InetSocketAddress address, Identity identity,
                             Collection<CardDef> cards) {
        return new Joining(transport, address, identity, CardCatalog.of(cards), CardFingerprint.of(cards), TIMEOUT);
    }
}
