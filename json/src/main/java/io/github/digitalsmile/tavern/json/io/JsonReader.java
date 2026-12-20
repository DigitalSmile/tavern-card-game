package io.github.digitalsmile.tavern.json.io;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonBoolean;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;

/// Recursive-descent RFC 8259 parser over an in-memory string.
///
/// The whole document is held as one string: the largest input is the 22 MB the card database dump,
/// which parses in well under a second this way.
public final class JsonReader {

    private static final int MAX_DEPTH = 512;

    private final String text;
    private int pos;
    private int depth;

    private JsonReader(String text) {
        this.text = text;
    }

    public static JsonValue parse(String text) {
        var reader = new JsonReader(text);
        reader.skipWhitespace();
        var value = reader.readValue();
        reader.skipWhitespace();
        if (reader.pos != text.length()) {
            throw reader.error("trailing content");
        }
        return value;
    }

    public static JsonValue read(Path file) throws IOException {
        return parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    /// The bundled resource `name`, looked up beside `anchor` as [Class#getResourceAsStream] does
    /// (a name without a leading `/` is relative to the anchor's package).
    ///
    /// @throws IllegalStateException when the resource is not there
    /// @throws UncheckedIOException  when it cannot be read
    /// @throws JsonException         when it is not JSON
    public static JsonValue resource(Class<?> anchor, String name) {
        try (InputStream in = anchor.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("no bundled " + name + " beside " + anchor.getName());
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private JsonValue readValue() {
        if (pos >= text.length()) {
            throw error("unexpected end of input");
        }
        return switch (text.charAt(pos)) {
            case '{' -> readObject();
            case '[' -> readArray();
            case '"' -> new JsonString(readString());
            case 't' -> literal("true", JsonBoolean.TRUE);
            case 'f' -> literal("false", JsonBoolean.FALSE);
            case 'n' -> literal("null", JsonNull.INSTANCE);
            case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> readNumber();
            default -> throw error("unexpected character '" + text.charAt(pos) + "'");
        };
    }

    private JsonObject readObject() {
        enter();
        pos++;
        var members = new LinkedHashMap<String, JsonValue>();
        skipWhitespace();
        if (peek() == '}') {
            pos++;
            depth--;
            return new JsonObject(members);
        }
        while (true) {
            skipWhitespace();
            if (peek() != '"') {
                throw error("expected member name");
            }
            var key = readString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            members.put(key, readValue());
            skipWhitespace();
            var next = next();
            if (next == '}') {
                depth--;
                return new JsonObject(members);
            }
            if (next != ',') {
                throw error("expected ',' or '}'");
            }
        }
    }

    private JsonArray readArray() {
        enter();
        pos++;
        var values = new ArrayList<JsonValue>();
        skipWhitespace();
        if (peek() == ']') {
            pos++;
            depth--;
            return new JsonArray(values);
        }
        while (true) {
            skipWhitespace();
            values.add(readValue());
            skipWhitespace();
            var next = next();
            if (next == ']') {
                depth--;
                return new JsonArray(values);
            }
            if (next != ',') {
                throw error("expected ',' or ']'");
            }
        }
    }

    private String readString() {
        pos++;
        var start = pos;
        // Fast path: no escapes.
        while (pos < text.length()) {
            var c = text.charAt(pos);
            if (c == '"') {
                return text.substring(start, pos++);
            }
            if (c == '\\') {
                break;
            }
            if (c < 0x20) {
                throw error("control character in string");
            }
            pos++;
        }
        var sb = new StringBuilder(pos - start + 16).append(text, start, pos);
        while (true) {
            if (pos >= text.length()) {
                throw error("unterminated string");
            }
            var c = text.charAt(pos++);
            switch (c) {
                case '"' -> {
                    return sb.toString();
                }
                case '\\' -> sb.append(readEscape());
                default -> {
                    if (c < 0x20) {
                        throw error("control character in string");
                    }
                    sb.append(c);
                }
            }
        }
    }

    private char readEscape() {
        if (pos >= text.length()) {
            throw error("unterminated escape");
        }
        return switch (text.charAt(pos++)) {
            case '"' -> '"';
            case '\\' -> '\\';
            case '/' -> '/';
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> {
                if (pos + 4 > text.length()) {
                    throw error("truncated unicode escape");
                }
                try {
                    var code = (char) Integer.parseInt(text, pos, pos + 4, 16);
                    pos += 4;
                    yield code;
                } catch (NumberFormatException _) {
                    throw error("bad unicode escape");
                }
            }
            default -> throw error("bad escape '\\" + text.charAt(pos - 1) + "'");
        };
    }

    private JsonNumber readNumber() {
        var start = pos;
        if (peek() == '-') {
            pos++;
        }
        if (peek() == '0') {
            pos++;
        } else {
            requireDigits();
        }
        if (peek() == '.') {
            pos++;
            requireDigits();
        }
        if (peek() == 'e' || peek() == 'E') {
            pos++;
            if (peek() == '+' || peek() == '-') {
                pos++;
            }
            requireDigits();
        }
        return new JsonNumber(text.substring(start, pos));
    }

    private void requireDigits() {
        var start = pos;
        while (pos < text.length() && text.charAt(pos) >= '0' && text.charAt(pos) <= '9') {
            pos++;
        }
        if (pos == start) {
            throw error("expected digit");
        }
    }

    private JsonValue literal(String word, JsonValue value) {
        if (!text.startsWith(word, pos)) {
            throw error("expected '" + word + "'");
        }
        pos += word.length();
        return value;
    }

    private void enter() {
        if (++depth > MAX_DEPTH) {
            throw error("nesting deeper than " + MAX_DEPTH);
        }
    }

    private void skipWhitespace() {
        while (pos < text.length()) {
            switch (text.charAt(pos)) {
                case ' ', '\t', '\n', '\r' -> pos++;
                default -> {
                    return;
                }
            }
        }
    }

    private char peek() {
        return pos < text.length() ? text.charAt(pos) : '\0';
    }

    private char next() {
        if (pos >= text.length()) {
            throw error("unexpected end of input");
        }
        return text.charAt(pos++);
    }

    private void expect(char c) {
        if (next() != c) {
            pos--;
            throw error("expected '" + c + "'");
        }
    }

    private JsonException error(String message) {
        return new JsonException(message + " at offset " + pos);
    }
}
