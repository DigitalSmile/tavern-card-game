package io.github.digitalsmile.gwent.cards.data;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.UnaryOperator;

/// Where the gwent.one dump (`data.json`) is read from at runtime (ADR 0017). The dump is CD
/// PROJEKT RED data and never enters the repository, so every run points at a local copy:
///
/// 1. the system property `gwent.data` (Gradle passes the repository's `data.json` this way),
/// 2. the environment variable `GWENT_DATA`,
/// 3. `data.json` in the working directory.
public final class DataFile {

    public static final String PROPERTY = "gwent.data";
    public static final String ENVIRONMENT = "GWENT_DATA";
    public static final Path DEFAULT = Path.of("data.json");

    private DataFile() {
    }

    /// The dump file of this process.
    ///
    /// @throws MissingCardDataException if no file exists where the settings point
    public static Path locate() {
        return locate(System::getProperty, System::getenv);
    }

    static Path locate(UnaryOperator<String> properties, UnaryOperator<String> environment) {
        var path = named(properties, environment).orElse(DEFAULT);
        if (!Files.isRegularFile(path)) {
            throw new MissingCardDataException(path);
        }
        return path;
    }

    /// The file the settings name (the property, else the environment), whether or not it exists;
    /// empty when neither is set. Tools take an explicit `--data` before it.
    public static Optional<Path> named() {
        return named(System::getProperty, System::getenv);
    }

    static Optional<Path> named(UnaryOperator<String> properties, UnaryOperator<String> environment) {
        return setting(properties.apply(PROPERTY))
                .or(() -> setting(environment.apply(ENVIRONMENT)))
                .map(Path::of);
    }

    private static Optional<String> setting(String value) {
        return Optional.ofNullable(value).filter(v -> !v.isBlank());
    }
}
