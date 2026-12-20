package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.app.match.MatchConfig;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.tournament.FinishedRunsView;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.record.Booking;
import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.MatchReport;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.profile.save.SavedGame;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Load page: the saved games and the records.
@Tag("data")
class FlowScreenLoadTest extends FlowScreenTestBase {

    @Test
    void theRecordsTabShowsTheLaddersAndForgetsADossier() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var seen = new Observation(StarterDecks.NILFGAARD.list(), Map.of(1, 6), OptionalInt.empty(), 9, Map.of(),
                List.of());
        var booked = Booking.book(Record.EMPTY, MatchReport.classic(zyvik, Faction.NILFGAARD,
                new MatchRead(0, Outcome.PLAYER_0_WINS, 2, 1, 12, seen)));
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty().withRecord(booked.record()));
        open(profiles);
        click(FlowIds.LOAD);
        assertEquals("Classic: 162 points · 1 matches, 1 won · Rating 929 (T1)", text(FlowIds.ladderId(Mode.CLASSIC)),
                "a win against zyvik at his calibrated 1314");
        assertEquals("Nilfgaard: 162 points · 1 matches, 1 won",
                text(FlowIds.ladderId(Mode.CLASSIC) + "-nilfgaard"));
        assertEquals("No Run has ended yet.", text(FinishedRunsView.NONE));
        assertEquals("Zyvik · 1 matches · remembers when you pass", text(FlowIds.dossierId("zyvik")));
        click(FlowIds.dossierId("zyvik") + "-forget");
        assertEquals("No Character has recorded anything about you yet.", text(FlowIds.DOSSIERS));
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
        click(FlowIds.LOAD);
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
        click(FlowIds.LOAD);
        assertTrue(text(FlowIds.SAVES).startsWith("Modern Random game against Zyvik · your deck around Blue Stripes"),
                text(FlowIds.SAVES));
        click(FlowIds.RESUME);
        assertEquals(Mode.MODERN, assertInstanceOf(MatchKind.Random.class, started.getFirst().kind()).start().mode(),
                "ADR 0182");
    }

    @Test
    void theSavesTabResumesTheKeptGameOnce() {
        var profiles = ProfileStore.inMemory();
        var save = kept(12);
        profiles.save(Profile.empty().withSave(Optional.of(save)));
        open(profiles);
        click(FlowIds.LOAD);
        assertTrue(text(FlowIds.SAVES).startsWith("Random game against Zyvik · your deck Blue Stripes · "),
                text(FlowIds.SAVES));
        click(FlowIds.RESUME);
        var start = assertInstanceOf(MatchKind.Random.class, started.getFirst().kind()).start();
        assertEquals(Optional.of(save.replay()), start.resume());
        assertEquals("zyvik", start.roll().opponent().id());
        assertEquals("nr-commandos", start.roll().deck().id());
        assertEquals(Optional.empty(), assertInstanceOf(Found.class, profiles.load()).profile().save(),
                "a saved game goes on once");
        click(MATCH);
        assertEquals("No saved games yet.", text(FlowIds.SAVES), "back on Load");
    }

    @Test
    void aSavedGameIsDeletedOrSetAsideWhenItNoLongerGoesOn() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty().withSave(Optional.of(kept(4))));
        open(profiles);
        click(FlowIds.LOAD);
        click(FlowIds.DELETE_SAVE);
        assertEquals("No saved games yet.", text(FlowIds.SAVES));
        assertEquals(Optional.empty(), assertInstanceOf(Found.class, profiles.load()).profile().save());

        var good = kept(4);
        var broken = new SavedGame(good.opponent(), good.deck(), good.filters(), new Replay(good.replay().seed(),
                good.replay().deck0(), good.replay().deck1(), List.of(new EndTurn(), new EndTurn())), good.saved());
        profiles.save(Profile.empty().withSave(Optional.of(broken)));
        session.close();
        open(profiles);
        click(FlowIds.LOAD);
        click(FlowIds.RESUME);
        assertTrue(started.isEmpty());
        assertTrue(text(FlowIds.BROKEN_SAVE).startsWith("The saved game no longer goes on"),
                text(FlowIds.BROKEN_SAVE));
    }

    @Test
    void loadSaysNothingIsKeptYet() {
        open(ProfileStore.inMemory());
        click(FlowIds.LOAD);
        assertEquals("No saved games yet.", text(FlowIds.SAVES));
        assertEquals("No records yet.", text(FlowIds.RECORDS));
        click(FlowIds.BACK);
        assertTrue(session.byId(FlowIds.NEW_GAME).isPresent());
    }
}
