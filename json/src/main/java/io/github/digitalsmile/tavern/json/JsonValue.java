package io.github.digitalsmile.tavern.json;

/// A parsed JSON value. The hierarchy is sealed so that consumers can `switch` exhaustively.
public sealed interface JsonValue permits JsonObject, JsonArray, JsonString, JsonNumber, JsonBoolean, JsonNull {

    static JsonString of(String value) {
        return new JsonString(value);
    }

    static JsonNumber of(long value) {
        return new JsonNumber(Long.toString(value));
    }

    static JsonBoolean of(boolean value) {
        return value ? JsonBoolean.TRUE : JsonBoolean.FALSE;
    }

    /// Text form of a scalar, the way loosely typed sources (like the card database API) expect it.
    default String asText() {
        return switch (this) {
            case JsonString(var value) -> value;
            case JsonNumber(var text) -> text;
            case JsonBoolean(var value) -> Boolean.toString(value);
            case JsonNull _ -> "";
            case JsonObject _, JsonArray _ -> throw new JsonException("not a scalar: " + getClass().getSimpleName());
        };
    }

    /// Integer value; numeric strings are accepted because the source API mixes both.
    default long asLong() {
        return switch (this) {
            case JsonNumber number -> number.longValue();
            case JsonString(var value) when !value.isBlank() -> parseLong(value.strip());
            case JsonString _, JsonNull _ -> 0L;
            case JsonBoolean(var value) -> value ? 1L : 0L;
            case JsonObject _, JsonArray _ -> throw new JsonException("not a number: " + getClass().getSimpleName());
        };
    }

    default int asInt() {
        return Math.toIntExact(asLong());
    }

    default JsonObject asObject() {
        if (this instanceof JsonObject object) {
            return object;
        }
        throw new JsonException("not an object: " + getClass().getSimpleName());
    }

    default JsonArray asArray() {
        if (this instanceof JsonArray array) {
            return array;
        }
        throw new JsonException("not an array: " + getClass().getSimpleName());
    }

    private static long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new JsonException("not an integer: '" + text + "'", e);
        }
    }
}
