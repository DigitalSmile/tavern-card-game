package io.github.digitalsmile.tavern.json;

/// Malformed JSON or a value of an unexpected type.
public final class JsonException extends RuntimeException {

    public JsonException(String message) {
        super(message);
    }

    public JsonException(String message, Throwable cause) {
        super(message, cause);
    }
}
