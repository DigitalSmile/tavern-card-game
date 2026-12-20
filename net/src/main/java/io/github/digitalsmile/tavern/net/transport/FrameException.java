package io.github.digitalsmile.tavern.net.transport;

import java.io.IOException;
import java.io.Serial;

/// A frame the reader refuses: empty, or over its limit.
public final class FrameException extends IOException {

    @Serial
    private static final long serialVersionUID = 1L;

    public FrameException(String message) {
        super(message);
    }
}
