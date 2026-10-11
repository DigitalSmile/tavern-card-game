package io.github.digitalsmile.gwent.net.wire;

import java.io.Serial;

/// A value the wire cannot carry, or JSON that is not a value of the type asked for: a peer that
/// speaks another protocol, or one that sends something it should not.
public final class WireException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public WireException(String message) {
        super(message);
    }

    public WireException(String message, Throwable cause) {
        super(message, cause);
    }
}
