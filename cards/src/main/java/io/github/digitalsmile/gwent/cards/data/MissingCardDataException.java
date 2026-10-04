package io.github.digitalsmile.gwent.cards.data;

import java.nio.file.Path;

/// No gwent.one dump where [DataFile] looked. The message says how to provide one.
public final class MissingCardDataException extends IllegalStateException {

    private final Path path;

    public MissingCardDataException(Path path) {
        super("No card data at " + path.toAbsolutePath() + ". The game reads the gwent.one dump at runtime (ADR 0017):"
                + " put data.json at the repository root, or point -D" + DataFile.PROPERTY + "=<file> or "
                + DataFile.ENVIRONMENT + " at it.");
        this.path = path;
    }

    /// Where the dump was expected.
    public Path path() {
        return path;
    }
}
