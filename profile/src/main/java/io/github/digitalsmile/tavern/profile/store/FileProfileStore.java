package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.Loaded.Missing;
import io.github.digitalsmile.tavern.profile.store.Loaded.Unreadable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/// The profile in one JSON file ([ProfileCodec]), written through a temp file and an atomic move
/// so that a crash never leaves half a profile (ADR 0075).
public final class FileProfileStore implements ProfileStore {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private final Path file;
    private final Clock clock;

    public FileProfileStore(Path file) {
        this(file, Clock.systemUTC());
    }

    /// @param clock stamps the name of a profile set aside
    public FileProfileStore(Path file, Clock clock) {
        this.file = Objects.requireNonNull(file, "file");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /// The player's profile file ([ProfileLocation]).
    public static FileProfileStore user() {
        return new FileProfileStore(ProfileLocation.locate());
    }

    public Path file() {
        return file;
    }

    @Override
    public Loaded load() {
        if (!Files.exists(file)) {
            return new Missing();
        }
        try {
            return new Found(ProfileCodec.read(JsonReader.read(file)));
        } catch (IOException | JsonException e) {
            return new Unreadable(file + ": " + e.getMessage());
        }
    }

    @Override
    public void save(Profile profile) {
        Objects.requireNonNull(profile, "profile");
        if (load() instanceof Unreadable(var reason)) {
            throw new ProfileStoreException("an unreadable profile is in the way, set it aside first: " + reason);
        }
        try {
            JsonWriter.writeFile(file, ProfileCodec.write(profile));
        } catch (IOException e) {
            throw new ProfileStoreException("cannot write the profile to " + file, e);
        }
    }

    /// Renames the file to `profile.json.unreadable-<UTC time>` beside it.
    @Override
    public String setAside() {
        if (!Files.exists(file)) {
            return "";
        }
        var aside = file.resolveSibling(file.getFileName() + ".unreadable-" + STAMP.format(clock.instant()));
        try {
            Files.move(file, aside, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new ProfileStoreException("cannot move the profile aside to " + aside, e);
        }
        return aside.toString();
    }
}
