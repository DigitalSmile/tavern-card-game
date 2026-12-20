package io.github.digitalsmile.tavern.net.protocol;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentityTest {

    @Test
    void aDisplayNameIsShortPrintableText() {
        var id = UUID.randomUUID();
        assertDoesNotThrow(() -> new Identity("Geralt z Rivii", id));
        assertDoesNotThrow(() -> new Identity("Йеннифэр", id));
        assertDoesNotThrow(() -> new Identity("x".repeat(Identity.MAX_NAME), id));
        assertThrows(IllegalArgumentException.class, () -> new Identity("x".repeat(Identity.MAX_NAME + 1), id));
        assertThrows(IllegalArgumentException.class, () -> new Identity("  ", id));
        assertThrows(IllegalArgumentException.class, () -> new Identity("a\nb", id));
    }

    @Test
    void eachNewIdentityHasItsOwnId() {
        assertNotEquals(Identity.create("a").id(), Identity.create("a").id());
    }
}
