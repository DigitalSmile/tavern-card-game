package io.github.digitalsmile.tavern.cards.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataFileTest {

    @TempDir
    Path dir;

    @Test
    void thePropertyWinsOverTheEnvironment() throws Exception {
        var property = Files.writeString(dir.resolve("a.json"), "{}");
        var environment = Files.writeString(dir.resolve("b.json"), "{}");

        assertEquals(property, DataFile.locate(settings(DataFile.PROPERTY, property), settings(DataFile.ENVIRONMENT, environment)));
        assertEquals(environment, DataFile.locate(settings("other", property), settings(DataFile.ENVIRONMENT, environment)));
    }

    @Test
    void blankSettingsAreIgnored() throws Exception {
        var environment = Files.writeString(dir.resolve("b.json"), "{}");

        assertEquals(environment, DataFile.locate(_ -> " ", settings(DataFile.ENVIRONMENT, environment)));
    }

    @Test
    void aMissingFileExplainsHowToProvideTheDump() {
        var missing = dir.resolve("nothing.json");

        var error = assertThrows(MissingCardDataException.class,
                () -> DataFile.locate(settings(DataFile.PROPERTY, missing), _ -> null));

        assertEquals(missing, error.path());
        assertTrue(error.getMessage().contains(missing.toAbsolutePath().toString()), error.getMessage());
        assertTrue(error.getMessage().contains("./gradlew prepareCardData"));
        assertTrue(error.getMessage().contains("-Dtavern.data") && error.getMessage().contains("TAVERN_DATA"));
    }

    @Test
    void withoutSettingsTheWorkingDirectoryIsTried() {
        // The test JVM runs in the module directory, which has no data.json of its own.
        var error = assertThrows(MissingCardDataException.class, () -> DataFile.locate(_ -> null, _ -> null));

        assertEquals(DataFile.DEFAULT, error.path());
    }

    @Test
    void theNamedFileNeedNotExistAndIsEmptyWithoutSettings() {
        var missing = dir.resolve("nothing.json");

        assertEquals(Optional.of(missing), DataFile.named(settings(DataFile.PROPERTY, missing), _ -> null));
        assertEquals(Optional.of(missing), DataFile.named(_ -> " ", settings(DataFile.ENVIRONMENT, missing)));
        assertEquals(Optional.empty(), DataFile.named(_ -> null, _ -> null));
    }

    private static UnaryOperator<String> settings(String key, Path value) {
        return Map.of(key, value.toString())::get;
    }
}
