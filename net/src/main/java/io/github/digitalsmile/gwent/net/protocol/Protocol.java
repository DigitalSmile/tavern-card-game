package io.github.digitalsmile.gwent.net.protocol;

import io.github.digitalsmile.gwent.net.wire.Adapter;
import io.github.digitalsmile.gwent.net.wire.WireCodec;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;

import java.util.UUID;

/// The multiplayer protocol's constants and its codec (ADR 0197).
public final class Protocol {

    /// The protocol's version; a host refuses a client of another.
    public static final int VERSION = 1;
    /// The longest frame a host reads: a client sends only small messages.
    public static final int CLIENT_FRAME_LIMIT = 64 * 1024;
    /// The longest frame a client reads: a View with the whole table.
    public static final int SERVER_FRAME_LIMIT = 8 * 1024 * 1024;

    private Protocol() {
    }

    /// The codec of both message types: a card definition travels as its id, read back from
    /// `catalog`; an identity's id as its text.
    public static WireCodec codec(CardCatalog catalog) {
        var codec = WireCodec.builder()
                .adapt(CardDef.class, Adapter.ofInt(CardDef::id, id -> catalog.find(id)
                        .orElseThrow(() -> new IllegalArgumentException("unknown card id " + id))))
                .adapt(UUID.class, Adapter.ofString(UUID::toString, UUID::fromString))
                .build();
        codec.check(ClientMessage.class);
        codec.check(ServerMessage.class);
        return codec;
    }
}
