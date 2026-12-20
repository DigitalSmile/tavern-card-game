package io.github.digitalsmile.tavern.app.lab;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// The entries the VFX lab plays (ADR 0071; design system 6.5, "hot reload"): the game's bundled
/// ones, or those of a directory being edited, read again whenever a file in it changes. An entry
/// that does not read leaves the last good ones playing and says why.
public final class LabEntries {

    /// Where the entries are edited, from a working directory in the repository or one of its
    /// modules.
    static final Path SOURCES = Path.of("render/src/main/resources" + CardEffects.DIRECTORY);

    private final Optional<Path> directory;
    private CardEffects effects;
    private Optional<String> error = Optional.empty();
    private long stamp;

    private LabEntries(Optional<Path> directory, CardEffects effects) {
        this.directory = directory;
        this.effects = effects;
    }

    /// The game's own entries, never reread.
    public static LabEntries bundled() {
        return new LabEntries(Optional.empty(), CardEffects.bundled());
    }

    /// The entries of `directory`, reread when they change.
    public static LabEntries watching(Path directory) {
        var entries = new LabEntries(Optional.of(directory), CardEffects.NONE);
        entries.poll();
        return entries;
    }

    /// `directory` when given, else the repository's sources found from `workingDirectory` or its
    /// parent, else the bundled entries.
    public static LabEntries locate(Optional<Path> directory, Path workingDirectory) {
        if (directory.isPresent()) {
            return watching(directory.get());
        }
        for (var base : new Path[]{workingDirectory, workingDirectory.toAbsolutePath().getParent()}) {
            if (base != null && Files.isDirectory(base.resolve(SOURCES))) {
                return watching(base.resolve(SOURCES));
            }
        }
        return bundled();
    }

    public CardEffects effects() {
        return effects;
    }

    /// The directory being watched, empty for the bundled entries.
    public Optional<Path> directory() {
        return directory;
    }

    /// Why the last read failed, if it did.
    public Optional<String> error() {
        return error;
    }

    /// Reads the directory again when a file in it changed since the last read. Returns whether
    /// anything changed: the entries, or the error.
    public boolean poll() {
        if (directory.isEmpty()) {
            return false;
        }
        long now = stamp(directory.get());
        if (now == stamp) {
            return false;
        }
        stamp = now;
        try {
            effects = CardEffects.read(directory.get());
            error = Optional.empty();
        } catch (IOException | UncheckedIOException | JsonException | IllegalArgumentException e) {
            error = Optional.of(Objects.requireNonNullElse(e.getMessage(), e.getClass().getSimpleName()));
        }
        return true;
    }

    /// A number that changes when a file of `directory` is added, removed, written or resized.
    static long stamp(Path directory) {
        try (var files = Files.list(directory)) {
            long out = 17;
            for (var file : files.sorted().toList()) {
                out = 31 * out + file.getFileName().hashCode();
                out = 31 * out + Files.getLastModifiedTime(file).toMillis();
                out = 31 * out + Files.size(file);
            }
            return out;
        } catch (IOException e) {
            return -1;
        }
    }
}
