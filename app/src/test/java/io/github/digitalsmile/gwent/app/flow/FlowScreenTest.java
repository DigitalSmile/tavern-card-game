package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.css.StyleElement;
import dev.goldberry.input.key.Key;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.image.ImageView;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.deck.CardTip;
import io.github.digitalsmile.gwent.app.deck.CardGrid;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.render.video.VideoWish;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.picture.Picture;
import io.github.digitalsmile.gwent.app.backdrop.Backdrops;
import io.github.digitalsmile.gwent.app.backdrop.BackdropsTest;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.control.ControlProbe;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckLibraryView;
import io.github.digitalsmile.gwent.app.deck.NewDeckView;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.MatchConfig;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.app.tournament.FinishedRunsView;
import io.github.digitalsmile.gwent.app.settings.AnimationSpeed;
import io.github.digitalsmile.gwent.app.settings.AudioBus;
import io.github.digitalsmile.gwent.app.settings.AudioLevels;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.settings.SettingsView;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.random.RandomFilters;
import io.github.digitalsmile.gwent.profile.record.Booking;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.FinishedRun;
import io.github.digitalsmile.gwent.profile.record.MatchReport;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.record.RunCup;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MatchRead;
import io.github.digitalsmile.gwent.roster.dossier.Observation;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/// The flow outside a match offscreen, on the real dump (ADR 0096).
@Tag("data")
class FlowScreenTest {

    private static final String MATCH = "stub-match";

    private final SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    private final List<FlowScreen.MatchStart> started = new ArrayList<>();
    private final AtomicInteger exits = new AtomicInteger();
    private final List<DisplayMode> displays = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void open(ProfileStore profiles) {
        open(profiles, AvatarSet.EMPTY);
    }

    private void open(ProfileStore profiles, AvatarSet avatars) {
        open(profiles, avatars, 1280, 720, CardFaces.NONE, PremiumCards.NONE);
    }

    private void open(ProfileStore profiles, AvatarSet avatars, int width, int height, CardFaces faces,
                      PremiumCards premium) {
        var sheets = GwentStyle.stylesheets();
        var data = CardData.standard();
        session = Offscreen.of(width, height).stylesheets(sheets).fonts(GameFace.sources()).session(new FlowScreen(
                () -> new FlowController(profiles, data.pool(), RuleSet.STANDARD), settings,
                language -> CardNames.of(data, language), start -> {
                    started.add(start);
                    return new Button("Leave", start.leave()).withAttributes(Attributes.NONE.id(MATCH));
                }, faces, LabelInks.of(ColorTokens.bundled()), exits::incrementAndGet, displays::add,
                Optional.empty(), avatars, MenuArt.NONE, premium));
        session.frame();
    }

    /// Opens the builder on a new Northern Realms deck.
    private void newDeck() {
        click(FlowScreen.DECKS);
        click(FlowScreen.FREE_NEW_DECK);
        var flow = new FlowController(ProfileStore.inMemory(), CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        click(FlowScreen.leaderId(flow.builder().leaders(Faction.NORTHERN_REALMS).getFirst().id()));
    }

    /// Whether the avatar `id` shows `file`: the id is its figure's, inside the view (ADR 0136).
    private boolean shows(String id, Path file) {
        assertTrue(element(id).classes().contains(AvatarView.CLASS), id);
        return element(id).findAncestor(ImageView.class).filter(view -> AvatarView.shows(view, file)).isPresent();
    }

    /// Whether the element `id` stands inside the element `ancestor` (ADR 0137: on its side).
    private boolean inside(String id, String ancestor) {
        for (StyleElement at = element(id).parent(); at != null; at = at.parent()) {
            if (ancestor.equals(at.id())) {
                return true;
            }
        }
        return false;
    }

    /// The repository's avatars (ADR 0136); the test is skipped without the art set.
    private static AvatarSet avatars() {
        var avatars = AvatarSet.locate();
        assumeFalse(avatars.isEmpty(), "no art set");
        return avatars;
    }

    private Element element(String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    private String text(String id) {
        return ((Text) element(id).widget()).content();
    }

    private String label(String id) {
        return ((Button) element(id).widget()).label();
    }

    /// Whether the control `id` cannot be pressed: a button, a bar's segment (ADR 0189).
    private boolean disabled(String id) {
        return ControlProbe.unavailable(session, id);
    }

    /// Whether the control `id` stands chosen: a segment, a crest, a switch (ADR 0189).
    private boolean chosen(String id) {
        return ControlProbe.chosen(session, id);
    }

    /// Whether the element `id` is built: a carousel builds the slide it shows alone (ADR 0189).
    private boolean present(String id) {
        return session.byId(id).isPresent();
    }

    private void click(String id) {
        session.click(element(id));
        session.frame();
    }

    @Test
    void everyPageStandsOverTheBackdropWhenThereIsOne() {
        var data = CardData.standard();
        session = Offscreen.of(1280, 720).stylesheets(GwentStyle.stylesheets())
                .fonts(GameFace.sources()).session(new FlowScreen(
                () -> new FlowController(ProfileStore.inMemory(), data.pool(), RuleSet.STANDARD), settings,
                language -> CardNames.of(data, language), start -> new Button("Leave", start.leave()), CardFaces.NONE,
                LabelInks.of(ColorTokens.bundled()), exits::incrementAndGet, displays::add,
                Optional.of(BackdropsTest.NOTHING)));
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
        ControlProbe.bring(session, FlowScreen.decksId("yours"), FlowScreen.choiceId("yours", 9));
        assertTrue(present(FlowScreen.choiceId("yours", 9)));
        assertFalse(present(FlowScreen.choiceId("yours", 8)), "one deck at a time");
    }

    @Test
    void aRandomGameRollsWithinTheFiltersAndStartsAgainstItsCharacter() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(FlowScreen.NEW_GAME);
        assertFalse(disabled(FlowScreen.RANDOM_GAME), "the Random game is here");
        click(FlowScreen.RANDOM_GAME);
        assertEquals("Your Classic rating: 900 (T1)", text(RandomGameView.RATING));
        assertTrue(chosen(RandomGameView.MODE_CLASSIC), "Classic chosen");
        assertTrue(session.byId(RandomGameView.MODERN_DECK).isEmpty());
        // Modern (ADR 0182): its own Rating, and the deck built around the chosen deck's leader ability
        click(RandomGameView.MODE_MODERN);
        assertTrue(chosen(RandomGameView.MODE_MODERN));
        assertEquals("Your Modern rating: 900 (T1)", text(RandomGameView.RATING));
        assertTrue(text(RandomGameView.MODERN_DECK).startsWith("Modern: your deck is built from the whole card pool"),
                text(RandomGameView.MODERN_DECK));
        click(RandomGameView.MODE_CLASSIC);
        assertTrue(chosen(RandomGameView.tierId(Optional.empty())));
        // when: the filters ask for a Nilfgaard T4
        click(RandomGameView.tierId(Optional.of(StrengthTier.T4)));
        click(RandomGameView.factionId(Optional.of(Faction.NILFGAARD)));
        var opponent = text(RandomGameView.OPPONENT);
        assertTrue(opponent.startsWith("Patricia Vegelbud") || opponent.startsWith("Count Tybalt"), opponent);
        assertTrue(text(RandomGameView.traitId("signature", 0)).startsWith("Rule: "));
        assertTrue(text(RandomGameView.traitId("flaw", 0)).startsWith("Weakness: "));
        // and the player's deck is adjusted to Blue Stripes
        click(RandomGameView.deckFactionId(Faction.NORTHERN_REALMS));
        ControlProbe.bring(session, RandomGameView.DECKS, RandomGameView.deckId("nr-commandos"));
        assertTrue(present(RandomGameView.deckId("nr-commandos")));
        // each deck with its strength as the calibration measured it (ADR 0165)
        assertEquals("Blue Stripes", text(RandomGameView.deckId("nr-commandos") + "-name"));
        assertEquals("1751", text(RandomGameView.deckId("nr-commandos") + "-badge"));
        assertEquals("Each deck's strength as the calibration measured it; the average deck is 1500.",
                text(RandomGameView.STRENGTH));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("random"))
                .toList());
        click(RandomGameView.PLAY);
        var start = started.getFirst();
        assertEquals("Blue Stripes", start.decks().humanName());
        var random = start.random().orElseThrow();
        assertEquals("nr-commandos", random.roll().deck().id());
        assertEquals(StrengthTier.T4, random.roll().opponent().tier());
        assertEquals(Optional.of(Opponent.of(random.roll().opponent())), start.opponent(), "it knows nothing yet");
        // and leaving the match goes back to the Random game, rolled anew
        click(MATCH);
        assertTrue(session.byId(RandomGameView.PLAY).isPresent());
    }

    @Test
    void theRolledCharacterStandsBesideItsAvatar() {
        var avatars = avatars();
        open(ProfileStore.inMemory(), avatars);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        click(RandomGameView.tierId(Optional.of(StrengthTier.T4)));
        click(RandomGameView.factionId(Optional.of(Faction.NILFGAARD)));
        var rolled = Roster.standard().all().stream()
                .filter(character -> text(RandomGameView.OPPONENT).startsWith(character.name().in("en"))).findFirst()
                .orElseThrow();
        assertTrue(shows(RandomGameView.AVATAR, avatars.of(rolled).orElseThrow()));
        assertTrue(session.byId(RandomGameView.traitId("signature", 0)).isPresent(), "its lines beside it");
        click(RandomGameView.REROLL);
        assertTrue(session.byId(RandomGameView.AVATAR).isPresent(), "a new roll, a new face");
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("random"))
                .toList());
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("home"))
                .toList());
    }

    @Test
    void freePlaysStepperShowsTheCharactersAvatar() {
        var avatars = avatars();
        open(ProfileStore.inMemory(), avatars);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        var roster = Roster.standard();
        assertTrue(shows(FlowScreen.FREE_CHARACTER_AVATAR,
                avatars.of(roster.find("aldert-geert").orElseThrow()).orElseThrow()), "the shown one, not yet seated");
        click(FlowScreen.FREE_CHARACTER_NEXT);
        click(FlowScreen.FREE_CHARACTER_NEXT);
        assertTrue(shows(FlowScreen.FREE_CHARACTER_AVATAR, avatars.of(roster.find("zyvik").orElseThrow()).orElseThrow()));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
    }

    @Test
    void freePlaysChoicesStandOnTheirSides() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(element(FlowScreen.FREE_YOURS).classes().contains("home-side-yours"));
        assertTrue(element(FlowScreen.FREE_THEIRS).classes().contains("home-side-theirs"));
        assertTrue(element(FlowScreen.PANEL).classes().contains(FlowScreen.VERSUS_PANEL), "the wider page");
        assertTrue(inside(FlowScreen.factionId("yours", Faction.NILFGAARD), FlowScreen.FREE_YOURS));
        assertTrue(inside(FlowScreen.choiceId("yours", 0), FlowScreen.FREE_YOURS));
        assertTrue(inside(FlowScreen.factionId("theirs", Faction.NILFGAARD), FlowScreen.FREE_THEIRS));
        click(FlowScreen.factionId("theirs", Faction.NORTHERN_REALMS));
        assertTrue(inside(FlowScreen.choiceId("theirs", 0), FlowScreen.FREE_THEIRS));
        assertFalse(inside(FlowScreen.choiceId("theirs", 0), FlowScreen.FREE_YOURS));
        for (var id : List.of(FlowScreen.tierId(Tier.RANDOM), FlowScreen.FREE_CHARACTER_SEAT, FlowScreen.FREE_CHARACTER_NEXT)) {
            assertTrue(inside(id, FlowScreen.FREE_THEIRS), id + ": who plays the opponent");
            assertFalse(inside(id, FlowScreen.FREE_YOURS), id);
        }
        assertFalse(inside(FlowScreen.FREE_START, FlowScreen.FREE_YOURS) || inside(FlowScreen.FREE_START, FlowScreen.FREE_THEIRS),
                "Play and the seed belong to both");
        assertTrue(session.overruns().isEmpty(), session.overruns().toString());
    }

    @Test
    void theRandomGamesPlayerAndOpponentStandOnTheirSides() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        for (var id : List.of(RandomGameView.RATING, RandomGameView.deckFactionId(Faction.MONSTERS))) {
            assertTrue(inside(id, RandomGameView.YOURS), id);
        }
        for (var id : List.of(RandomGameView.tierId(Optional.empty()), RandomGameView.factionId(Optional.empty()),
                RandomGameView.OPPONENT, RandomGameView.REROLL)) {
            assertTrue(inside(id, RandomGameView.THEIRS), id);
        }
        assertFalse(inside(RandomGameView.PLAY, RandomGameView.THEIRS));
        assertTrue(session.overruns().isEmpty(), session.overruns().toString());
    }

    @Test
    void withoutTheArtSetThePagesHaveNoAvatars() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER_AVATAR).isEmpty());
        click(FlowScreen.CLOSE);
        click(FlowScreen.RANDOM_GAME);
        assertTrue(session.byId(RandomGameView.AVATAR).isEmpty());
        assertTrue(session.byId(RandomGameView.OPPONENT).isPresent());
    }

    @Test
    void theTierFilterOffersTheTiersThereAre() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        click(RandomGameView.tierId(Optional.of(StrengthTier.T1)));
        assertTrue(text(RandomGameView.OPPONENT).contains("T1"));
        assertTrue(session.byId(RandomGameView.tierId(Optional.of(StrengthTier.T5))).isEmpty(), "no T5 yet");
        click(FlowScreen.BACK);
        assertTrue(session.byId(FlowScreen.FREE_PLAY).isPresent(), "back to New game");
    }

    @Test
    void theRecordsTabShowsTheLaddersAndForgetsADossier() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var seen = new Observation(StarterDecks.NILFGAARD.list(), Map.of(1, 6), OptionalInt.empty(), 9, Map.of(),
                Map.of(), List.of());
        var booked = Booking.book(Record.EMPTY, MatchReport.classic(zyvik, Faction.NILFGAARD,
                new MatchRead(0, Outcome.PLAYER_0_WINS, 2, 1, 12, seen)));
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty().withRecord(booked.record()));
        open(profiles);
        click(FlowScreen.LOAD);
        assertEquals("Classic: 162 points · 1 matches, 1 won · Rating 929 (T1)", text(FlowScreen.ladderId(Mode.CLASSIC)),
                "a win against zyvik at his calibrated 1314");
        assertEquals("Nilfgaard: 162 points · 1 matches, 1 won",
                text(FlowScreen.ladderId(Mode.CLASSIC) + "-nilfgaard"));
        assertEquals("No Run has ended yet.", text(FinishedRunsView.NONE));
        assertEquals("Zyvik · 1 matches · remembers when you pass", text(FlowScreen.dossierId("zyvik")));
        click(FlowScreen.dossierId("zyvik") + "-forget");
        assertEquals("No Character has recorded anything about you yet.", text(FlowScreen.DOSSIERS));
        var kept = assertInstanceOf(Found.class, profiles.load()).profile().record();
        assertEquals(Map.of(), kept.dossiers());
        assertEquals(booked.record().ladders(), kept.ladders(), "the ladders stay");
    }

    @Test
    void theRecordsTabListsTheFinishedRunsTheLatestFirst() {
        // given: two Runs ended, the second a won Masters and a custom Cup
        var first = new FinishedRun(Mode.CLASSIC, Instant.parse("2026-10-09T12:00:00Z"), List.of(
                new RunCup(Optional.of("tavern-cup"), List.of("velerad", "player", "zyvik", "otto-bamber"), 2, 300)),
                List.of(new RunMatch(Faction.NILFGAARD, 160, true), new RunMatch(Faction.NILFGAARD, 20, false)));
        var second = new FinishedRun(Mode.CLASSIC, Instant.parse("2026-10-10T12:00:00Z"), List.of(
                new RunCup(Optional.of("masters"), List.of("player", "vetala", "zyvik", "velerad"), 1, 625),
                new RunCup(Optional.empty(), List.of("zyvik", "velerad", "vetala", "player"), 4, 0)),
                List.of(new RunMatch(Faction.NORTHERN_REALMS, 200, true)));
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty().withRecord(Booking.end(Booking.end(Record.EMPTY, first), second)));
        open(profiles);
        // when
        click(FlowScreen.LOAD);
        // then: the second first, each Cup with the player's place, its winner and bonus
        assertTrue(text(FinishedRunsView.runId(2)).endsWith(" · 2 Cups · 1 matches, 1 won · Score 825"),
                text(FinishedRunsView.runId(2)));
        assertEquals("Masters: place 1 of 4 · won by You · bonus 625", text(FinishedRunsView.cupId(2, 1)));
        assertEquals("Tournament: place 4 of 4 · won by Zyvik · bonus 0", text(FinishedRunsView.cupId(2, 2)));
        assertTrue(text(FinishedRunsView.runId(1)).endsWith(" · 1 Cups · 2 matches, 1 won · Score 480"),
                text(FinishedRunsView.runId(1)));
        assertEquals("Tavern Cup: place 2 of 4 · won by Velerad · bonus 300", text(FinishedRunsView.cupId(1, 1)));
        assertTrue(element(FinishedRunsView.runId(2)).indexInParent() < element(FinishedRunsView.runId(1)).indexInParent(),
                "the latest first");
        assertTrue(session.byId(FinishedRunsView.NONE).isEmpty());
    }

    /// A Random game against Zyvik with Blue Stripes, kept after its first `actions` actions.
    private static SavedGame kept(int actions) {
        var data = CardData.standard();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var mine = DeckPool.standard().find("nr-commandos").orElseThrow();
        var session = MatchSession.of(data, mine.deck(data.pool()), zyvik.deck().deck(data.pool()),
                MatchConfig.tier1(8).withOpponent(Opponent.of(zyvik).thinking(0.05)).withAutoplay(true));
        for (int i = 0; i < actions; i++) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        return new SavedGame("zyvik", "nr-commandos", RandomFilters.ANY, session.replay(),
                Instant.parse("2026-10-08T09:30:00Z"));
    }

    @Test
    void aModernSaveSaysSoAndResumesInModern() {
        var profiles = ProfileStore.inMemory();
        var classic = kept(4);
        var modern = new SavedGame(classic.opponent(), classic.deck(), classic.filters(), Mode.MODERN, classic.replay(),
                classic.saved());
        profiles.save(Profile.empty().withSave(Optional.of(modern)));
        open(profiles);
        click(FlowScreen.LOAD);
        assertTrue(text(FlowScreen.SAVES).startsWith("Modern Random game against Zyvik · your deck around Blue Stripes"),
                text(FlowScreen.SAVES));
        click(FlowScreen.RESUME);
        assertEquals(Mode.MODERN, started.getFirst().random().orElseThrow().mode(), "ADR 0182");
    }

    @Test
    void theSavesTabResumesTheKeptGameOnce() {
        var profiles = ProfileStore.inMemory();
        var save = kept(12);
        profiles.save(Profile.empty().withSave(Optional.of(save)));
        open(profiles);
        click(FlowScreen.LOAD);
        assertTrue(text(FlowScreen.SAVES).startsWith("Random game against Zyvik · your deck Blue Stripes · "),
                text(FlowScreen.SAVES));
        click(FlowScreen.RESUME);
        var start = started.getFirst().random().orElseThrow();
        assertEquals(Optional.of(save.replay()), start.resume());
        assertEquals("zyvik", start.roll().opponent().id());
        assertEquals("nr-commandos", start.roll().deck().id());
        assertEquals(Optional.empty(), assertInstanceOf(Found.class, profiles.load()).profile().save(),
                "a saved game goes on once");
        click(MATCH);
        assertEquals("No saved games yet.", text(FlowScreen.SAVES), "back on Load");
    }

    @Test
    void aSavedGameIsDeletedOrSetAsideWhenItNoLongerGoesOn() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty().withSave(Optional.of(kept(4))));
        open(profiles);
        click(FlowScreen.LOAD);
        click(FlowScreen.DELETE_SAVE);
        assertEquals("No saved games yet.", text(FlowScreen.SAVES));
        assertEquals(Optional.empty(), assertInstanceOf(Found.class, profiles.load()).profile().save());

        var good = kept(4);
        var broken = new SavedGame(good.opponent(), good.deck(), good.filters(), new Replay(good.replay().seed(),
                good.replay().deck0(), good.replay().deck1(), List.of(new EndTurn(), new EndTurn())), good.saved());
        profiles.save(Profile.empty().withSave(Optional.of(broken)));
        session.close();
        open(profiles);
        click(FlowScreen.LOAD);
        click(FlowScreen.RESUME);
        assertTrue(started.isEmpty());
        assertTrue(text(FlowScreen.BROKEN_SAVE).startsWith("The saved game no longer goes on"),
                text(FlowScreen.BROKEN_SAVE));
    }

    @Test
    void loadSaysNothingIsKeptYet() {
        open(ProfileStore.inMemory());
        click(FlowScreen.LOAD);
        assertEquals("No saved games yet.", text(FlowScreen.SAVES));
        assertEquals("No records yet.", text(FlowScreen.RECORDS));
        click(FlowScreen.BACK);
        assertTrue(session.byId(FlowScreen.NEW_GAME).isPresent());
    }

    @Test
    void theLanguageSwitchesInSettingsAtOnceAndIsKept() {
        open(ProfileStore.inMemory());
        click(FlowScreen.SETTINGS);
        click(SettingsView.choiceId("language", Language.RUSSIAN.code()));
        assertEquals(Language.RUSSIAN, settings.load().language());
        assertTrue(chosen(SettingsView.choiceId("language", Language.RUSSIAN.code())));
        assertEquals("Скорость, сложность и детализация меняются со следующего матча.", text(SettingsView.NEXT_MATCH), "at once");
        click(FlowScreen.BACK);
        assertEquals("Новая игра", ((Button) element(FlowScreen.NEW_GAME).widget()).label());
    }

    @Test
    void settingsAreKeptAtOnceAndTheDisplayIsApplied() {
        open(ProfileStore.inMemory());
        click(FlowScreen.SETTINGS);
        click(SettingsView.choiceId("display", "window"));
        assertEquals(List.of(DisplayMode.WINDOW), displays, "applied at once");
        click(SettingsView.choiceId("quality", "high"));
        click(SettingsView.choiceId("speed", "fastest"));
        click(SettingsView.choiceId("difficulty", "hard"));
        ControlProbe.slide(session, SettingsView.volumeId(AudioBus.MUSIC), 50);
        assertTrue(chosen(SettingsView.MUTE), "muted when unfocused by default");
        click(SettingsView.MUTE);
        var kept = settings.load();
        assertEquals(DisplayMode.WINDOW, kept.display());
        assertEquals("high", kept.quality().word());
        assertEquals(AnimationSpeed.FASTEST, kept.speed());
        assertEquals(Difficulty.HARD, kept.difficulty());
        assertEquals(AudioLevels.DEFAULT.level(AudioBus.MUSIC) - AudioLevels.STEP, kept.audio().level(AudioBus.MUSIC));
        assertFalse(kept.audio().muteUnfocused());
        assertEquals("50", text(SettingsView.volumeId(AudioBus.MUSIC) + "-level"));
        assertEquals(List.of(DisplayMode.WINDOW), displays, "only a display change moves the window");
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
    void freePlayBuildsFromEveryCardAndPlaysTheChosenDecksAiAndSeed() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.FREE_NEW_DECK);
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        var first = flow.builder().leaders(Faction.NILFGAARD).getFirst();
        assertTrue(session.byId(FlowScreen.leaderId(first.id())).isEmpty(), "Northern Realms' leaders first");
        click(NewDeckView.factionId(Faction.NILFGAARD));
        assertTrue(chosen(NewDeckView.factionId(Faction.NILFGAARD)));
        click(FlowScreen.leaderId(first.id()));
        var pages = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(pages.substring(pages.lastIndexOf(' ') + 1)) > 10, "every implemented card: " + pages);
        click(DeckBuilderView.SAVE);
        assertEquals("New Nilfgaard deck", text(FlowScreen.freeDeckId(0, "title")), "back on the deck library");
        assertEquals(1, assertInstanceOf(Found.class, profiles.load()).profile().freePlay().size());
        click(FlowScreen.CLOSE);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);

        click(FlowScreen.factionId("theirs", Faction.NORTHERN_REALMS));
        click(FlowScreen.tierId(Tier.RANDOM));
        assertTrue(session.focus(FlowScreen.FREE_SEED));
        for (var key : List.of("4", "x", "2")) {
            session.type(key);
        }
        session.frame();
        click(FlowScreen.FREE_START);
        var start = started.getFirst();
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), start.decks().opponentName());
        assertEquals(Optional.of(Opponent.of(Tier.RANDOM)), start.opponent());
        assertEquals(OptionalLong.of(42), start.seed(), "a key that is not a digit is refused");
        click(MATCH);
        assertTrue(session.byId(FlowScreen.FREE_START).isPresent(), "the match's way back leads to free play");
    }

    @Test
    void freePlaySeatsACharacterWithItsDeck() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(chosen(FlowScreen.tierId(Tier.LOOKAHEAD)), "tier 1 until a Character is seated");
        assertEquals("Aldert Geert", label(FlowScreen.FREE_CHARACTER_SEAT), "the roster's first is shown");
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER).isEmpty(), "but not seated");
        // when: two steps along the roster seat Zyvik
        click(FlowScreen.FREE_CHARACTER_NEXT);
        click(FlowScreen.FREE_CHARACTER_NEXT);
        // then: he plays his own deck, and the page says who he is
        assertEquals("Zyvik", label(FlowScreen.FREE_CHARACTER_SEAT));
        assertTrue(disabled(FlowScreen.FREE_CHARACTER_SEAT));
        assertFalse(chosen(FlowScreen.tierId(Tier.LOOKAHEAD)));
        int siege = DeckPool.standard().all().indexOf(DeckPool.standard().find("nr-siege").orElseThrow());
        assertTrue(present(FlowScreen.choiceId("theirs", siege)), "Kaedweni Siege is the opponent's deck");
        assertEquals("Zyvik, Kaedweni sergeant · T2 · plays Kaedweni Siege", text(FlowScreen.FREE_CHARACTER));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
        click(FlowScreen.FREE_START);
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(Optional.of(Opponent.of(zyvik)), started.getFirst().opponent());
        assertEquals("Kaedweni Siege", started.getFirst().decks().opponentName());
        // and a tier takes the Seat back, the Character staying shown
        click(MATCH);
        click(FlowScreen.tierId(Tier.RANDOM));
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER).isEmpty());
        assertFalse(disabled(FlowScreen.FREE_CHARACTER_SEAT));
        click(FlowScreen.FREE_CHARACTER_SEAT);
        assertTrue(disabled(FlowScreen.FREE_CHARACTER_SEAT), "pressing the name seats him again");
    }

    @Test
    void noCharactersNameOverrunsItsRowInEitherLanguage() {
        for (var language : Language.values()) {
            settings.save(Settings.DEFAULT.withLanguage(language));
            open(ProfileStore.inMemory());
            click(FlowScreen.NEW_GAME);
            click(FlowScreen.FREE_PLAY);
            // The names are long (Barnabas-Basil Foulty): the stepper has a row of its own, not the tiers'.
            assertNotSame(element(FlowScreen.tierId(Tier.SEARCH)).parent(), element(FlowScreen.FREE_CHARACTER_NEXT).parent());
            for (int i = 0; i < Roster.standard().all().size(); i++) {
                click(FlowScreen.FREE_CHARACTER_NEXT);
                var name = label(FlowScreen.FREE_CHARACTER_SEAT);
                assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                                || overrun.toString().contains("free-ai"))
                        .toList(), language + ", " + name);
            }
            session.close();
            session = null;
        }
    }

    @Test
    void theStepperGoesRoundTheRosterAndSpeaksRussian() {
        settings.save(Settings.DEFAULT.withLanguage(Language.RUSSIAN));
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.FREE_CHARACTER_PREVIOUS);
        assertEquals("Сесиль Бурдон", label(FlowScreen.FREE_CHARACTER_SEAT), "back from the first is the last");
        for (int i = 0; i < 41; i++) {
            click(FlowScreen.FREE_CHARACTER_PREVIOUS);
        }
        assertEquals("Ирина Ренар", label(FlowScreen.FREE_CHARACTER_SEAT));
        assertEquals("Ирина Ренар, директор театра · T2 · колода «Работорговцы»", text(FlowScreen.FREE_CHARACTER));
    }

    @Test
    void editingAFreePlayDeckTakesCardsOutAndCancelKeepsIt() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Formation", StarterDecks.NILFGAARD.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertEquals("Ready to play", text(DeckBuilderView.VALIDATION));
        var first = StarterDecks.NILFGAARD.list().cardIds().getFirst();
        ControlProbe.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        ControlProbe.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        assertEquals("23 of at least 25 cards", text(DeckBuilderView.VALIDATION));
        click(DeckBuilderView.DISCARD);
        assertEquals("Ready to play", text(FlowScreen.freeDeckId(0, "status")), "cancel keeps the deck");

        click(FlowScreen.freeDeckId(0, "edit"));
        ControlProbe.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        click(DeckBuilderView.SAVE);
        assertEquals("24 of at least 25 cards", text(FlowScreen.freeDeckId(0, "status")));
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        assertEquals(DeckPool.standard().all().size(), flow.freePlayChoices("en").size(), "an illegal deck is not offered");
        click(FlowScreen.freeDeckId(0, "delete"));
        assertTrue(session.byId(FlowScreen.freeDeckId(0, "row")).isEmpty());
    }

    @Test
    void pressingACardThatCannotBeAddedSaysWhy() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isEmpty());
        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isPresent(), "a third copy, or a full deck, is refused");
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

    @Test
    void theDeckLibraryShowsAFactionsDecksAndFreePlayLeadsToIt() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay()
                .add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))
                .add(new SavedDeck("Formation", StarterDecks.NILFGAARD.list()))));
        open(profiles);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.FREE_DECKS);
        assertTrue(chosen(DeckLibraryView.filterId(Optional.empty())), "every faction's decks");
        assertTrue(present(FlowScreen.freeDeckId(0, "row")) && present(FlowScreen.freeDeckId(1, "row")));
        assertEquals("Ready to play", text(FlowScreen.freeDeckId(1, "status")));
        click(DeckLibraryView.filterId(Optional.of(Faction.NILFGAARD)));
        assertFalse(present(FlowScreen.freeDeckId(0, "row")), "Northern Realms' deck is not shown");
        assertTrue(present(FlowScreen.freeDeckId(1, "row")));
        assertTrue(present(FlowScreen.FREE_NEW_DECK), "a new deck is always offered");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void theBuildersBarsFilterTheCollection() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertTrue(chosen(DeckBuilderView.filterId("type", 0)) && chosen(DeckBuilderView.filterId("color", 0))
                && chosen(DeckBuilderView.filterId("cost", 0)), "everything at first");
        var all = text(DeckBuilderView.PAGE);
        click(DeckBuilderView.filterId("cost", 3));
        assertTrue(chosen(DeckBuilderView.filterId("cost", 3)));
        click(DeckBuilderView.filterId("color", 1));
        click(DeckBuilderView.filterId("type", 1));
        assertTrue(chosen(DeckBuilderView.filterId("type", 1)) && chosen(DeckBuilderView.filterId("color", 1)));
        var dear = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(dear.substring(dear.lastIndexOf(' ') + 1))
                < Integer.parseInt(all.substring(all.lastIndexOf(' ') + 1)), dear + " of " + all);
        click(DeckBuilderView.filterId("cost", 0));
        assertTrue(chosen(DeckBuilderView.filterId("cost", 0)), "All lets every cost through again");
        // the power has a bar of its own (ADR 0193): strong units only
        click(DeckBuilderView.filterId("power", 3));
        assertTrue(chosen(DeckBuilderView.filterId("power", 3)));
        var strong = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(strong.substring(strong.lastIndexOf(' ') + 1))
                < Integer.parseInt(all.substring(all.lastIndexOf(' ') + 1)), strong + " of " + all);
        click(DeckBuilderView.filterId("power", 0));
        assertTrue(text(DeckBuilderView.PROVISIONS).matches("\\d+ / \\d+"), text(DeckBuilderView.PROVISIONS));
        assertTrue(present(DeckBuilderView.LEADER_BANNER) && present(DeckBuilderView.PROVISIONS_BAR));
        assertTrue(present(DeckBuilderView.cardId(0) + "-pips"), "a card's copies as pips");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void aLargerWindowShowsMoreCardsAPage() {
        open(ProfileStore.inMemory());
        newDeck();
        assertTrue(present(DeckBuilderView.cardId(CardGrid.PAGE - 1)));
        assertFalse(present(DeckBuilderView.cardId(CardGrid.PAGE)), "six by three at 1280 x 720");
        session.close();
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 2560, 1440, CardFaces.NONE, PremiumCards.NONE);
        newDeck();
        assertTrue(present(DeckBuilderView.cardId(39)), "ten by four at 2560 x 1440");
        assertFalse(present(DeckBuilderView.cardId(40)));
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void theCardUnderThePointerPlaysItsPremiumVideoUnlessTheSettingsPlayNone() {
        var played = new ArrayList<Integer>();
        var ended = new AtomicInteger();
        var premium = new PremiumCards() {
            @Override
            public Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds) {
                return Map.of();
            }

            @Override
            public boolean baked() {
                return true;
            }

            @Override
            public boolean has(int cardId) {
                return true;
            }

            @Override
            public void policy(PremiumPolicy value) {
            }

            @Override
            public void stop() {
            }

            @Override
            public Optional<MediaPlayer> preview(int cardId, Runnable onPlaying) {
                played.add(cardId);
                return Optional.empty();
            }

            @Override
            public void endPreview() {
                ended.incrementAndGet();
            }
        };
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 1280, 720, CardFaces.NONE, premium);
        newDeck();
        int before = played.size();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.frame();
        assertTrue(played.size() > before, "the card under the pointer asks for its video");
        int first = played.getLast();
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertNotEquals(first, played.getLast(), "and the next one its own");
        assertTrue(session.byId(DeckBuilderView.PREVIEW).isEmpty(), "nothing shows until a video plays");
        click(DeckBuilderView.DISCARD);
        session.close();
        settings.save(settings.load().withPremium(PremiumPolicy.OFF));
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 1280, 720, CardFaces.NONE, premium);
        newDeck();
        int asked = played.size();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertEquals(asked, played.size(), "no premium card plays under Off");
    }

    @Test
    void theCardUnderThePointerShowsItsDescriptionBesideItAndLetsThePointerThrough() {
        open(ProfileStore.inMemory());
        newDeck();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.frame();
        assertEquals(((Pressable) element(DeckBuilderView.cardId(0)).widget()).name(), text(CardTip.NAME));
        // the next card lies under the description: the pointer reaches it all the same
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertEquals(((Pressable) element(DeckBuilderView.cardId(1)).widget()).name(), text(CardTip.NAME));
        session.hover(element(DeckBuilderView.SAVE));
        session.frame();
        assertFalse(present(CardTip.ID), "gone when the pointer leaves the cards");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void aRightClickShowsTheCardWholeAndEscOrTheCrossClosesIt() {
        open(ProfileStore.inMemory());
        newDeck();
        var name = ((Pressable) element(DeckBuilderView.cardId(2)).widget()).name();
        ControlProbe.rightClick(session, DeckBuilderView.cardId(2));
        assertTrue(present(InspectView.SCRIM));
        assertTrue(present(InspectView.ABILITY), "its ability, keywords and flavour");
        assertFalse(present(CardTip.ID), "no description over the details");
        assertEquals("0 of at least 25 cards", text(DeckBuilderView.VALIDATION), "a right click adds nothing");
        session.key(Key.ESCAPE).frame();
        assertFalse(present(InspectView.SCRIM), "Esc closes the details");
        assertTrue(present(DeckBuilderView.VALIDATION), "and only them");
        ControlProbe.rightClick(session, DeckBuilderView.cardId(2));
        click(InspectView.CLOSE);
        assertFalse(present(InspectView.SCRIM));
        assertFalse(name.isEmpty());
    }

    @Test
    void theLeaderTheStratagemAndADeckCardShowWhole() {
        open(ProfileStore.inMemory());
        newDeck();
        click(DeckBuilderView.LEADER_BANNER);
        assertTrue(present(InspectView.SCRIM), "the leader ability pressed");
        assertEquals(text(DeckBuilderView.LEADER), text(InspectView.NAME));
        click(InspectView.CLOSE);
        click(DeckBuilderView.STRATAGEM + "-press");
        assertTrue(present(InspectView.SCRIM), "the stratagem pressed");
        session.key(Key.ESCAPE).frame();
        click(DeckBuilderView.cardId(0));
        var added = ((Pressable) element(DeckBuilderView.cardId(0)).widget()).name();
        var card = CardData.standard().pool().collectible()
                .filter(found -> CardNames.of(CardData.standard(), Language.ENGLISH).name().apply(found.def().id())
                        .equals(added)).findFirst().orElseThrow().def();
        ControlProbe.rightClick(session, DeckBuilderView.entryId(card.id()));
        assertTrue(present(InspectView.SCRIM), "a deck card right-clicked");
        assertEquals(added, text(InspectView.NAME));
        click(InspectView.CLOSE);
        assertTrue(present(DeckBuilderView.entryId(card.id())), "and not taken out");
    }
}
