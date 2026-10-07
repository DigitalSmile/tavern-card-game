package io.github.digitalsmile.gwent.profile.store;

import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.Loaded.Missing;
import io.github.digitalsmile.gwent.profile.store.Loaded.Unreadable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileProfileStoreTest {

    @TempDir
    Path directory;

    private FileProfileStore store() {
        return new FileProfileStore(directory.resolve("gwent").resolve("profile.json"),
                Clock.fixed(Instant.parse("2026-10-07T12:34:56Z"), ZoneOffset.UTC));
    }

    @Test
    void aNewPlayerHasNoProfile() {
        assertInstanceOf(Missing.class, store().load());
    }

    @Test
    void aSavedProfileLoadsBack() {
        var store = store();
        var profile = Profile.starting(StarterDecks.NORTHERN_REALMS);
        store.save(profile);
        assertEquals(new Found(profile), store.load());
        assertTrue(Files.isRegularFile(store.file()), "the directory is made");
    }

    @Test
    void anUnreadableProfileIsNeverOverwrittenUntilSetAside() throws IOException {
        var store = store();
        Files.createDirectories(store.file().getParent());
        Files.writeString(store.file(), "{ not json");
        assertInstanceOf(Unreadable.class, store.load());
        var profile = Profile.starting(StarterDecks.NILFGAARD);
        assertThrows(ProfileStoreException.class, () -> store.save(profile));
        assertEquals("{ not json", Files.readString(store.file()));

        var aside = Path.of(store.setAside());
        assertEquals("profile.json.unreadable-20261007-123456", aside.getFileName().toString());
        assertEquals("{ not json", Files.readString(aside));
        assertInstanceOf(Missing.class, store.load());
        store.save(profile);
        assertEquals(new Found(profile), store.load());
    }

    @Test
    void settingAsideNothingIsNothing() {
        assertEquals("", store().setAside());
    }

    @Test
    void theStoreInMemoryKeepsWhatIsSaved() {
        var store = ProfileStore.inMemory();
        assertInstanceOf(Missing.class, store.load());
        var profile = Profile.starting(StarterDecks.NILFGAARD);
        store.save(profile);
        assertEquals(new Found(profile), store.load());
        assertEquals("", store.setAside());
    }
}
