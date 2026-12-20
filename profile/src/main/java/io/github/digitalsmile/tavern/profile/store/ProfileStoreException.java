package io.github.digitalsmile.tavern.profile.store;

/// A profile could not be written.
public final class ProfileStoreException extends RuntimeException {

    public ProfileStoreException(String message) {
        super(message);
    }

    public ProfileStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
