package io.github.digitalsmile.tavern.cards.data;

import java.nio.file.Path;

/// No card database dump where [DataFile] looked. The message says how to provide one.
public final class MissingCardDataException extends IllegalStateException {

    private final Path path;

    public MissingCardDataException(Path path) {
        super("No card data at " + path.toAbsolutePath() + ". Run ./gradlew prepareCardData from the repository root"
                + " or supply an existing data.json using -D" + DataFile.PROPERTY + "=<file> or "
                + DataFile.ENVIRONMENT + ".");
        this.path = path;
    }

    /// Where the dump was expected.
    public Path path() {
        return path;
    }
}
