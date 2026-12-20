package io.github.digitalsmile.tavern.cards.fixture;

import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/// A synthetic six-card dump in the card database shape (`fixtures/data.json`), for tests that must
/// not depend on the real one: a Nilfgaard gold with premium art, a Northern Realms bronze with
/// mixed-case keywords, a Neutral token without ability text, a Syndicate card, a Monsters
/// leader ability and a Skellige special that refers to coins.
public final class FixtureDump {

    private static final String RESOURCE = "/fixtures/data.json";

    private FixtureDump() {
    }

    /// The fixture as a file. It ships inside the test fixtures jar, so the first call copies it
    /// to a temporary file (deleted when the JVM exits).
    public static Path path() {
        return Copy.FILE;
    }

    public static Dump read() {
        try {
            return DumpReader.read(path());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class Copy {

        static final Path FILE = copy();

        private static Path copy() {
            try (var in = Objects.requireNonNull(FixtureDump.class.getResourceAsStream(RESOURCE), RESOURCE)) {
                var file = Files.createTempFile("tavern-fixture-", ".json");
                file.toFile().deleteOnExit();
                Files.write(file, in.readAllBytes());
                return file;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
