package io.github.digitalsmile.gwent.app.home;

import io.github.digitalsmile.gwent.app.deck.DeckKind;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.Loaded;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The main menu's model on the real dump (ADR 0076).
class HomeControllerTest {

    private final ProfileStore store = ProfileStore.inMemory();

    private HomeController controller(ProfileStore profiles) {
        return new HomeController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
    }

    private HomeController begun() {
        var home = controller(store);
        assertInstanceOf(Page.Starter.class, home.open());
        home.begin(StarterDecks.NORTHERN_REALMS);
        return home;
    }

    private Profile stored() {
        return assertInstanceOf(Found.class, store.load()).profile();
    }

    @Test
    void aNewPlayerChoosesAStarterDeckAndPlaysItAgainstTheOther() {
        var home = begun();
        assertEquals(Profile.starting(StarterDecks.NORTHERN_REALMS), stored());
        var rows = home.decks();
        assertEquals(1, rows.size());
        var row = rows.getFirst();
        assertTrue(row.selected());
        assertTrue(row.playable(), () -> row.summary().toString());
        assertEquals(Optional.of(Faction.NORTHERN_REALMS), row.faction());
        var decks = home.play().orElseThrow();
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), decks.humanName());
        assertEquals(StarterDecks.NILFGAARD.name(), decks.opponentName());
        assertEquals(StarterDecks.NILFGAARD.deck(CardData.standard().pool()), decks.opponent());
        assertEquals(Faction.NORTHERN_REALMS, decks.human().leader().faction());
    }

    @Test
    void aStoredProfileOpensTheMainMenu() {
        store.save(Profile.starting(StarterDecks.NILFGAARD));
        var home = controller(store);
        assertInstanceOf(Page.Main.class, home.open());
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), home.play().orElseThrow().opponentName());
    }

    @Test
    void anUnreadableProfileIsSetAsideBeforeANewOne(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "[]");
        var profiles = new FileProfileStore(file);
        var home = controller(profiles);
        var page = assertInstanceOf(Page.Unreadable.class, home.open());
        assertTrue(page.reason().contains("profile.json"), page.reason());
        var aside = home.setAside();
        assertTrue(Files.exists(Path.of(aside)), aside);
        home.begin(StarterDecks.NILFGAARD);
        assertEquals(Optional.empty(), home.problem());
        assertInstanceOf(Found.class, profiles.load());
    }

    @Test
    void decksAreRenamedCopiedSelectedAndDeleted() {
        var home = begun();
        assertTrue(home.rename(0, "  Siege  "));
        assertFalse(home.rename(0, "   "), "a blank name");
        assertFalse(home.rename(0, "x".repeat(SavedDeck.MAX_NAME + 1)));
        assertEquals("Siege", stored().decks().get(0).name());

        assertFalse(home.deletable(), "the last deck stays");
        home.delete(0);
        assertEquals(1, stored().decks().size());

        home.copy(0, "y".repeat(40));
        var decks = stored().decks();
        assertEquals(2, decks.size());
        assertEquals("y".repeat(SavedDeck.MAX_NAME), decks.get(1).name(), "cut to the longest name");
        assertEquals(1, decks.selected(), "the copy is selected");
        assertEquals(decks.get(0).list(), decks.get(1).list());

        home.select(0);
        assertEquals(0, stored().decks().selected());
        assertTrue(home.deletable());
        home.delete(1);
        assertEquals(List.of("Siege"), stored().decks().decks().stream().map(SavedDeck::name).toList());
    }

    @Test
    void anIllegalOrLeaderlessDeckIsNotPlayed() {
        var home = begun();
        var starter = StarterDecks.NORTHERN_REALMS.list();
        var thin = new SavedDeck("Thin", new DeckList(starter.leaderId(), starter.stratagemId(),
                starter.cardIds().subList(0, 10)));
        store.save(stored().withDecks(stored().decks().add(thin).add(new SavedDeck("Gone",
                new DeckList(1, starter.stratagemId(), List.of())))));
        assertInstanceOf(Page.Main.class, home.open());
        var rows = home.decks();
        assertTrue(rows.get(1).summary().orElseThrow().violations().contains(new TooFewCards(10, 25)));
        assertFalse(rows.get(1).playable());
        assertEquals(Optional.empty(), rows.get(2).opened());
        assertEquals(Optional.empty(), rows.get(2).faction());
        assertFalse(rows.get(2).playable());
        assertTrue(rows.get(2).selected());
        assertEquals(Optional.empty(), home.play());
        home.select(1);
        assertEquals(Optional.empty(), home.play());
        home.select(0);
        assertTrue(home.play().isPresent());
    }

    @Test
    void aChangeThatCannotBeSavedIsKeptAndSaysWhy() {
        var failing = new ProfileStore() {
            @Override
            public Loaded load() {
                return new Loaded.Missing();
            }

            @Override
            public void save(Profile profile) {
                throw new ProfileStoreException("disk full");
            }
        };
        var home = controller(failing);
        home.open();
        home.begin(StarterDecks.NILFGAARD);
        assertEquals(Optional.of("disk full"), home.problem());
        assertTrue(home.profile().isPresent());
        assertTrue(home.play().isPresent());
    }

    @Test
    void theBuilderMakesANewDeckOrChangesOne() {
        var home = begun();
        var leader = home.builder().leaders(Faction.NORTHERN_REALMS).getFirst();
        var created = home.create("Fresh", leader);
        assertEquals(OptionalInt.empty(), created.index());
        assertTrue(home.keep(created));
        var decks = stored().decks();
        assertEquals(2, decks.size());
        assertEquals("Fresh", decks.get(1).name());
        assertEquals(1, decks.selected(), "a new deck is selected");

        var edited = home.edit(0).orElseThrow();
        edited.remove(edited.draft().cards().getFirst().id());
        edited.rename("Thinner");
        assertTrue(home.keep(edited));
        assertEquals("Thinner", stored().decks().get(0).name());
        assertEquals(24, stored().decks().get(0).list().cardIds().size());
        assertEquals(1, stored().decks().selected(), "an edit keeps the selection");

        var unnamed = home.edit(1).orElseThrow();
        unnamed.rename(" ");
        assertFalse(home.keep(unnamed));
        assertEquals("Fresh", stored().decks().get(1).name());
    }

    @Test
    void freePlayDecksAreBuiltFromEveryCardAndKeptApart() {
        var home = begun();
        assertEquals(CardCollection.EVERYTHING, home.builder(DeckKind.FREE_PLAY).collection());
        var leader = home.builder(DeckKind.FREE_PLAY).leaders(Faction.NILFGAARD).getFirst();
        var editor = home.create(DeckKind.FREE_PLAY, "Free", leader);
        assertEquals(DeckKind.FREE_PLAY, editor.kind());
        assertTrue(home.keep(editor));
        assertEquals(1, stored().decks().size(), "the collection's decks are untouched");
        assertEquals("Free", stored().freePlay().get(0).name());
        assertTrue(home.deletable(DeckKind.FREE_PLAY), "free play may lose its last deck");
        assertEquals(DeckKind.FREE_PLAY, home.edit(DeckKind.FREE_PLAY, 0).orElseThrow().kind());

        var choices = home.freePlayChoices();
        assertEquals(List.of(StarterDecks.NORTHERN_REALMS.name(), StarterDecks.NILFGAARD.name(),
                StarterDecks.NORTHERN_REALMS.name()), choices.stream().map(DeckChoice::name).toList(),
                "the starters, no unplayable free-play deck, the collection's playable deck");

        home.delete(DeckKind.FREE_PLAY, 0);
        assertTrue(stored().freePlay().isEmpty());
    }
}
