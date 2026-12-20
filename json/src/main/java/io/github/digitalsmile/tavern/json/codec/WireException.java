package io.github.digitalsmile.tavern.json.codec;

import java.io.Serial;

/// A value a [WireCodec] cannot carry, or JSON that is not a value of the type asked for: a peer that speaks
/// another protocol, one that sends something it should not, or a file that is not what it should be.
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
