package io.github.digitalsmile.gwent.rules.hash;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class Fnv1a64Test {

    @Test
    void matchesPublishedVectors() {
        assertEquals(0xcbf29ce484222325L, new Fnv1a64().value());
        assertEquals(0xaf63dc4c8601ec8cL, new Fnv1a64().putByte('a').value());
        var foobar = new Fnv1a64();
        for (char c : "foobar".toCharArray()) {
            foobar.putByte(c);
        }
        assertEquals(0x85944171f73967e8L, foobar.value());
    }

    @Test
    void intsAreLittleEndianBytes() {
        var bytes = new Fnv1a64().putByte(0x04).putByte(0x03).putByte(0x02).putByte(0x01);
        assertEquals(bytes.value(), new Fnv1a64().putInt(0x01020304).value());
        assertEquals(new Fnv1a64().putInt(1).putInt(0).value(), new Fnv1a64().putLong(1).value());
    }

    @Test
    void orderMatters() {
        assertNotEquals(new Fnv1a64().putInt(1).putInt(2).value(), new Fnv1a64().putInt(2).putInt(1).value());
    }

    @Test
    void formatsAsSixteenHexDigits() {
        assertEquals("00000000000000ff", Fnv1a64.hex(255));
    }
}
