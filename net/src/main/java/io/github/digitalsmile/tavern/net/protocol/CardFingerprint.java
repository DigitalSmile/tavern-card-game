package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;

/// A digest of the card definitions a game plays with (ADR 0197): Views name cards by id, so a client
/// whose cards differ from the host's (another `data.json`) would draw other cards than the ones
/// played. The SHA-256 of every definition's canonical JSON in id order.
public final class CardFingerprint {

    private static final WireCodec CODEC = WireCodec.builder().build();

    private CardFingerprint() {
    }

    public static String of(Collection<CardDef> cards) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every JDK has SHA-256", e);
        }
        cards.stream().sorted(Comparator.comparingInt(CardDef::id)).forEach(card -> {
            digest.update(JsonWriter.compact(CODEC.write(CardDef.class, card)).getBytes(StandardCharsets.UTF_8));
            digest.update((byte) '\n');
        });
        return HexFormat.of().formatHex(digest.digest());
    }
}
