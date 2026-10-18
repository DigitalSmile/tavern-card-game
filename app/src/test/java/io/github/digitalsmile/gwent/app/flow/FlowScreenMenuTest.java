package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.input.key.Key;
import dev.goldberry.widgets.controls.button.Button;
import io.github.digitalsmile.gwent.app.backdrop.Backdrops;
import io.github.digitalsmile.gwent.app.backdrop.BackdropsTest;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
        assertTrue(element(FlowScreen.ROOT).classes().contains(Backdrops.OVER));
        click(FlowScreen.NEW_GAME);
        assertTrue(session.byId(Backdrops.CANVAS).isPresent(), "New game");
    }

    @Test
    void theMainMenuOffersNewGameLoadSettingsAndQuit() {
        open(ProfileStore.inMemory());
        for (var id : List.of(FlowScreen.NEW_GAME, FlowScreen.DECKS, FlowScreen.LOAD, FlowScreen.SETTINGS,
                FlowScreen.EXIT)) {
            assertTrue(session.byId(id).isPresent(), id);
        }
        assertTrue(session.byId(FlowScreen.CLOSE).isEmpty(), "nothing to close on the main menu");
        click(FlowScreen.EXIT);
        assertEquals(1, exits.get(), "Quit");
    }

    @Test
    void theMainMenuAndNewGameAreListsOfWordsAndTheOtherPagesHaveNoPanelChrome() {
        open(ProfileStore.inMemory());
        assertTrue(element(FlowScreen.PANEL).classes().contains(FlowScreen.MENU));
        for (var id : List.of(FlowScreen.NEW_GAME, FlowScreen.DECKS, FlowScreen.LOAD, FlowScreen.SETTINGS,
                FlowScreen.EXIT)) {
            var classes = element(id).classes();
            assertTrue(classes.contains(FlowScreen.ITEM), id + ": " + classes);
            assertFalse(classes.contains("primary") || classes.contains("outlined"), id + " is a word, not a button");
        }
        click(FlowScreen.NEW_GAME);
        assertTrue(element(FlowScreen.PANEL).classes().contains(FlowScreen.MENU));
        for (var id : List.of(FlowScreen.RANDOM_GAME, FlowScreen.TOURNAMENT, FlowScreen.FREE_PLAY, FlowScreen.BACK)) {
            assertTrue(element(id).classes().contains(FlowScreen.ITEM), id);
        }
        click(FlowScreen.FREE_PLAY);
        assertFalse(element(FlowScreen.PANEL).classes().contains(FlowScreen.MENU), "free play keeps its controls");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void newGameShowsWhatIsToComeAndOpensFreePlay() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        assertTrue(disabled(FlowScreen.MULTIPLAYER), "Multiplayer is not there yet");
        assertFalse(disabled(FlowScreen.TOURNAMENT), "the Tournament is (ADR 0169)");
        assertEquals("Random game", ((Button) element(FlowScreen.RANDOM_GAME).widget()).label());
        assertFalse(disabled(FlowScreen.FREE_PLAY));
        click(FlowScreen.FREE_PLAY);
        assertTrue(present(FlowScreen.choiceId("yours", 0)), "the first starter deck is yours");
        assertTrue(present(FlowScreen.choiceId("theirs", 8)), "against the other faction's");
        assertTrue(session.byId(FlowScreen.choiceId("yours", 8)).isEmpty(), "only the chosen faction's decks show");
        click(FlowScreen.factionId("yours", Faction.NILFGAARD));
        assertTrue(present(FlowScreen.choiceId("yours", 8)), "a faction puts its first deck on the side");
        assertTrue(chosen(FlowScreen.factionId("yours", Faction.NILFGAARD)));
        UiSession.bring(session, FlowScreen.decksId("yours"), FlowScreen.choiceId("yours", 9));
        assertTrue(present(FlowScreen.choiceId("yours", 9)));
        assertFalse(present(FlowScreen.choiceId("yours", 8)), "one deck at a time");
    }

    @Test
    void anUnreadableProfileIsSetAsideOnRequest(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "{");
        open(new FileProfileStore(file));
        assertTrue(text(FlowScreen.NOTE).contains("could not be read"), text(FlowScreen.NOTE));
        click(FlowScreen.NEW_PROFILE);
        assertTrue(text(FlowScreen.NOTE).contains("profile.json.unreadable-"), text(FlowScreen.NOTE));
        assertTrue(session.byId(FlowScreen.NEW_GAME).isPresent(), "on the main menu");
    }

    @Test
    void escapeGoesUpTheMapButNotOutOfTheBuilderOrTheMatch() {
        open(ProfileStore.inMemory());
        for (var page : List.of(FlowScreen.LOAD, FlowScreen.SETTINGS, FlowScreen.NEW_GAME)) {
            click(page);
            session.key(Key.ESCAPE).frame();
            assertTrue(session.byId(FlowScreen.LOAD).isPresent(), "Esc from " + page + ": the main menu");
        }
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowScreen.LOAD).isPresent(), "the main menu stays");
        assertEquals(0, exits.get(), "and Esc never quits");

        click(FlowScreen.DECKS);
        click(FlowScreen.FREE_NEW_DECK);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowScreen.FREE_NEW_DECK).isPresent(), "Esc from a new deck: the deck library");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowScreen.DECKS).isPresent(), "Esc from the deck library: the main menu");

        click(FlowScreen.DECKS);
        click(FlowScreen.FREE_NEW_DECK);
        var flow = new FlowController(ProfileStore.inMemory(), CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        click(FlowScreen.leaderId(flow.builder().leaders(Faction.NORTHERN_REALMS).getFirst().id()));
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(DeckBuilderView.VALIDATION).isPresent(), "Esc does not lose the builder's changes");
        assertTrue(session.byId(FlowScreen.CLOSE).isEmpty(), "no cross on the builder, whose Cancel loses changes");
        click(DeckBuilderView.DISCARD);
        assertTrue(session.byId(FlowScreen.FREE_NEW_DECK).isPresent(), "Cancel goes back to the deck library");

        session.key(Key.ESCAPE).frame();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(FlowScreen.FREE_PLAY).isPresent(), "Esc from free play: New game");
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.FREE_START);
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(MATCH).isPresent(), "the match takes the keys while it is on");
    }

    @Test
    void theCrossGoesUpTheMap() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.CLOSE);
        assertTrue(session.byId(FlowScreen.FREE_PLAY).isPresent(), "free play's cross: New game");
        click(FlowScreen.CLOSE);
        assertTrue(session.byId(FlowScreen.LOAD).isPresent(), "New game's cross: the main menu");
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
