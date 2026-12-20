package io.github.digitalsmile.tavern.app.settings;

import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.profile.deck.SavedDecks;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.Loaded.Missing;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/// The settings in the Record (ADR 0100), imported once from the old store.
class RecordSettingsStoreTest {

    private static final Settings RUSSIAN = new Settings(Language.RUSSIAN, CardStyle.SIMPLE);

    /// The old store holding `settings`, counting its reads.
    private static SettingsStore legacy(Settings settings, AtomicInteger reads) {
        var held = SettingsStore.inMemory(settings);
        return new SettingsStore() {
            @Override
            public Settings load() {
                reads.incrementAndGet();
                return held.load();
            }

            @Override
            public void save(Settings value) {
                held.save(value);
            }
        };
    }

    private static Settings stored(ProfileStore profiles) {
        var profile = assertInstanceOf(Found.class, profiles.load()).profile();
        return SettingsCodec.read(profile.record().settings().orElseThrow());
    }

    @Test
    void theOldSettingsAreImportedOnce() {
        var profiles = ProfileStore.inMemory();
        var reads = new AtomicInteger();
        assertEquals(RUSSIAN, new RecordSettingsStore(profiles, legacy(RUSSIAN, reads), true).load());
        assertEquals(RUSSIAN, stored(profiles), "a new profile holds them");
        var next = new RecordSettingsStore(profiles, legacy(Settings.DEFAULT, reads), true);
        assertEquals(RUSSIAN, next.load(), "the next run reads the Record");
        assertEquals(1, reads.get());
    }

    @Test
    void aChangeKeepsTheRestOfTheProfile() {
        var profiles = ProfileStore.inMemory();
        var decks = SavedDecks.of(new SavedDeck("Mine", StarterDecks.NILFGAARD.list()));
        profiles.save(Profile.empty().withFreePlay(decks));
        var store = new RecordSettingsStore(profiles, legacy(Settings.DEFAULT, new AtomicInteger()), true);
        store.save(RUSSIAN);
        assertEquals(RUSSIAN, stored(profiles));
        assertEquals(decks, assertInstanceOf(Found.class, profiles.load()).profile().freePlay());
        assertEquals(RUSSIAN, store.load());
    }

    @Test
    void anUnreadableProfileIsNeverWritten(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "{ not json");
        var store = new RecordSettingsStore(new FileProfileStore(file), legacy(RUSSIAN, new AtomicInteger()), true);
        assertEquals(RUSSIAN, store.load(), "the old store's");
        store.save(Settings.DEFAULT);
        assertEquals(Settings.DEFAULT, store.load(), "kept for this run");
        assertEquals("{ not json", Files.readString(file));
    }

    @Test
    void aStoreThatDoesNotWriteKeepsNothing() {
        var profiles = ProfileStore.inMemory();
        var store = new RecordSettingsStore(profiles, legacy(RUSSIAN, new AtomicInteger()), false);
        assertEquals(RUSSIAN, store.load());
        store.save(Settings.DEFAULT);
        assertInstanceOf(Missing.class, profiles.load());
    }

    @Test
    void namesAndValuesComeBackAsTheSettings() {
        assertEquals(RUSSIAN, SettingsCodec.read(SettingsCodec.write(RUSSIAN)));
        var hard = RUSSIAN.withDifficulty(Difficulty.HARD);
        assertEquals(hard, SettingsCodec.read(SettingsCodec.write(hard)));
        assertEquals("hard", SettingsCodec.write(hard).get("difficulty"));
        assertEquals(Difficulty.NORMAL, SettingsCodec.read(Map.of("difficulty", "nightmare")).difficulty());
        assertEquals(Settings.DEFAULT, SettingsCodec.read(Map.of("language", "klingon", "unknown", "x")));
    }
}
