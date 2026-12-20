package io.github.digitalsmile.tavern.tools.common;

/// Bad command line; the message is shown to the user together with the usage text.
public final class UsageException extends RuntimeException {

    public UsageException(String message) {
        super(message);
    }
}
