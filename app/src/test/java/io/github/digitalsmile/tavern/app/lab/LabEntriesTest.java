package io.github.digitalsmile.tavern.app.lab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabEntriesTest {

    private static final String ENTRY = "{\"card\": 5, \"moments\": {\"deploy\": {\"coverage\": \"class\"}}}";

    @Test
    void aWatchedDirectoryIsReadAgainWhenAFileChanges(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("5.json"), ENTRY);
        var entries = LabEntries.watching(dir);
        assertEquals(1, entries.effects().entries().size());
        assertFalse(entries.poll(), "nothing changed");
        Files.writeString(dir.resolve("6.json"), ENTRY.replace("5", "6"));
        assertTrue(entries.poll());
        assertEquals(2, entries.effects().entries().size());
        Files.writeString(dir.resolve("6.json"), "{\"card\": 6, \"moments\": {\"deploy\": {\"coverage\": \"own\"}}}");
        Files.setLastModifiedTime(dir.resolve("6.json"), FileTime.fromMillis(System.currentTimeMillis() + 5000));
        assertTrue(entries.poll());
        assertTrue(entries.error().orElseThrow().contains("6.json"), entries.error().orElseThrow());
        assertEquals(2, entries.effects().entries().size(), "the last good entries play on");
        assertEquals(Optional.of(dir), entries.directory());
    }

    @Test
    void theRepositorysSourcesAreFoundFromTheModuleOrTheRoot(@TempDir Path root) throws IOException {
        Files.createDirectories(root.resolve(LabEntries.SOURCES));
        Files.writeString(root.resolve(LabEntries.SOURCES).resolve("5.json"), ENTRY);
        Files.createDirectories(root.resolve("app"));
        assertEquals(Optional.of(root.resolve(LabEntries.SOURCES)), LabEntries.locate(Optional.empty(), root).directory());
        assertTrue(LabEntries.locate(Optional.empty(), root.resolve("app")).directory().isPresent(), "from a module");
        var elsewhere = Files.createDirectories(root.resolve("x/y/z"));
        assertEquals(Optional.empty(), LabEntries.locate(Optional.empty(), elsewhere).directory(), "bundled");
        assertFalse(LabEntries.bundled().poll());
        assertFalse(LabEntries.bundled().effects().entries().isEmpty());
    }
}
