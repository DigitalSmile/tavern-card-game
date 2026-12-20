package io.github.digitalsmile.tavern.tournament.run.store;

/// A Run that cannot be read or written.
public final class RunStoreException extends RuntimeException {

    public RunStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
