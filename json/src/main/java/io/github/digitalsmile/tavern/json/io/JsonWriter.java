package io.github.digitalsmile.tavern.json.io;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonBoolean;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/// Serializes [JsonValue] trees, compact or pretty-printed with two-space indentation.
public final class JsonWriter {

    private final boolean pretty;
    private final StringBuilder out = new StringBuilder();

    private JsonWriter(boolean pretty) {
        this.pretty = pretty;
    }

    public static String compact(JsonValue value) {
        return new JsonWriter(false).write(value, 0).out.toString();
    }

    public static String pretty(JsonValue value) {
        return new JsonWriter(true).write(value, 0).out.append('\n').toString();
    }

    /// Writes pretty JSON through a temp file and an atomic move, so readers never see half a file.
    /// The temp file is created like any other file (honouring the umask), not owner-only.
    public static void writeFile(Path file, JsonValue value) throws IOException {
        var parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        var temp = parent.resolve("." + file.getFileName() + "." + UUID.randomUUID() + ".tmp");
        try {
            Files.writeString(temp, pretty(value), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private JsonWriter write(JsonValue value, int indent) {
        switch (value) {
            case JsonObject(var members) -> {
                if (members.isEmpty()) {
                    out.append("{}");
                    break;
                }
                out.append('{');
                var first = true;
                for (var entry : members.entrySet()) {
                    if (!first) {
                        out.append(',');
                    }
                    first = false;
                    newline(indent + 1);
                    string(entry.getKey());
                    out.append(pretty ? ": " : ":");
                    write(entry.getValue(), indent + 1);
                }
                newline(indent);
                out.append('}');
            }
            case JsonArray(var values) -> {
                if (values.isEmpty()) {
                    out.append("[]");
                    break;
                }
                out.append('[');
                for (var i = 0; i < values.size(); i++) {
                    if (i > 0) {
                        out.append(',');
                    }
                    newline(indent + 1);
                    write(values.get(i), indent + 1);
                }
                newline(indent);
                out.append(']');
            }
            case JsonString(var text) -> string(text);
            case JsonNumber(var text) -> out.append(text);
            case JsonBoolean(var flag) -> out.append(flag);
            case JsonNull _ -> out.append("null");
        }
        return this;
    }

    private void newline(int indent) {
        if (pretty) {
            out.append('\n').repeat("  ", indent);
        }
    }

    private void string(String text) {
        out.append('"');
        for (var i = 0; i < text.length(); i++) {
            var c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20) {
                        out.append("\\u%04x".formatted((int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }
}
