package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.profile.deck.SavedDecks;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.Loaded.Missing;
import io.github.digitalsmile.tavern.profile.store.Loaded.Unreadable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileProfileStoreTest {

    @TempDir
    Path directory;

    private FileProfileStore store() {
        return new FileProfileStore(directory.resolve("tavern").resolve("profile.json"),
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
    void anUpdateChangesWhatIsStoredOrAnEmptyProfile() throws IOException {
        var store = store();
        var started = store.update(profile -> profile.withRecord(profile.record().withSettings(Map.of("language", "ru"))));
        assertEquals(Profile.empty().withRecord(Record.EMPTY.withSettings(Map.of("language", "ru"))), started);
        var decks = SavedDecks.of(new SavedDeck("Mine", StarterDecks.NILFGAARD.list()));
        var next = store.update(profile -> profile.withFreePlay(decks));
        assertEquals(new Found(next), store.load());
        assertEquals(Map.of("language", "ru"), next.record().settings().orElseThrow(), "the other part is kept");

        Files.writeString(store.file(), "{ not json");
        assertThrows(ProfileStoreException.class, () -> store.update(profile -> profile));
        assertEquals("{ not json", Files.readString(store.file()));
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
