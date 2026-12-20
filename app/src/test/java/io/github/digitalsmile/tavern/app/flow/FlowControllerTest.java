package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.Loaded;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStoreException;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The flow's model on the real dump (ADR 0096).
@Tag("data")
class FlowControllerTest {

    private final ProfileStore store = ProfileStore.inMemory();

    private FlowController controller(ProfileStore profiles) {
        return new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
    }

    private Profile stored() {
        return assertInstanceOf(Found.class, store.load()).profile();
    }

    @Test
    void aFirstRunOpensTheMainMenuWithAnEmptyProfileWrittenOnTheFirstChange() {
        var flow = controller(store);
        assertInstanceOf(Flow.Main.class, flow.open());
        assertEquals(Optional.of(Profile.empty()), flow.profile());
        assertInstanceOf(Loaded.Missing.class, store.load(), "nothing written yet");
        var leader = flow.builder().leaders(Faction.NILFGAARD).getFirst();
        assertTrue(flow.keep(flow.create("Free", leader)));
        assertEquals(Optional.empty(), stored().starter());
        assertEquals("Free", stored().freePlay().get(0).name());
    }

    @Test
    void aStoredProfileOpensTheMainMenu() {
        store.save(Profile.starting(StarterDecks.NILFGAARD));
        var flow = controller(store);
        assertInstanceOf(Flow.Main.class, flow.open());
        assertEquals(Optional.of(Faction.NILFGAARD), flow.profile().orElseThrow().starter());
    }

    @Test
    void anUnreadableProfileIsSetAsideForAnEmptyOne(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "[]");
        var profiles = new FileProfileStore(file);
        var flow = controller(profiles);
        var page = assertInstanceOf(Flow.Unreadable.class, flow.open());
        assertTrue(page.reason().contains("profile.json"), page.reason());
        var aside = flow.setAside();
        assertTrue(Files.exists(Path.of(aside)), aside);
        assertEquals(Optional.of(Profile.empty()), flow.profile());
    }

    @Test
    void freePlayDecksAreBuiltFromEveryCardChangedAndDeleted() {
        var flow = controller(store);
        flow.open();
        assertEquals(CardCollection.EVERYTHING, flow.builder().collection());
        var leader = flow.builder().leaders(Faction.NORTHERN_REALMS).getFirst();
        var created = flow.create("Fresh", leader);
        assertEquals(OptionalInt.empty(), created.index());
        assertTrue(flow.keep(created));

        var edited = flow.edit(0).orElseThrow();
        edited.rename("Renamed");
        assertTrue(flow.keep(edited));
        assertEquals(List.of("Renamed"), stored().freePlay().decks().stream().map(SavedDeck::name).toList());

        var unnamed = flow.edit(0).orElseThrow();
        unnamed.rename(" ");
        assertFalse(flow.keep(unnamed), "a blank name");
        assertEquals("Renamed", stored().freePlay().get(0).name());

        flow.delete(0);
        assertTrue(stored().freePlay().isEmpty());
    }

    @Test
    void freePlayOffersTheStartersItsPlayableDecksAndAnOldProfilesDecks() {
        var starter = StarterDecks.NORTHERN_REALMS.list();
        var thin = new SavedDeck("Thin", new DeckList(starter.leaderId(), starter.stratagemId(),
                starter.cardIds().subList(0, 10)));
        var legal = new SavedDeck("Legal", StarterDecks.NILFGAARD.list());
        var old = Profile.starting(StarterDecks.NORTHERN_REALMS);
        store.save(old.withFreePlay(old.freePlay().add(thin).add(legal)));
        var flow = controller(store);
        flow.open();
        var choices = flow.freePlayChoices("en");
        var pool = DeckPool.standard().all();
        assertEquals(pool.size() + 2, choices.size(), "the pool, the playable free-play deck, the old collection's deck");
        assertEquals(pool.stream().map(deck -> deck.name("en")).toList(),
                choices.subList(0, pool.size()).stream().map(DeckChoice::name).toList());
        assertEquals(List.of("Legal", StarterDecks.NORTHERN_REALMS.name()),
                choices.subList(pool.size(), choices.size()).stream().map(DeckChoice::name).toList());
        assertEquals(List.of(DeckChoice.Origin.FREE_PLAY, DeckChoice.Origin.COLLECTION),
                choices.subList(pool.size(), choices.size()).stream().map(DeckChoice::origin).toList());
        assertEquals("Каэдвенская осада", flow.freePlayChoices("ru").get(1).name(), "named in the language asked");
        assertFalse(flow.decks().getFirst().playable());
    }

    @Test
    void aDeckChangeKeepsSettingsKeptMeanwhile() {
        var profiles = ProfileStore.inMemory();
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        profiles.update(profile -> profile.withRecord(profile.record().withSettings(Map.of("language", "ru"))));
        var editor = flow.create("Mine", flow.builder().leaders(Faction.NILFGAARD).getFirst());
        flow.keep(editor);
        var kept = assertInstanceOf(Found.class, profiles.load()).profile();
        assertEquals(1, kept.freePlay().size());
        assertEquals(Optional.of(Map.of("language", "ru")), kept.record().settings(), "not put back as it was");
    }

    @Test
    void everyCharacterFindsItsDeckAmongTheChoices() {
        var flow = new FlowController(ProfileStore.inMemory(), CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        var choices = flow.freePlayChoices("en");
        assertEquals(56, flow.characters().size(), "five factions (ADR 0116)");
        for (var character : flow.characters()) {
            int index = FlowController.deckOf(choices, character).orElseThrow();
            assertEquals(Optional.of(character.deck().id()), choices.get(index).poolId(), character.id());
            assertEquals(character.deck().name("en"), choices.get(index).name());
        }
        assertEquals(OptionalInt.empty(), FlowController.deckOf(choices.subList(0, 1), flow.characters().getLast()));
    }

    @Test
    void theOpponentIsTheFirstChoiceOfAnotherFaction() {
        var flow = controller(store);
        flow.open();
        var choices = flow.freePlayChoices("en");
        assertEquals(8, FlowController.opponent(choices, 0), "the Nilfgaard starter against the Northern Realms one");
        assertEquals(0, FlowController.opponent(choices, 8));
        var alone = List.of(choices.getFirst());
        assertEquals(0, FlowController.opponent(alone, 0), "nobody else: the same");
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
        var flow = controller(failing);
        flow.open();
        var leader = flow.builder().leaders(Faction.NILFGAARD).getFirst();
        assertTrue(flow.keep(flow.create("Kept", leader)));
        assertEquals(Optional.of("disk full"), flow.problem());
        assertEquals(1, flow.decks().size(), "kept for this run");
    }
}
