package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.control.ControlProbe;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.app.tournament.CupResultView;
import io.github.digitalsmile.gwent.app.tournament.CustomCupView;
import io.github.digitalsmile.gwent.app.tournament.FinishedRunsView;
import io.github.digitalsmile.gwent.app.tournament.RunHubView;
import io.github.digitalsmile.gwent.app.tournament.SeriesView;
import io.github.digitalsmile.gwent.app.tournament.TournamentSetupView;
import io.github.digitalsmile.gwent.app.tournament.TournamentTexts;
import io.github.digitalsmile.gwent.app.tournament.WatchSeriesView;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.host.fixture.Eventually;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup.Opponents;
import io.github.digitalsmile.gwent.tournament.run.MatchPlan;
import io.github.digitalsmile.gwent.tournament.run.store.RunStore;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.Payout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Tournament through the flow's pages offscreen (game-flow 7.3, ADR 0169): the setup, the Run hub, a
/// Series, its Matches, the Cup's result and the Run's end, with Save and exit and Continue between. The
/// match screen is a stub; each Match is played headless with a Character standing in for the player and
/// booked through the Run's session, as the match screen books it at its end.
@Tag("data")
class TournamentFlowTest {

    private static final String MATCH = "stub-match";
    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    private static final double EFFORT = 0.02;

    private final ProfileStore profiles = ProfileStore.inMemory();
    private final RunStore runs = RunStore.inMemory();
    private final List<FlowScreen.MatchStart> started = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void open() {
        session = Offscreen.of(1600, 900).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(new FlowScreen(() -> new FlowController(profiles, DATA.pool(), RuleSet.STANDARD)
                        .withRuns(runs, EFFORT), SettingsStore.inMemory(Settings.DEFAULT),
                        language -> CardNames.of(DATA, language), start -> {
                    started.add(start);
                    return new Button("Leave", start.leave()).withAttributes(Attributes.NONE.id(MATCH));
                }, CardFaces.NONE, LabelInks.of(ColorTokens.bundled()), () -> {
                }, _ -> {
                }, Optional.empty(), AvatarSet.EMPTY));
        session.frame();
    }

    private Element element(String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    private boolean present(String id) {
        return session.byId(id).isPresent();
    }

    private String text(String id) {
        return ((Text) element(id).widget()).content();
    }

    /// Whether the control `id` cannot be pressed: a button, a bar's segment (ADR 0189).
    private boolean disabled(String id) {
        return ControlProbe.unavailable(session, id);
    }

    private void click(String id) {
        session.click(element(id));
        session.frame();
    }

    /// Lets the other Series play on while the hub looks again, until the hub offers `either` or `or`, and the
    /// Character met next has built its deck (ADR 0187).
    /// Moves the screen's clock on until the hub offers `either` or `or`: the Characters' Series run on real
    /// threads, so how many steps that takes depends on the machine, not on a count (ADR 0209).
    private void awaitHub(String either, String or) {
        Eventually.until(() -> {
            session.advance(Duration.ofMillis(500));
            session.frame();
            return (present(either) || present(or)) && !present(RunHubView.BUILDING);
        }, "the hub offering " + either + " or " + or);
    }

    /// The Match of `plan` played headless with Aldert Geert in the player's Seat, `actions` at most.
    private static MatchHost played(MatchPlan plan, int actions) {
        var catalog = ENGINE.catalog();
        var standIn = Roster.standard().find("aldert-geert").orElseThrow().withDeck(plan.playerDeck());
        var host = MatchHost.builder(ENGINE, new MatchSetup(RuleSet.STANDARD, plan.seed(),
                        plan.playerDeck().deck(catalog), plan.opponentDeck().deck(catalog)))
                .seat(Seat.FIRST, new CharacterOccupant(standIn.agent(ENGINE, plan.seed() + 1, Dossier.EMPTY, EFFORT, null)))
                .seat(Seat.SECOND, new CharacterOccupant(plan.opponent().agent(ENGINE, plan.seed() + 2, Dossier.EMPTY,
                        EFFORT, null)))
                .resume(plan.resume().map(saved -> saved.replay().actions()).orElse(List.of()))
                .start();
        host.run(actions);
        return host;
    }

    /// Plays the Match the last start began to its end and leaves it.
    private void playMatch() {
        var match = started.getLast().tournament().orElseThrow();
        var host = played(match.plan(), 5_000);
        assertTrue(host.over());
        match.session().played(match.plan(), host.replay(), Difficulty.NORMAL);
        click(MATCH);
    }

    @Test
    void aTavernCupIsEnteredPlayedAndItsRunEndedThroughThePages() {
        profiles.save(Profile.empty());
        open();
        // New game → Tournament: the Tavern Cup chosen, one place, filled
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        assertTrue(present(TournamentSetupView.presetId(CupPreset.TAVERN_CUP)));
        click(TournamentSetupView.presetId(CupPreset.HIGH_STAKES));
        assertEquals("8 entrants, T2–T3, knockout, best of 3, Lineups of 2 decks", text(TournamentSetupView.RULES));
        assertTrue(present(TournamentSetupView.factionId(1, Faction.MONSTERS)), "a second place for High Stakes");
        click(TournamentSetupView.presetId(CupPreset.TAVERN_CUP));
        click(TournamentSetupView.factionId(0, Faction.NILFGAARD));
        ControlProbe.bring(session, TournamentSetupView.placeId(0), TournamentSetupView.deckId(0, "ng-knights"));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("tournament"))
                .toList());
        click(TournamentSetupView.ENTER);
        // the hub: the player meets the top seed first
        assertTrue(text(RunHubView.TITLE).startsWith("Tavern Cup, Cup 1"), text(RunHubView.TITLE));
        assertTrue(present(RunHubView.NEXT));
        assertTrue(text(RunHubView.DOSSIER).endsWith(" has no Dossier on you yet."), text(RunHubView.DOSSIER));
        // Save and exit, and the Run is taken up again
        click(RunHubView.SAVE_EXIT);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        assertTrue(text(TournamentSetupView.UNDER_WAY).startsWith("A Run is under way"));
        click(TournamentSetupView.CONTINUE);
        assertTrue(present(RunHubView.PLAY));
        // the player's Series, one Match after another, until the Cup has no more for them
        int series = 0;
        int matches = 0;
        while (present(RunHubView.PLAY)) {
            click(RunHubView.PLAY);
            assertTrue(text(SeriesView.TITLE).startsWith("Against "));
            click(SeriesView.playId("ng-knights"));
            assertTrue(present(MATCH), "the match is on");
            playMatch();
            matches++;
            // a drawn Match is played again (ADR 0166), the Run's seed being drawn anew every time
            while (!present(SeriesView.OVER)) {
                click(SeriesView.playId("ng-knights"));
                playMatch();
                matches++;
            }
            assertTrue(present(SeriesView.matchId(0)));
            click(SeriesView.BACK);
            series++;
            awaitHub(RunHubView.PLAY, RunHubView.RESULT);
        }
        assertTrue(series >= 1);
        // the Characters' first-round Series, to watch (ADR 0179): the player sits in one of the four
        var watchable = IntStream.range(0, 4).mapToObj(slot -> "hub-watch-0-" + slot).filter(this::present).toList();
        assertEquals(3, watchable.size(), "three first-round Series without the player");
        // the Series to watch scroll, the latest first: which are in view depends on how far the others got
        click(watchable.stream().filter(id -> ControlProbe.clickable(session, id + "-play")).findFirst()
                .orElseThrow() + "-play");
        assertTrue(text(WatchSeriesView.TITLE).contains(" against "), text(WatchSeriesView.TITLE));
        assertTrue(text(WatchSeriesView.matchId(0)).startsWith("Match 1: "), text(WatchSeriesView.matchId(0)));
        int before = started.size();
        click(WatchSeriesView.matchId(0) + "-play");
        assertEquals(before + 1, started.size());
        var watched = started.getLast().watch().orElseThrow();
        assertTrue(started.getLast().tournament().isEmpty(), "a Match watched books nothing");
        assertEquals(watched.firstDeck().name("en"), started.getLast().decks().humanName());
        click(MATCH);
        assertTrue(present(WatchSeriesView.TITLE), "back to the Series watched");
        click(WatchSeriesView.BACK);
        // the result, then the Run's end
        click(RunHubView.RESULT);
        assertTrue(present(CupResultView.standingId(8)));
        assertTrue(present(CupResultView.BONUS));
        click(CupResultView.END);
        assertTrue(text(FlowScreen.NOTE).startsWith("The Run is over"), text(FlowScreen.NOTE));
        var record = ((Found) profiles.load()).profile().record();
        assertEquals(matches, record.ladders().of(Mode.CLASSIC).matches(), "every Match played, a drawn one too, on the ladder");
        assertTrue(runs.load().isEmpty(), "no Run under way");
        // and the Records tab lists it (ADR 0173)
        assertEquals(1, record.runs().size());
        click(FlowScreen.LOAD);
        assertTrue(text(FinishedRunsView.runId(1)).endsWith(" · 1 Cups · " + matches + " matches, " + record.runs()
                .getFirst().wins() + " won · Score " + record.runs().getFirst().score()), text(FinishedRunsView.runId(1)));
        assertTrue(text(FinishedRunsView.cupId(1, 1)).startsWith("Tavern Cup: place "), text(FinishedRunsView.cupId(1, 1)));
    }

    @Test
    void aCustomCupIsSetUpOnThePageAndEntered() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        // Custom: a league of four Tavern Characters, best of one
        click(TournamentSetupView.CUSTOM);
        assertEquals("4 entrants, T1–T2, league, best of 1", text(TournamentSetupView.RULES));
        assertTrue(disabled(CustomCupView.fieldId(16)), "a league of at most eight");
        // a knockout of sixteen Skellige Characters cannot be filled
        click(CustomCupView.bracketId(BracketKind.KNOCKOUT));
        click(CustomCupView.fieldId(16));
        click(CustomCupView.factionId(Optional.of(Faction.SKELLIGE)));
        assertEquals("16 entrants, T1–T2 of Skellige, knockout, best of 1", text(TournamentSetupView.RULES));
        assertTrue(text(CustomCupView.TOO_FEW).endsWith("the Cup needs 15."), text(CustomCupView.TOO_FEW));
        assertTrue(disabled(TournamentSetupView.ENTER));
        assertTrue(disabled(CustomCupView.bracketId(BracketKind.LEAGUE)), "sixteen is no league");
        // a best of five with one Ban: four places in the Lineup
        click(CustomCupView.lengthId(5));
        click(CustomCupView.bansId(1));
        assertTrue(Arrays.stream(Faction.values()).anyMatch(faction -> present(TournamentSetupView.factionId(3, faction))),
                "a fourth place");
        assertTrue(Arrays.stream(Faction.values()).noneMatch(faction -> present(TournamentSetupView.factionId(4, faction))),
                "no fifth");
        assertTrue(text(TournamentSetupView.RULES).endsWith("best of 5, Lineups of 4 decks, 1 Ban each"),
                text(TournamentSetupView.RULES));
        // back to a field of four, Bo1, hand-picked
        click(CustomCupView.fieldId(4));
        click(CustomCupView.lengthId(1));
        assertTrue(text(TournamentSetupView.RULES).endsWith("best of 1, Lineups of 2 decks, 1 Ban each"),
                "the Ban stays: a best of one allows it");
        click(CustomCupView.bansId(0));
        click(CustomCupView.opponentsId(Opponents.HAND_PICKED));
        assertEquals("Picked 0 of 3", text(CustomCupView.PICKED));
        assertTrue(disabled(TournamentSetupView.ENTER), "three to pick");
        // the roster's first four, at the top of the list
        click(CustomCupView.pickId("aldert-geert"));
        click(CustomCupView.pickId("stjepan"));
        click(CustomCupView.pickId("zyvik"));
        assertEquals("Picked 3 of 3", text(CustomCupView.PICKED));
        assertTrue(disabled(CustomCupView.pickId("thirteen")), "the field is full");
        click(CustomCupView.pickId("stjepan"));
        click(CustomCupView.pickId("thirteen"));
        // a preset and back keeps the custom Cup as it was
        click(TournamentSetupView.presetId(CupPreset.HIGH_STAKES));
        click(TournamentSetupView.CUSTOM);
        assertEquals("Picked 3 of 3", text(CustomCupView.PICKED));
        assertEquals("4 entrants, hand-picked, knockout, best of 1", text(TournamentSetupView.RULES));
        // when
        click(TournamentSetupView.ENTER);
        // then: the hub of a Cup named the Tournament, against the three picked
        assertTrue(text(RunHubView.TITLE).startsWith("Tournament, Cup 1"), text(RunHubView.TITLE));
        var cup = runs.load().orElseThrow().current().orElseThrow().cup();
        assertEquals(List.of("aldert-geert", "thirteen", "zyvik"), cup.characters().stream().map(CharacterProfile::id)
                .sorted().toList());
        assertEquals(BracketKind.KNOCKOUT, cup.rules().bracket());
    }

    @Test
    void aRunLeftInsideAMatchGoesOnInsideIt() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        click(TournamentSetupView.ENTER);
        click(RunHubView.PLAY);
        click(SeriesView.playId("nr-starter"));
        // the Match is left a dozen actions in, as Save and exit leaves it
        var match = started.getLast().tournament().orElseThrow();
        var host = played(match.plan(), 12);
        match.session().progress(match.plan(), host.replay());
        click(MATCH);
        click(FlowScreen.CLOSE);
        click(RunHubView.SAVE_EXIT);
        // when: the Run is taken up
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        click(TournamentSetupView.CONTINUE);
        // then: it goes on inside the Match, from where it was left
        var resumed = started.getLast().tournament().orElseThrow().plan();
        assertTrue(present(MATCH));
        assertEquals(host.replay().actions(), resumed.resume().orElseThrow().replay().actions());
        assertEquals(match.plan().seed(), resumed.seed());
    }

    @Test
    void loadsSavesTabListsTheRunAndResumesOrDeletesIt() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        click(TournamentSetupView.ENTER);
        click(RunHubView.SAVE_EXIT);
        // Load lists the Run where it stands
        click(FlowScreen.LOAD);
        assertTrue(text(FlowScreen.SAVED_RUN).startsWith("Tournament: Tavern Cup, Cup 1 · Score 0"),
                text(FlowScreen.SAVED_RUN));
        click(FlowScreen.RESUME_RUN);
        assertTrue(present(RunHubView.PLAY), "back at the hub");
        click(RunHubView.SAVE_EXIT);
        // and Delete gives it up
        click(FlowScreen.LOAD);
        click(FlowScreen.DELETE_RUN);
        assertTrue(!present(FlowScreen.SAVED_RUN));
        assertEquals("No saved games yet.", text(FlowScreen.SAVES));
        assertTrue(runs.load().isEmpty());
    }

    @Test
    void theCustomCupOffersALeagueOfSix() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        click(TournamentSetupView.CUSTOM);
        // a league of six (ADR 0188), which a knockout cannot be
        click(CustomCupView.fieldId(6));
        assertTrue(text(TournamentSetupView.RULES).startsWith("6 entrants"), text(TournamentSetupView.RULES));
        assertTrue(disabled(CustomCupView.bracketId(BracketKind.KNOCKOUT)), "no knockout of six");
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("custom-field"))
                .toList());
    }

    @Test
    void aModernRunStartsFromTheStarterPoolAndCarriesItsCollectionToTheNextCup() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        // Modern: the decks are built from the Starter pool at the starting allowance
        click(TournamentSetupView.modeId(Mode.MODERN));
        assertTrue(text(TournamentSetupView.MODERN_NOTE).startsWith("Modern: you build your decks from the Starter pool, "
                + "the 94 cards of the starter decks, under a Provision allowance of 130."), text(TournamentSetupView.MODERN_NOTE));
        assertTrue(present(TournamentSetupView.offFactionId(OffFaction.LIMITED)));
        click(TournamentSetupView.STAKES);
        assertTrue(!present(TournamentSetupView.POT), "no Pot without Stakes");
        click(TournamentSetupView.factionId(0, Faction.NILFGAARD));
        ControlProbe.bring(session, TournamentSetupView.placeId(0), TournamentSetupView.deckId(0, "ng-knights"));
        assertTrue(text(TournamentSetupView.builtId(0)).matches("25 cards · \\d+ of 1\\d\\d provisions"),
                text(TournamentSetupView.builtId(0)));
        click(TournamentSetupView.offFactionId(OffFaction.NONE));
        assertTrue(text(TournamentSetupView.builtId(0)).startsWith("25 cards"), text(TournamentSetupView.builtId(0)));
        assertTrue(!disabled(TournamentSetupView.ENTER));
        // the deck builder on the Starter pool, under the Cup's rules, and back
        click(TournamentSetupView.buildId(0));
        int bonus = DATA.pool().require(DeckPool.standard().find("ng-knights").orElseThrow().list().leaderId())
                .provision();
        assertTrue(text(DeckBuilderView.PROVISIONS).endsWith(" / " + (130 + bonus)), text(DeckBuilderView.PROVISIONS));
        assertEquals("Ready to play", text(DeckBuilderView.VALIDATION));
        click(DeckBuilderView.SAVE);
        assertTrue(present(TournamentSetupView.ENTER), "back on the setup");
        assertTrue(text(TournamentSetupView.builtId(0)).startsWith("25 cards"), text(TournamentSetupView.builtId(0)));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("tournament"))
                .toList());
        click(TournamentSetupView.ENTER);
        // the hub: the Collection and the allowance
        var run = runs.load().orElseThrow();
        assertEquals(Mode.MODERN, run.mode());
        var collection = run.holdings().orElseThrow().player().collection();
        assertEquals("Collection: 25 cards, " + collection.bound().size() + " Bound, " + collection.unbound().size()
                + " Unbound · Provision allowance 130", text(RunHubView.COLLECTION));
        // the Cup played to its end
        while (present(RunHubView.PLAY)) {
            click(RunHubView.PLAY);
            click(SeriesView.playId("ng-knights"));
            playMatch();
            while (!present(SeriesView.OVER)) {
                click(SeriesView.playId("ng-knights"));
                playMatch();
            }
            click(SeriesView.BACK);
            awaitHub(RunHubView.PLAY, RunHubView.RESULT);
        }
        click(RunHubView.RESULT);
        int allowance = runs.load().orElseThrow().holdings().orElseThrow().player().allowance();
        assertTrue(allowance >= 130 && allowance % 2 == 0, "2 a Series won, 4 more the Cup: " + allowance);
        assertEquals("Your Provision allowance: " + allowance, text(CupResultView.ALLOWANCE));
        // the next Cup: the Mode kept, the decks from the Collection
        click(CupResultView.NEXT);
        assertTrue(!present(TournamentSetupView.modeId(Mode.CLASSIC)), "the Run's Mode is kept");
        assertEquals("Modern: your decks come from your Collection of 25 cards, under your Provision allowance of "
                + allowance + ".", text(TournamentSetupView.MODERN_NOTE));
        click(TournamentSetupView.STAKES);
        click(TournamentSetupView.factionId(0, Faction.NILFGAARD));
        ControlProbe.bring(session, TournamentSetupView.placeId(0), TournamentSetupView.deckId(0, "ng-knights"));
        assertTrue(text(TournamentSetupView.builtId(0)).startsWith("25 cards"), text(TournamentSetupView.builtId(0)));
        click(TournamentSetupView.ENTER);
        assertTrue(present(RunHubView.COLLECTION));
        click(RunHubView.SAVE_EXIT);
        click(FlowScreen.LOAD);
        assertTrue(text(FlowScreen.SAVED_RUN).startsWith("Modern Tournament: Tavern Cup, Cup 2"), text(FlowScreen.SAVED_RUN));
    }

    @Test
    void aModernCupWithStakesIsStakedDeclinedAndPaidOutThroughThePages() {
        profiles.save(Profile.empty());
        open();
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.TOURNAMENT);
        click(TournamentSetupView.modeId(Mode.MODERN));
        click(TournamentSetupView.factionId(0, Faction.NILFGAARD));
        ControlProbe.bring(session, TournamentSetupView.placeId(0), TournamentSetupView.deckId(0, "ng-knights"));
        // the Stakes: on, the Tavern Cup's Pot of band I, the player's card for it
        assertTrue(ControlProbe.chosen(session, TournamentSetupView.STAKES), "on by default");
        assertTrue(ControlProbe.chosen(session, TournamentSetupView.potBandId(Band.I)));
        assertTrue(text(TournamentSetupView.POT).startsWith("You pay into the Pot: "), text(TournamentSetupView.POT));
        if (present(TournamentSetupView.POT + "-next")) {
            var first = text(TournamentSetupView.POT);
            click(TournamentSetupView.POT + "-next");
            assertTrue(!first.equals(text(TournamentSetupView.POT)), "another card");
        }
        click(TournamentSetupView.payoutId(Payout.WINNER_TAKES_ALL));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("tournament"))
                .toList());
        click(TournamentSetupView.ENTER);
        // the hub: the Pot, the deck with Edit
        assertTrue(text(RunHubView.POT).startsWith("Pot: "), text(RunHubView.POT));
        assertTrue(text(RunHubView.POT).contains("; you paid "), text(RunHubView.POT));
        assertEquals("Deck: " + DeckPool.standard().find("ng-knights").orElseThrow().name("en"),
                text(RunHubView.deckId("ng-knights")));
        click(RunHubView.deckId("ng-knights") + "-edit");
        assertTrue(present(DeckBuilderView.SAVE), "the deck builder on the Collection");
        click(DeckBuilderView.SAVE);
        assertTrue(present(RunHubView.PLAY), "back at the hub");
        assertTrue(!present(FlowScreen.RUN_DECK_PROBLEM), "the deck kept");
        // the Series: staked first, declined after
        int series = 0;
        int staked = 0;
        boolean firstHadStake = false;
        while (present(RunHubView.PLAY)) {
            assertTrue(!disabled(RunHubView.PLAY), "no deck to repair");
            click(RunHubView.PLAY);
            if (present(SeriesView.STAKE)) {
                assertTrue(present(SeriesView.optionId(0)));
                assertTrue(!present(SeriesView.playId("ng-knights")), "the Stake first");
                if (series == 0) {
                    firstHadStake = true;
                    click(SeriesView.optionId(0));
                    click(SeriesView.STAKE);
                    assertTrue(text(SeriesView.STAKES).startsWith("Stakes, band "), text(SeriesView.STAKES));
                    staked++;
                } else {
                    click(SeriesView.DECLINE);
                    assertEquals("You declined the Stake: the Series pays half Score.", text(SeriesView.STAKES));
                }
            } else if (present(SeriesView.STAKES)) {
                assertEquals("No Stakes: you share no band, so the Series pays full Score.", text(SeriesView.STAKES));
            }
            click(SeriesView.playId("ng-knights"));
            playMatch();
            while (!present(SeriesView.OVER)) {
                click(SeriesView.playId("ng-knights"));
                playMatch();
            }
            click(SeriesView.BACK);
            series++;
            awaitHub(RunHubView.PLAY, RunHubView.RESULT);
        }
        assertEquals(firstHadStake ? 1 : 0, staked, "the first Series staked when it could be");
        // the result: the Pot paid out, all of it to the winner
        click(RunHubView.RESULT);
        assertTrue(present(CupResultView.potId(0)), "the payout");
        assertTrue(!present(CupResultView.potId(1)), "winner takes all");
        var finished = runs.load().orElseThrow().finished().getLast();
        var taker = finished.pot().getFirst().to();
        assertTrue(finished.pot().stream().allMatch(transfer -> transfer.to().equals(taker)), "one taker");
        assertTrue(text(CupResultView.potId(0)).startsWith(taker.equals("player") ? "You take from the Pot: "
                : TournamentTexts.entrant(taker, Texts.of(Language.ENGLISH)) + " takes "), text(CupResultView.potId(0)));
    }
}
