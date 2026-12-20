package io.github.digitalsmile.tavern.net.transport;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FramesTest {

    private static DataInputStream in(byte[] bytes) {
        return new DataInputStream(new ByteArrayInputStream(bytes));
    }

    @Test
    void framesComeBackAsTheyWereWritten() throws IOException {
        var bytes = new ByteArrayOutputStream();
        var out = new DataOutputStream(bytes);
        Frames.write(out, new byte[]{1, 2, 3});
        Frames.write(out, new byte[300]);
        var data = bytes.toByteArray();
        assertArrayEquals(new byte[]{0, 0, 0, 3, 1, 2, 3}, Arrays.copyOf(data, 7));
        var stream = in(data);
        assertArrayEquals(new byte[]{1, 2, 3}, Frames.read(stream, 1024).orElseThrow());
        assertEquals(300, Frames.read(stream, 1024).orElseThrow().length);
        assertTrue(Frames.read(stream, 1024).isEmpty(), "the end between frames");
    }

    @Test
    void aFrameOverTheLimitIsRefusedBeforeItsBody() {
        // a length of 2 GiB with no body: refused on the length alone
        assertThrows(FrameException.class, () -> Frames.read(in(new byte[]{0x7f, -1, -1, -1}), 1024));
        assertThrows(FrameException.class, () -> Frames.read(in(new byte[]{-1, -1, -1, -1}), 1024));
        assertThrows(FrameException.class, () -> Frames.read(in(new byte[]{0, 0, 4, 1}), 1024));
    }

    @Test
    void anEmptyOrCutFrameIsRefused() {
        assertThrows(FrameException.class, () -> Frames.read(in(new byte[]{0, 0, 0, 0}), 1024));
        assertThrows(EOFException.class, () -> Frames.read(in(new byte[]{0, 0, 0, 5, 1, 2}), 1024));
        assertThrows(EOFException.class, () -> Frames.read(in(new byte[]{0, 0}), 1024));
        assertThrows(IllegalArgumentException.class, () -> Frames.write(new DataOutputStream(new ByteArrayOutputStream()), new byte[0]));
    }
}
