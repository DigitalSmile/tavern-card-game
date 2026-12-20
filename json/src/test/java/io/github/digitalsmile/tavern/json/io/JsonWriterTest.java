package io.github.digitalsmile.tavern.json.io;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class JsonWriterTest {

    private static final JsonObject SAMPLE = JsonObject.builder()
            .put("id", 112101)
            .put("name", "Ciri \"Zireael\"\n")
            .put("premium", true)
            .put("lines", JsonArray.ofStrings(List.of("CIRI_Q111_00536478")))
            .put("empty", new JsonArray(List.of()))
            .put("missing", (String) null)
            .build();

    @Test
    void compactOutput() {
        assertEquals("{\"id\":112101,\"name\":\"Ciri \\\"Zireael\\\"\\n\",\"premium\":true,"
                + "\"lines\":[\"CIRI_Q111_00536478\"],\"empty\":[],\"missing\":null}", JsonWriter.compact(SAMPLE));
    }

    @Test
    void prettyOutputRoundTrips() {
        var text = JsonWriter.pretty(SAMPLE);

        assertEquals(SAMPLE, JsonReader.parse(text));
        assertEquals("""
                {
                  "id": 112101,
                  "name": "Ciri \\"Zireael\\"\\n",
                  "premium": true,
                  "lines": [
                    "CIRI_Q111_00536478"
                  ],
                  "empty": [],
                  "missing": null
                }
                """, text);
    }

    @Test
    void controlCharactersAreEscaped() {
        assertEquals("\"a\\u0001b\"", JsonWriter.compact(JsonValue.of("a\u0001b")));
    }

    @Test
    void writeFileUsesNormalPermissionsNotOwnerOnly(@TempDir Path dir) throws IOException {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        var reference = Files.createFile(dir.resolve("reference"));
        var file = dir.resolve("out.json");

        JsonWriter.writeFile(file, SAMPLE);

        assertEquals(Files.getPosixFilePermissions(reference), Files.getPosixFilePermissions(file));
    }

    @Test
    void writeFileReplacesAtomically(@TempDir Path dir) throws IOException {
        var file = dir.resolve("nested/out.json");

        JsonWriter.writeFile(file, SAMPLE);
        JsonWriter.writeFile(file, JsonValue.of(1));

        assertEquals("1\n", Files.readString(file));
        try (var listing = Files.list(file.getParent())) {
            assertEquals(1, listing.count());
        }
    }
}
