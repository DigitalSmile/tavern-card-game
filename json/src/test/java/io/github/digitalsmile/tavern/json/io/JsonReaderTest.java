package io.github.digitalsmile.tavern.json.io;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonBoolean;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonReaderTest {

    @Test
    void parsesNestedDocumentAndKeepsMemberOrder() {
        var value = JsonReader.parse("""
                {"b": 1, "a": [true, false, null, -1.5e3, "x"], "c": {}}
                """).asObject();

        assertEquals(List.of("b", "a", "c"), List.copyOf(value.members().keySet()));
        assertEquals(1, value.integer("b"));
        var array = value.array("a");
        assertEquals(JsonBoolean.TRUE, array.get(0));
        assertEquals(JsonBoolean.FALSE, array.get(1));
        assertEquals(JsonNull.INSTANCE, array.get(2));
        assertEquals(new JsonNumber("-1.5e3"), array.get(3));
        assertEquals(new JsonString("x"), array.get(4));
        assertEquals(0, value.object("c").members().size());
    }

    @Test
    void decodesEscapesIncludingUnicodeAndSlash() {
        var value = JsonReader.parse("\"<span>\\u5e0c\\u91cc<\\/span>\\n\\t\\\"q\\\"\"");

        assertEquals("<span>希里</span>\n\t\"q\"", value.asText());
    }

    @Test
    void numericStringsReadAsIntegers() {
        var value = JsonReader.parse("{\"power\": \"6\", \"armor\": 0, \"empty\": \"\"}").asObject();

        assertEquals(6, value.integer("power"));
        assertEquals(0, value.integer("armor"));
        assertEquals(0, value.integer("empty"));
    }

    @Test
    void emptyContainers() {
        assertInstanceOf(JsonArray.class, JsonReader.parse(" [ ] "));
        assertInstanceOf(JsonObject.class, JsonReader.parse("{ }"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[1,]", "{\"a\" 1}", "01", "1.", "tru", "\"abc", "[1] 2", "\"\\x\"", "{1:2}"})
    void rejectsMalformedInput(String text) {
        assertThrows(JsonException.class, () -> JsonReader.parse(text));
    }

    @Test
    void rejectsExcessiveNesting() {
        var deep = "[".repeat(600) + "]".repeat(600);

        assertThrows(JsonException.class, () -> JsonReader.parse(deep));
    }

    @Test
    void missingMemberIsReported() {
        var object = JsonReader.parse("{}").asObject();

        var error = assertThrows(JsonException.class, () -> object.get("id"));
        assertEquals("missing member 'id'", error.getMessage());
    }

    @Test
    void readsABundledResourceBesideItsAnchor() {
        var root = JsonReader.resource(JsonReaderTest.class, "bundled.json").asObject();

        assertEquals(1, root.integer("schema"));
        assertEquals(List.of("a", "b"), root.array("words").map(JsonValue::asText));
        assertEquals(root, JsonReader.resource(JsonReader.class, "/io/github/digitalsmile/tavern/json/io/bundled.json"));
    }

    @Test
    void aMissingResourceIsReported() {
        var error = assertThrows(IllegalStateException.class,
                () -> JsonReader.resource(JsonReaderTest.class, "none.json"));

        assertEquals("no bundled none.json beside " + JsonReaderTest.class.getName(), error.getMessage());
    }
}
