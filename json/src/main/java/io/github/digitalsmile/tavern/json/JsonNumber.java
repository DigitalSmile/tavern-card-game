package io.github.digitalsmile.tavern.json;

import java.math.BigDecimal;
import java.util.Objects;

/// A number kept in its source text so that no precision is lost between read and write.
public record JsonNumber(String text) implements JsonValue {

    public JsonNumber {
        Objects.requireNonNull(text, "text");
    }

    public long longValue() {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException _) {
            return new BigDecimal(text).longValueExact();
        }
    }

    public double doubleValue() {
        return Double.parseDouble(text);
    }
}
