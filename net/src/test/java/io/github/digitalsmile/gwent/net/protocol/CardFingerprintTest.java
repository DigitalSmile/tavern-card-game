package io.github.digitalsmile.gwent.net.protocol;

import io.github.digitalsmile.gwent.net.fixture.Tables;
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
        changed.set(0, card.withImplemented(!card.implemented()));
        assertNotEquals(Tables.FINGERPRINT, CardFingerprint.of(changed));
        assertNotEquals(Tables.FINGERPRINT, CardFingerprint.of(changed.subList(1, changed.size())));
    }
}
