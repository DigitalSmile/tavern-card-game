package io.github.digitalsmile.tavern.app.flow;

import dev.goldberry.input.key.Key;
import dev.goldberry.widgets.controls.button.Button;
import io.github.digitalsmile.tavern.app.backdrop.Backdrops;
import io.github.digitalsmile.tavern.app.backdrop.BackdropsTest;
import io.github.digitalsmile.tavern.app.deck.DeckBuilderView;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The main menu and New game, the backdrop behind the pages, and the ways up the screen map:
/// Esc, the cross and `Flow.up`.
@Tag("data")
class FlowScreenMenuTest extends FlowScreenTestBase {

    @ParameterizedTest
    @EnumSource(Language.class)
    void theMainMenuShowsTheGameTitle(Language language) {
        settings.save(Settings.DEFAULT.withLanguage(language));
        open(ProfileStore.inMemory());
        assertEquals("Tavern Card Game", text(FlowIds.TITLE));
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void everyPageStandsOverTheBackdropWhenThereIsOne() {
        var data = CardData.standard();
        session = UiSession.open(1280, 720, FlowScreens.of(
                () -> new FlowController(ProfileStore.inMemory(), data.pool(), RuleSet.STANDARD),
                language -> CardNames.of(data, language), start -> new Button("Leave", start.leave()))
                .settings(settings).exit(exits::incrementAndGet).display(displays::add)
                .backdrop(BackdropsTest.NOTHING).build());
        session.frame();
        assertTrue(session.byId(Backdrops.CANVAS).isPresent(), "the main menu");
        assertTrue(element(FlowIds.ROOT).classes().contains(Backdrops.OVER));
        click(FlowIds.NEW_GAME);
        assertTrue(session.byId(Backdrops.CANVAS).isPresent(), "New game");
    }

    @Test
    void theMainMenuOffersNewGameLoadSettingsAndQuit() {
        open(ProfileStore.inMemory());
        for (var id : List.of(FlowIds.NEW_GAME, FlowIds.DECKS, FlowIds.LOAD, FlowIds.SETTINGS,
                FlowIds.EXIT)) {
            assertTrue(session.byId(id).isPresent(), id);
        }
        assertTrue(session.byId(FlowIds.CLOSE).isEmpty(), "nothing to close on the main menu");
        click(FlowIds.EXIT);
        assertEquals(1, exits.get(), "Quit");
    }

    @Test
    void theMainMenuAndNewGameAreListsOfWordsAndTheOtherPagesHaveNoPanelChrome() {
        open(ProfileStore.inMemory());
        assertTrue(element(FlowIds.PANEL).classes().contains(FlowIds.MENU));
        for (var id : List.of(FlowIds.NEW_GAME, FlowIds.DECKS, FlowIds.LOAD, FlowIds.SETTINGS,
                FlowIds.EXIT)) {
            var classes = element(id).classes();
            assertTrue(classes.contains(FlowIds.ITEM), id + ": " + classes);
            assertFalse(classes.contains("primary") || classes.contains("outlined"), id + " is a word, not a button");
        }
        click(FlowIds.NEW_GAME);
        assertTrue(element(FlowIds.PANEL).classes().contains(FlowIds.MENU));
        for (var id : List.of(FlowIds.RANDOM_GAME, FlowIds.TOURNAMENT, FlowIds.FREE_PLAY, FlowIds.BACK)) {
            assertTrue(element(id).classes().contains(FlowIds.ITEM), id);
        }
        click(FlowIds.FREE_PLAY);
        assertFalse(element(FlowIds.PANEL).classes().contains(FlowIds.MENU), "free play keeps its controls");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void newGameShowsWhatIsToComeAndOpensFreePlay() {
        open(ProfileStore.inMemory());
        click(FlowIds.NEW_GAME);
        assertTrue(disabled(FlowIds.MULTIPLAYER), "Multiplayer is not there yet");
        assertFalse(disabled(FlowIds.TOURNAMENT), "the Tournament is (ADR 0169)");
        assertEquals("Random game", ((Button) element(FlowIds.RANDOM_GAME).widget()).label());
        assertFalse(disabled(FlowIds.FREE_PLAY));
        click(FlowIds.FREE_PLAY);
        assertTrue(present(FlowIds.choiceId("yours", 0)), "the first starter deck is yours");
        assertTrue(present(FlowIds.choiceId("theirs", 8)), "against the other faction's");
        assertTrue(session.byId(FlowIds.choiceId("yours", 8)).isEmpty(), "only the chosen faction's decks show");
        click(FlowIds.factionId("yours", Faction.NILFGAARD));
        assertTrue(present(FlowIds.choiceId("yours", 8)), "a faction puts its first deck on the side");
        assertTrue(chosen(FlowIds.factionId("yours", Faction.NILFGAARD)));
        UiSession.bring(session, FlowIds.decksId("yours"), FlowIds.choiceId("yours", 9));
        assertTrue(present(FlowIds.choiceId("yours", 9)));
        assertFalse(present(FlowIds.choiceId("yours", 8)), "one deck at a time");
    }

    @Test
    void anUnreadableProfileIsSetAsideOnRequest(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "{");
        open(new FileProfileStore(file));
        assertTrue(text(FlowIds.NOTE).contains("could not be read"), text(FlowIds.NOTE));
        click(FlowIds.NEW_PROFILE);
        assertTrue(text(FlowIds.NOTE).contains("profile.json.unreadable-"), text(FlowIds.NOTE));
        assertTrue(session.byId(FlowIds.NEW_GAME).isPresent(), "on the main menu");
    }

    @Test
    void escapeGoesUpTheMapButNotOutOfTheBuilderOrTheMatch() {
        open(ProfileStore.inMemory());
        for (var page : List.of(FlowIds.LOAD, FlowIds.SETTINGS, FlowIds.NEW_GAME)) {
            click(page);
            session.key(Key.ESCAPE).frame();
            assertTrue(session.byId(FlowIds.LOAD).isPresent(), "Esc from " + page + ": the main menu");
        }
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowIds.LOAD).isPresent(), "the main menu stays");
        assertEquals(0, exits.get(), "and Esc never quits");

        click(FlowIds.DECKS);
        click(FREE_NEW_DECK);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FREE_NEW_DECK).isPresent(), "Esc from a new deck: the deck library");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowIds.DECKS).isPresent(), "Esc from the deck library: the main menu");

        click(FlowIds.DECKS);
        click(FREE_NEW_DECK);
        var flow = new FlowController(ProfileStore.inMemory(), CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        click(FlowIds.leaderId(flow.builder().leaders(Faction.NORTHERN_REALMS).getFirst().id()));
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(DeckBuilderView.VALIDATION).isPresent(), "Esc does not lose the builder's changes");
        assertTrue(session.byId(FlowIds.CLOSE).isEmpty(), "no cross on the builder, whose Cancel loses changes");
        click(DeckBuilderView.DISCARD);
        assertTrue(session.byId(FREE_NEW_DECK).isPresent(), "Cancel goes back to the deck library");

        session.key(Key.ESCAPE).frame();
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowIds.FREE_PLAY).isPresent(), "Esc from free play: New game");
        click(FlowIds.FREE_PLAY);
        click(FlowIds.FREE_START);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(MATCH).isPresent(), "the match takes the keys while it is on");
    }

    @Test
    void theCrossGoesUpTheMap() {
        open(ProfileStore.inMemory());
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        click(FlowIds.CLOSE);
        assertTrue(session.byId(FlowIds.FREE_PLAY).isPresent(), "free play's cross: New game");
        click(FlowIds.CLOSE);
        assertTrue(session.byId(FlowIds.LOAD).isPresent(), "New game's cross: the main menu");
    }

    @Test
    void theScreenMapGoesOneStepUp() {
        assertEquals(Optional.of(new Flow.Main()), Flow.up(new Flow.NewGame()));
        assertEquals(Optional.of(new Flow.NewGame()), Flow.up(new Flow.FreePlay()));
        assertEquals(Optional.of(new Flow.Decks()), Flow.up(new Flow.NewDeck()));
        assertEquals(Optional.of(new Flow.Main()), Flow.up(new Flow.Decks()));
        assertEquals(Optional.of(new Flow.Main()), Flow.up(new Flow.Load()));
        assertEquals(Optional.of(new Flow.Main()), Flow.up(new Flow.Settings()));
        assertEquals(Optional.empty(), Flow.up(new Flow.Main()));
        assertEquals(Optional.empty(), Flow.up(new Flow.Building()));
    }
}
