package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.dossier.DeckRecord;
import io.github.digitalsmile.gwent.roster.dossier.MatchRead;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.roster.dossier.Observation;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingTest {

    private static final Observation SEEN = new Observation(new DeckList(202181, 202140, List.of(122101)),
            Map.of(1, 6, 2, 3), OptionalInt.of(2), 17, Map.of(Row.MELEE, 4, Row.RANGED, 1), Map.of(122101, 9),
            List.of(122101));

    private static MatchRead won(int margin) {
        return new MatchRead(0, Outcome.PLAYER_0_WINS, 2, 1, margin, SEEN);
    }

    @Test
    void aClassicWinIsBookedOnItsLaddersAndTheRatingMoves() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var booked = Booking.book(Record.EMPTY, MatchReport.classic(zyvik, Faction.NILFGAARD, won(12)));
        assertEquals(new Score(zyvik.tier(), Result.WIN_2_1, Difficulty.NORMAL, false, 12), booked.score());
        assertEquals(150 + 12, booked.score().points());
        var ladders = booked.record().ladders();
        assertEquals(new Standing(162, 1, 1), ladders.of(Mode.CLASSIC));
        assertEquals(new Standing(162, 1, 1), ladders.classic(Faction.NILFGAARD));
        assertEquals(Standing.EMPTY, ladders.classic(Faction.NORTHERN_REALMS));
        assertEquals(Rating.START, booked.before());
        assertEquals(Rating.START.after(1213, Result.WIN_2_1), booked.after(), "against his calibrated Elo");
        assertEquals(booked.after(), ladders.rating(Mode.CLASSIC));
        assertEquals(Rating.START, ladders.rating(Mode.MODERN));
    }

    @Test
    void theRatingMovesAgainstTheEloTheReportCarries() {
        // given: zyvik at an Elo far above his own
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var report = new MatchReport(Mode.CLASSIC, zyvik, Faction.NILFGAARD, won(0), Difficulty.NORMAL, false, 1900);
        // when
        var booked = Booking.book(Record.EMPTY, report);
        // then: the win against a T4's strength counts as one, and his Tier still sets the Score
        assertEquals(Rating.START.after(1900, Result.WIN_2_1), booked.after());
        assertTrue(booked.after().elo() - 900 > Rating.START.after(1213, Result.WIN_2_1).elo() - 900);
        assertEquals(zyvik.tier(), booked.score().opponent());
    }

    @Test
    void theCharacterRecordsOnlyWhatItRemembers() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(List.of(MemoryKey.PASS_POINT), zyvik.memory());
        var record = Booking.book(Record.EMPTY, MatchReport.classic(zyvik, Faction.NILFGAARD, won(0))).record();
        var dossier = record.dossier("zyvik");
        assertEquals(1, dossier.matches());
        assertEquals(OptionalDouble.of(6), dossier.passPoint(1));
        assertEquals(OptionalDouble.of(3), dossier.passPoint(2));
        assertFalse(dossier.maxBurst().isPresent(), "he does not remember bursts");
        assertTrue(dossier.decklist().isEmpty());
        assertEquals(Map.of(), dossier.decks(), "nor how decks did");
        // and a second match adds to the tally
        var again = Booking.book(record, MatchReport.classic(zyvik, Faction.NILFGAARD, won(0))).record();
        assertEquals(2, again.dossier("zyvik").matches());
    }

    @Test
    void aCharacterWhoDoesNotAdaptKeepsNoDossier() {
        var aldert = Roster.standard().find("aldert-geert").orElseThrow();
        var record = Booking.book(Record.EMPTY, MatchReport.classic(aldert, Faction.NILFGAARD, won(5))).record();
        assertEquals(Map.of(), record.dossiers());
        assertEquals(1, record.ladders().of(Mode.CLASSIC).matches());
    }

    @Test
    void aModernMatchLeavesTheClassicLaddersAlone() {
        var raymond = Roster.standard().find("raymond-maarloeve").orElseThrow();
        var report = new MatchReport(Mode.MODERN, raymond, Faction.NORTHERN_REALMS,
                new MatchRead(0, Outcome.PLAYER_1_WINS, 0, 2, 0, SEEN), Difficulty.NORMAL, false);
        var booked = Booking.book(Record.EMPTY, report);
        assertEquals(new Standing(0, 1, 0), booked.record().ladders().of(Mode.MODERN));
        assertEquals(Map.of(), booked.record().ladders().classic());
        assertEquals(Rating.START, booked.record().ladders().rating(Mode.CLASSIC));
        assertTrue(Rating.START.elo() - booked.after().elo() <= 1, "a loss to a T4 costs a 900 nearly nothing");
        var dossier = booked.record().dossier("raymond-maarloeve");
        assertEquals(SEEN.decklist(), dossier.decklist().orElseThrow());
        assertEquals(new DeckRecord(1, 0), dossier.record(SEEN.decklist()), "the lost Match with the deck (ADR 0178)");
        assertEquals(List.of(122101), List.copyOf(dossier.mulliganPattern().keySet()));
    }

    @Test
    void dossiersAreForgottenOneOrAll() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var record = Booking.book(Booking.book(Record.EMPTY, MatchReport.classic(zyvik, Faction.NILFGAARD, won(0)))
                .record(), MatchReport.classic(velerad, Faction.NILFGAARD, won(0))).record();
        assertEquals(2, record.dossiers().size());
        assertEquals(List.of("velerad"), List.copyOf(record.withoutDossier("zyvik").dossiers().keySet()));
        assertEquals(Map.of(), record.withoutDossiers().dossiers());
        assertEquals(record.ladders(), record.withoutDossiers().ladders());
    }

    @Test
    void aRunsMatchMovesTheRatingAndTheDossierAndLeavesTheLaddersToTheRunsEnd() {
        // given: zyvik beaten in a Tournament Run (ADR 0168)
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var report = MatchReport.classic(zyvik, Faction.NILFGAARD, won(12));
        // when
        var rated = Booking.rate(Record.EMPTY, report);
        // then: the same Score and Rating as a Random game's, the Dossier grown, no ladder booked
        var booked = Booking.book(Record.EMPTY, report);
        assertEquals(booked.score(), rated.score());
        assertEquals(booked.after(), rated.record().ladders().rating(Mode.CLASSIC));
        assertEquals(1, rated.record().dossier("zyvik").matches());
        assertEquals(Standing.EMPTY, rated.record().ladders().of(Mode.CLASSIC));
    }

    @Test
    void aFinishedRunBooksItsMatchesOnTheTotalAndTheirFactionsAndItsBonusOnTheTotal() {
        var ladders = Ladders.EMPTY.withRating(Mode.CLASSIC, new Rating(950)).bookRun(Mode.CLASSIC, List.of(
                new RunMatch(Faction.NILFGAARD, 160, true), new RunMatch(Faction.NILFGAARD, 0, false),
                new RunMatch(Faction.NORTHERN_REALMS, 125, true)), 625);
        assertEquals(new Standing(160 + 125 + 625, 3, 2), ladders.of(Mode.CLASSIC));
        assertEquals(new Standing(160, 2, 1), ladders.classic(Faction.NILFGAARD));
        assertEquals(new Standing(125, 1, 1), ladders.classic(Faction.NORTHERN_REALMS));
        assertEquals(new Rating(950), ladders.rating(Mode.CLASSIC), "the Rating moved with each Match");
        assertEquals(Standing.EMPTY, Ladders.EMPTY.bookRun(Mode.MODERN, List.of(new RunMatch(Faction.NILFGAARD, 10,
                true)), 0).classic(Faction.NILFGAARD), "Modern has no faction ladders");
    }

    @Test
    void anEndedRunGoesOnTheLaddersAndAmongTheFinishedRuns() {
        // given: a Run of a won Tavern Cup and a High Stakes left in the semi-finals
        var tavern = new RunCup(Optional.of("tavern-cup"), List.of("player", "velerad", "zyvik", "otto-bamber"), 1, 625);
        var stakes = new RunCup(Optional.of("high-stakes"), List.of("vetala", "zyvik", "player", "velerad"), 3, 120);
        var run = new FinishedRun(Mode.CLASSIC, Instant.parse("2026-10-10T18:00:00Z"), List.of(tavern, stakes),
                List.of(new RunMatch(Faction.NILFGAARD, 160, true), new RunMatch(Faction.NILFGAARD, 150, true),
                        new RunMatch(Faction.NORTHERN_REALMS, 40, false)));
        assertEquals(745, run.bonus());
        assertEquals(350 + 745, run.score());
        assertEquals(2, run.wins());

        // when
        var ended = Booking.end(Record.EMPTY, run);

        // then: the ladders as bookRun's, the Run kept
        assertEquals(Ladders.EMPTY.bookRun(Mode.CLASSIC, run.matches(), run.bonus()), ended.ladders());
        assertEquals(new Standing(1095, 3, 2), ended.ladders().of(Mode.CLASSIC));
        assertEquals(List.of(run), ended.runs());
        assertTrue(ended.wonCup("tavern-cup"));
        assertFalse(ended.wonCup("high-stakes"), "third is not a win");
        assertFalse(ended.wonCup("masters"));
        assertEquals(List.of(run, run), Booking.end(ended, run).runs(), "the first first");
    }

    @Test
    void aWonCustomCupIsNoPresetsWin() {
        var custom = new RunCup(Optional.empty(), List.of("player", "velerad", "zyvik", "otto-bamber"), 1, 625);
        var run = new FinishedRun(Mode.CLASSIC, Instant.EPOCH, List.of(custom), List.of());
        assertTrue(custom.won());
        assertEquals("player", custom.winner());
        assertFalse(Record.EMPTY.withRun(run).wonCup("masters"));
    }

    @Test
    void aCupsPlaceIsAmongItsStandings() {
        var four = List.of("player", "velerad", "zyvik", "otto-bamber");
        assertThrows(IllegalArgumentException.class, () -> new RunCup(Optional.empty(), four, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RunCup(Optional.empty(), four, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> new RunCup(Optional.empty(), four, 1, -1));
    }
}
