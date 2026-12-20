package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Tag("data")
class CardFingerprintTest {

    @Test
    void theSameCardsInAnyOrderHaveTheSameFingerprint() {
        var reversed = new ArrayList<>(Tables.CARDS).reversed();
        assertEquals(Tables.FINGERPRINT, CardFingerprint.of(reversed));
        assertEquals(64, Tables.FINGERPRINT.length());
    }

    @Test
    void oneChangedCardChangesIt() {
        var changed = new ArrayList<>(Tables.CARDS);
        var card = changed.getFirst();
        changed.set(0, new CardDef(card.id(), card.faction(), card.type(), card.color(), card.rarity(), card.power(),
                card.armor(), card.provision(), card.categories(), card.keywords(), card.artId(), card.premium(),
                !card.implemented()));
        assertNotEquals(Tables.FINGERPRINT, CardFingerprint.of(changed));
        assertNotEquals(Tables.FINGERPRINT, CardFingerprint.of(changed.subList(1, changed.size())));
    }
}
