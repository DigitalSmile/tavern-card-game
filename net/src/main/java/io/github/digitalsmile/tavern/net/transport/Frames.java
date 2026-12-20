package io.github.digitalsmile.tavern.net.transport;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.Optional;

/// Length-prefixed frames (game-flow 7.5, ADR 0197): a four-byte big-endian length, then that many
/// bytes. A frame longer than the reader's limit, or of no bytes, ends the connection before its body
/// is read, so a peer cannot make the other side hold more than the limit.
public final class Frames {

    private Frames() {
    }

    /// Writes one frame of `payload`.
    public static void write(DataOutputStream out, byte[] payload) throws IOException {
        if (payload.length == 0) {
            throw new IllegalArgumentException("an empty frame");
        }
        out.writeInt(payload.length);
        out.write(payload);
        out.flush();
    }

    /// The next frame's payload, or empty when the stream ended between frames.
    ///
    /// @throws FrameException if the frame is empty or longer than `limit`
    /// @throws EOFException   if the stream ended inside a frame
    public static Optional<byte[]> read(DataInputStream in, int limit) throws IOException {
        int first = in.read();
        if (first < 0) {
            return Optional.empty();
        }
        int length = first << 24 | in.readUnsignedByte() << 16 | in.readUnsignedByte() << 8 | in.readUnsignedByte();
        if (length <= 0 || length > limit) {
            throw new FrameException("a frame of " + Integer.toUnsignedString(length) + " bytes, the limit is " + limit);
        }
        var payload = new byte[length];
        in.readFully(payload);
        return Optional.of(payload);
    }
}
