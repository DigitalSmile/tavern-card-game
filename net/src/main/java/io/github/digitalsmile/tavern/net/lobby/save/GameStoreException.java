package io.github.digitalsmile.tavern.net.lobby.save;

import java.io.Serial;

/// A paused game that cannot be kept or read (ADR 0232).
public final class GameStoreException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public GameStoreException(String message, Throwable cause) {
        super(message, cause);
    }

    public GameStoreException(String message) {
        super(message);
    }
}
