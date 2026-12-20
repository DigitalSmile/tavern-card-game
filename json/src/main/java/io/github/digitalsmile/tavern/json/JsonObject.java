package io.github.digitalsmile.tavern.json;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.SequencedMap;

/// A JSON object that keeps member order, so written files diff cleanly.
public record JsonObject(SequencedMap<String, JsonValue> members) implements JsonValue {

    public JsonObject {
        members = Collections.unmodifiableSequencedMap(new LinkedHashMap<>(members));
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean has(String key) {
        return members.containsKey(key);
    }

    public Optional<JsonValue> find(String key) {
        return Optional.ofNullable(members.get(key));
    }

    public JsonValue get(String key) {
        var value = members.get(key);
        if (value == null) {
            throw new JsonException("missing member '" + key + "'");
        }
        return value;
    }

    public String string(String key) {
        return get(key).asText();
    }

    public String string(String key, String fallback) {
        return find(key).map(JsonValue::asText).orElse(fallback);
    }

    public int integer(String key) {
        return get(key).asInt();
    }

    public long longInteger(String key) {
        return get(key).asLong();
    }

    public boolean bool(String key, boolean fallback) {
        return switch (members.get(key)) {
            case JsonBoolean(var value) -> value;
            case null -> fallback;
            default -> throw new JsonException("member '" + key + "' is not a boolean");
        };
    }

    public JsonObject object(String key) {
        return get(key).asObject();
    }

    public JsonArray array(String key) {
        return get(key).asArray();
    }

    /// Mutable builder; `put` overwrites an existing member in place.
    public static final class Builder {

        private final SequencedMap<String, JsonValue> members = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder put(String key, JsonValue value) {
            members.put(key, value);
            return this;
        }

        public Builder put(String key, String value) {
            return put(key, value == null ? JsonNull.INSTANCE : JsonValue.of(value));
        }

        public Builder put(String key, long value) {
            return put(key, JsonValue.of(value));
        }

        public Builder put(String key, boolean value) {
            return put(key, JsonValue.of(value));
        }

        public JsonObject build() {
            return new JsonObject(members);
        }
    }
}
