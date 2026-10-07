package io.github.digitalsmile.gwent.profile.store;

/// A profile could not be written.
public final class ProfileStoreException extends RuntimeException {

    public ProfileStoreException(String message) {
        super(message);
    }

    public ProfileStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
