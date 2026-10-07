package io.github.digitalsmile.gwent.app.home;

import dev.goldberry.input.key.Key;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.deck.CollectionView;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The main menu offscreen, on the real dump (ADR 0076).
class HomeScreenTest {

    private static final String MATCH = "stub-match";

    private final SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    private final List<HomeScreen.MatchStart> started = new ArrayList<>();
    private final AtomicInteger exits = new AtomicInteger();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void open(ProfileStore profiles) {
        var sheets = GwentStyle.stylesheets();
        var data = CardData.standard();
        session = Offscreen.of(1280, 720).stylesheets(sheets).session(new HomeScreen(
                () -> new HomeController(profiles, data.pool(), RuleSet.STANDARD), settings,
                language -> CardNames.of(data, language), start -> {
                    started.add(start);
                    return new Button("Leave", start.leave()).withAttributes(Attributes.NONE.id(MATCH));
                }, CardFaces.NONE, LabelInks.of(ColorTokens.bundled()), exits::incrementAndGet));
        session.frame();
    }

    private Element element(String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    private String text(String id) {
        return ((Text) element(id).widget()).content();
    }

    private boolean disabled(String id) {
        return ((Button) element(id).widget()).disabled();
    }

    private void click(String id) {
        session.click(element(id));
        session.frame();
    }

    @Test
    void aFirstRunChoosesAStarterDeckThenPlaysIt() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        assertTrue(session.byId(HomeScreen.PLAY).isEmpty(), "the starter choice comes first");
        click(HomeScreen.starterId(StarterDecks.NILFGAARD));
        assertTrue(text(HomeScreen.DECK).contains(StarterDecks.NILFGAARD.name()), text(HomeScreen.DECK));
        assertFalse(disabled(HomeScreen.PLAY));
        assertInstanceOf(Found.class, profiles.load());

        click(HomeScreen.PLAY);
        assertTrue(session.byId(HomeScreen.ROOT).isEmpty(), "the match takes the window");
        assertEquals(StarterDecks.NILFGAARD.name(), started.getFirst().decks().humanName());
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), started.getFirst().decks().opponentName());

        click(MATCH);
        assertTrue(session.byId(MATCH).isEmpty());
        assertTrue(session.byId(HomeScreen.PLAY).isPresent(), "back on the main menu");
    }

    @Test
    void theDeckListCopiesRenamesAndDeletes() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(HomeScreen.starterId(StarterDecks.NORTHERN_REALMS));
        click(HomeScreen.DECKS);
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), text(HomeScreen.deckId(0, "title")));
        assertTrue(disabled(HomeScreen.deckId(0, "delete")), "the last deck stays");
        assertTrue(disabled(HomeScreen.deckId(0, "select")), "it is the selected one");
        assertEquals("Ready to play", text(HomeScreen.deckId(0, "status")));

        click(HomeScreen.deckId(0, "copy"));
        assertEquals(StarterDecks.NORTHERN_REALMS.name() + " (copy)", text(HomeScreen.deckId(1, "title")));
        assertFalse(disabled(HomeScreen.deckId(0, "delete")));

        click(HomeScreen.deckId(1, "rename"));
        assertTrue(session.focus(HomeScreen.deckId(1, "name")), "the name field takes the keys");
        session.key("ctrl+a");
        session.type("Mine");
        session.frame();
        click(HomeScreen.deckId(1, "save"));
        assertEquals("Mine", text(HomeScreen.deckId(1, "title")));
        assertEquals("Mine", assertInstanceOf(Found.class, profiles.load()).profile().decks().get(1).name());

        click(HomeScreen.deckId(0, "delete"));
        assertEquals("Mine", text(HomeScreen.deckId(0, "title")));
        assertTrue(session.byId(HomeScreen.deckId(1, "row")).isEmpty());
        click(HomeScreen.BACK);
        assertTrue(text(HomeScreen.DECK).contains("Mine"));
    }

    @Test
    void theLanguageSwitchesAtOnceAndIsKept() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NORTHERN_REALMS));
        open(profiles);
        assertTrue(text(HomeScreen.DECK).startsWith("Your deck"));
        click(HomeScreen.languageId(Language.RUSSIAN));
        assertTrue(text(HomeScreen.DECK).startsWith("Ваша колода"), text(HomeScreen.DECK));
        assertEquals(Language.RUSSIAN, settings.load().language());
    }

    @Test
    void anUnreadableProfileIsSetAsideOnRequest(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "{");
        open(new FileProfileStore(file));
        assertTrue(text(HomeScreen.NOTE).contains("could not be read"), text(HomeScreen.NOTE));
        click(HomeScreen.NEW_PROFILE);
        assertTrue(text(HomeScreen.NOTE).contains("profile.json.unreadable-"), text(HomeScreen.NOTE));
        click(HomeScreen.starterId(StarterDecks.NORTHERN_REALMS));
        assertTrue(Files.exists(file));
        assertFalse(disabled(HomeScreen.PLAY));
    }

    @Test
    void aNewDeckIsBuiltFromTheCollectionAndKept() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(HomeScreen.starterId(StarterDecks.NORTHERN_REALMS));
        click(HomeScreen.DECKS);
        click(HomeScreen.NEW_DECK);
        var builder = new HomeController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        builder.open();
        var leader = builder.builder().leaders(Faction.NORTHERN_REALMS).getFirst();
        click(HomeScreen.leaderId(leader.id()));
        assertTrue(session.byId(DeckBuilderView.GRID).isPresent(), "the builder takes the window");
        assertEquals("Provisions 0 / " + (150 + leader.provision()), text(DeckBuilderView.PROVISIONS));
        assertEquals("0 of at least 25 cards", text(DeckBuilderView.VALIDATION));

        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        assertTrue(text(DeckBuilderView.CARDS).startsWith("Cards 1 /"), "a gold goes in once");
        assertTrue(text(DeckBuilderView.REFUSAL).contains("Every copy"), text(DeckBuilderView.REFUSAL));

        click(DeckBuilderView.filterId("color", 2));
        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        assertTrue(text(DeckBuilderView.CARDS).startsWith("Cards 3 /"), "a bronze goes in twice");
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isEmpty());

        var state = (HomeScreen.HomeState) ((Element) element(HomeScreen.ROOT).parent()).state().orElseThrow();
        var editor = state.editor().orElseThrow();
        assertEquals(Set.of(CardColor.BRONZE), editor.query().colors());
        click(DeckBuilderView.filterId("color", 2));
        assertEquals(Set.of(), editor.query().colors(), "pressed again, every color");
        click(DeckBuilderView.filterId("cost", 3));
        assertTrue(editor.shelf(state::name).stream().allMatch(card -> card.card().provision() >= 9));
        click(DeckBuilderView.filterId("type", 2));
        assertEquals(Set.of(CardType.SPECIAL), editor.query().types());
        click(DeckBuilderView.SAVE);
        var decks = assertInstanceOf(Found.class, profiles.load()).profile().decks();
        assertEquals(2, decks.size());
        assertEquals(3, decks.get(1).list().cardIds().size());
        assertEquals("New Northern Realms deck", decks.get(1).name());
        assertTrue(session.byId(HomeScreen.deckId(1, "row")).isPresent(), "back on the deck list");
    }

    @Test
    void editingADeckTakesCardsOutAndCancelKeepsIt() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NILFGAARD));
        open(profiles);
        click(HomeScreen.DECKS);
        click(HomeScreen.deckId(0, "edit"));
        assertEquals("Ready to play", text(DeckBuilderView.VALIDATION));
        var first = StarterDecks.NILFGAARD.list().cardIds().getFirst();
        click(DeckBuilderView.entryId(first));
        click(DeckBuilderView.entryId(first));
        assertEquals("23 of at least 25 cards", text(DeckBuilderView.VALIDATION));
        click(DeckBuilderView.DISCARD);
        assertEquals("Ready to play", text(HomeScreen.deckId(0, "status")), "cancel keeps the deck");

        click(HomeScreen.deckId(0, "edit"));
        click(DeckBuilderView.entryId(first));
        click(DeckBuilderView.SAVE);
        assertEquals("24 of at least 25 cards", text(HomeScreen.deckId(0, "status")));
        click(HomeScreen.BACK);
        assertTrue(disabled(HomeScreen.PLAY), "an illegal deck is not played");
    }

    @Test
    void pressingACardThatCannotBeAddedSaysWhy() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NORTHERN_REALMS));
        open(profiles);
        click(HomeScreen.DECKS);
        click(HomeScreen.deckId(0, "edit"));
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isEmpty());
        click(DeckBuilderView.cardId(2));
        assertTrue(text(DeckBuilderView.REFUSAL).startsWith("Every copy of"), "the first press already");
    }

    @Test
    void theCollectionShowsEveryCardAndWhatIsOwned() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NORTHERN_REALMS));
        open(profiles);
        click(HomeScreen.COLLECTION);
        var owned = StarterDecks.NORTHERN_REALMS.list().cardIds().stream().distinct().count();
        assertTrue(text(CollectionView.OWNED).startsWith("You own " + owned + " of "), text(CollectionView.OWNED));
        click(DeckBuilderView.filterId("owned", 0));
        assertTrue(text(DeckBuilderView.PAGE).endsWith("of 2"), "19 owned cards make two pages: " + text(DeckBuilderView.PAGE));
        click(CollectionView.BACK);
        assertTrue(session.byId(HomeScreen.PLAY).isPresent());
    }

    @Test
    void freePlayBuildsFromEveryCardAndPlaysTheChosenDecksAiAndSeed() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NORTHERN_REALMS));
        open(profiles);
        click(HomeScreen.FREE_PLAY);
        assertTrue(disabled(HomeScreen.choiceId("yours", 0)), "the first starter deck is yours");
        assertTrue(disabled(HomeScreen.choiceId("theirs", 1)), "against the other faction's");

        click(HomeScreen.FREE_NEW_DECK);
        var leader = new HomeController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        leader.open();
        var first = leader.builder().leaders(Faction.NILFGAARD).getFirst();
        click(HomeScreen.leaderId(first.id()));
        var pages = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(pages.substring(pages.lastIndexOf(' ') + 1)) > 10,
                "every implemented card, not the collection's: " + pages);
        click(DeckBuilderView.SAVE);
        assertEquals("New Nilfgaard deck", text(HomeScreen.freeDeckId(0, "title")), "back on free play");
        assertEquals(1, assertInstanceOf(Found.class, profiles.load()).profile().freePlay().size());

        click(HomeScreen.choiceId("theirs", 0));
        click(HomeScreen.tierId(Tier.RANDOM));
        assertTrue(session.focus(HomeScreen.FREE_SEED));
        for (var key : List.of("4", "x", "2")) {
            session.type(key);
        }
        session.frame();
        click(HomeScreen.FREE_START);
        var start = started.getFirst();
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), start.decks().opponentName());
        assertEquals(Optional.of(Tier.RANDOM), start.tier());
        assertEquals(OptionalLong.of(42), start.seed(), "a key that is not a digit is refused");
    }

    @Test
    void escapeGoesBackAPageButNotOutOfTheBuilderOrTheMatch() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NILFGAARD));
        open(profiles);
        for (var page : List.of(HomeScreen.DECKS, HomeScreen.COLLECTION, HomeScreen.FREE_PLAY)) {
            click(page);
            assertTrue(session.byId(HomeScreen.PLAY).isEmpty(), page);
            session.key(Key.ESCAPE).frame();
            assertTrue(session.byId(HomeScreen.PLAY).isPresent(), "Esc from " + page + ": the main menu");
        }
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(HomeScreen.PLAY).isPresent(), "the main menu stays");
        assertEquals(0, exits.get(), "and Esc never quits");

        click(HomeScreen.DECKS);
        click(HomeScreen.NEW_DECK);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(HomeScreen.deckId(0, "edit")).isPresent(), "Esc from a new deck: the deck list");
        click(HomeScreen.deckId(0, "rename"));
        assertTrue(session.byId(HomeScreen.deckId(0, "name")).isPresent());
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(HomeScreen.deckId(0, "name")).isEmpty(), "Esc ends the renaming");
        assertTrue(session.byId(HomeScreen.deckId(0, "edit")).isPresent(), "on the deck list");

        click(HomeScreen.deckId(0, "edit"));
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(DeckBuilderView.VALIDATION).isPresent(), "Esc does not lose the builder's changes");
        click(DeckBuilderView.DISCARD);
        click(HomeScreen.BACK);

        click(HomeScreen.PLAY);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(MATCH).isPresent(), "the match takes the keys while it is on");
    }

    @Test
    void theCrossClosesTheDeckListTheCollectionAndFreePlay() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NILFGAARD));
        open(profiles);
        assertTrue(session.byId(HomeScreen.CLOSE).isEmpty(), "nothing to close on the main menu");
        for (var page : List.of(HomeScreen.DECKS, HomeScreen.FREE_PLAY)) {
            click(page);
            click(HomeScreen.CLOSE);
            assertTrue(session.byId(HomeScreen.PLAY).isPresent(), "the cross of " + page + ": the main menu");
        }
        click(HomeScreen.DECKS);
        click(HomeScreen.NEW_DECK);
        click(HomeScreen.CLOSE);
        assertTrue(session.byId(HomeScreen.deckId(0, "edit")).isPresent(), "a new deck's cross: the deck list");
        click(HomeScreen.BACK);
        click(HomeScreen.COLLECTION);
        click(CollectionView.CLOSE);
        assertTrue(session.byId(HomeScreen.PLAY).isPresent(), "the collection's cross: the main menu");
        click(HomeScreen.DECKS);
        click(HomeScreen.deckId(0, "edit"));
        assertTrue(session.byId(HomeScreen.CLOSE).isEmpty(), "no cross on the builder, whose Cancel loses changes");
    }

    @Test
    void exitQuitsFromTheMainMenu() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.starting(StarterDecks.NORTHERN_REALMS));
        open(profiles);
        click(HomeScreen.EXIT);
        assertEquals(1, exits.get());
    }
}
