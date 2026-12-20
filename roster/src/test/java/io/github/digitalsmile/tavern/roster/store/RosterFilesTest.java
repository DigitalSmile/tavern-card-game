package io.github.digitalsmile.tavern.roster.store;

import io.github.digitalsmile.tavern.json.JsonException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RosterFilesTest {

    @Test
    void withoutADirectoryTheResourcesAreRead() {
        var pool = RosterFiles.read("deck/pool.json", Optional.empty()).asObject().array("decks");
        assertEquals(40, pool.values().size());
        assertThrows(JsonException.class, () -> RosterFiles.read("deck/none.json", Optional.empty()));
    }

    @Test
    void aDirectoryIsReadInsteadOfTheResources(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("deck"));
        Files.writeString(dir.resolve("deck/pool.json"), "{\"decks\": [\"nr-siege\"]}");
        var pool = RosterFiles.read("deck/pool.json", Optional.of(dir)).asObject().array("decks");
        assertEquals(1, pool.values().size());
        // and: a file it lacks is not taken from the resources
        assertThrows(JsonException.class, () -> RosterFiles.read("character/roster.json", Optional.of(dir)));
    }
}
