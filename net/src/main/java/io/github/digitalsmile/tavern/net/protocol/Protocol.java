package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.json.codec.Adapter;
import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.time.Duration;
import java.util.UUID;

/// The multiplayer protocol's constants and its codec (ADR 0197).
public final class Protocol {

    /// The protocol's version; a host refuses a client of another. 2: the timers (ADR 0198); 3: the lobby
    /// (ADR 0199); 4: the Series (ADR 0200); 5: a dedicated host's control channel (ADR 0201); 6: multiplayer
    /// Cups (ADR 0202); 7: a Series' entrants as their `Side` and its pairs as a `Pair`, a Cup's Series with its
    /// `SeriesOutcome` (ADR 0229); 8: the `run` rule set, its Stakes, Pot, repairs and what each person holds
    /// (ADR 0231); 9: pausing and loading a hosted Cup (ADR 0232); 10: the Tavern replay header.
    public static final int VERSION = 10;
    /// The longest frame a host reads: a client sends only small messages.
    public static final int CLIENT_FRAME_LIMIT = 64 * 1024;
    /// The longest frame a client reads: a View with the whole table.
    public static final int SERVER_FRAME_LIMIT = 8 * 1024 * 1024;

    private Protocol() {
    }

    /// The codec of both message types: a card definition travels as its id, read back from
    /// `catalog`; an identity's id as its text; a time in milliseconds.
    public static WireCodec codec(CardCatalog catalog) {
        var codec = WireCodec.builder()
                .adapt(CardDef.class, Adapter.ofInt(CardDef::id, id -> catalog.find(id)
                        .orElseThrow(() -> new IllegalArgumentException("unknown card id " + id))))
                .adapt(UUID.class, Adapter.ofString(UUID::toString, UUID::fromString))
                .adapt(Duration.class, Adapter.ofLong(Duration::toMillis, Duration::ofMillis))
                .build();
        codec.check(ClientMessage.class);
        codec.check(ServerMessage.class);
        return codec;
    }
}
