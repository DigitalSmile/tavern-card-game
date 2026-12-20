package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.collection.ModernFixtures;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Run as a value (game-flow 7.3, ADR 0168).
@Tag("data")
class RunTest {

    /// A Cup of four, the player against the top seed first.
    static final CupRules FOUR = new CupRules(4, new FieldRule.HandPicked(List.of(RunFixtures.character("velerad"),
            RunFixtures.character("zyvik"), RunFixtures.character("dodger"))), BracketKind.KNOCKOUT, SeriesFormat.BO1);

    /// `cup` played to its end, the player winning every Series and the higher seed every other.
    static Cup won(Cup cup) {
        while (!cup.over()) {
            for (var fixture : cup.bracket().pending()) {
                var winner = fixture.b().equals(Entrant.PLAYER) ? Side.B : Side.A;
                cup = cup.record(fixture, new SeriesOutcome(winner, winner == Side.A ? 1 : 0, winner == Side.B ? 1 : 0,
                        100, 100));
            }
        }
        return cup;
    }

    @Test
    void aRunEntersItsCupsOneAfterAnotherAndKeepsTheirStandingsAndBonuses() {
        // given: a Run in a Cup of four
        var run = Run.classic(7);
        long firstSeed = run.nextCupSeed();
        var cup = Cup.create(FOUR, Roster.standard(), Calibration.standard(), firstSeed);
        var lineup = Lineup.of(RunFixtures.decks().find("nr-siege").orElseThrow());
        run = run.enter(CurrentCup.entered(cup, lineup));
        var entered = run;
        assertThrows(IllegalStateException.class, () -> entered.enter(CurrentCup.entered(cup, lineup)));
        assertThrows(IllegalStateException.class, entered::finishCup, "the Cup is not over");
        // when: the player wins it with two Matches
        run = run.played(new RunMatch(Faction.NORTHERN_REALMS, 450, true))
                .played(new RunMatch(Faction.NORTHERN_REALMS, 160, true));
        run = run.withCurrent(run.current().orElseThrow().withCup(won(cup))).finishCup();
        // then: the Cup is kept with the player first, and its bonus counts
        var finished = run.finished().getFirst();
        assertEquals(Placing.WINNER, finished.placing());
        assertEquals("player", finished.standings().getFirst());
        assertTrue(finished.bonus() > 0);
        assertEquals(450 + 160 + finished.bonus(), run.score());
        assertTrue(run.current().isEmpty());
        assertNotEquals(firstSeed, run.nextCupSeed(), "the next Cup's seed comes next in the lineage");
        assertThrows(IllegalStateException.class, () -> entered.ended(Instant.EPOCH), "a Run in a Cup goes on");
        // and ended, the Record keeps it with the Cup's standings and the player's place (ADR 0173)
        var at = Instant.parse("2026-10-10T18:00:00Z");
        var ended = run.ended(at);
        assertEquals(new FinishedRun(Mode.CLASSIC, at, List.of(new RunCup(Optional.empty(), finished.standings(), 1,
                finished.bonus())), run.matches()), ended, "a custom Cup has no preset");
        assertEquals(run.score(), ended.score());
    }

    @Test
    void aPresetCupIsKeptByItsWord() {
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), 3);
        var run = Run.classic(3).enter(CurrentCup.entered(cup, Lineup.of(RunFixtures.decks().find("nr-siege")
                .orElseThrow())));
        run = run.withCurrent(run.current().orElseThrow().withCup(won(cup))).finishCup();
        var kept = run.ended(Instant.EPOCH).cups().getFirst();
        assertEquals(Optional.of("tavern-cup"), kept.preset());
        assertTrue(kept.won());
        assertEquals(8, kept.standings().size());
    }

    @Test
    void aCurrentCupKeepsALineupOfItsFormat() {
        var cup = Cup.create(FOUR, Roster.standard(), Calibration.standard(), 1);
        var two = new Lineup(List.of(RunFixtures.decks().find("nr-siege").orElseThrow(),
                RunFixtures.decks().find("ng-knights").orElseThrow()));
        assertThrows(IllegalArgumentException.class, () -> CurrentCup.entered(cup, two));
    }
    @Test
    void aModernRunHoldsItsEntrantsAndTheirAllowancesGrowAtTheCupsEnd() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var start = ModernFixtures.start(deck);
        var run = Run.modern(9, start);
        assertEquals(Mode.MODERN, run.mode());
        assertEquals(Optional.of(130), run.allowance(Entrant.PLAYER));
        assertThrows(IllegalArgumentException.class, () -> new Run(9, Mode.MODERN, List.of(), Optional.empty(),
                List.of()), "a Modern Run holds its entrants");
        assertThrows(IllegalArgumentException.class, () -> Run.classic(9).withHoldings(start));
        assertThrows(IllegalArgumentException.class, () -> Run.modern(9, new Holdings(ModernFixtures.ALLOWANCE,
                Map.of())), "the player holds their Collection");
        assertEquals(Optional.empty(), Run.classic(9).allowance(Entrant.PLAYER));
        var cup = Cup.create(FOUR, Roster.standard(), Calibration.standard(), 1);
        var holdings = start.entered(cup.characters(), character -> CardCollection.character(character.deck().list(),
                List.of()));
        run = run.withHoldings(holdings).enter(CurrentCup.entered(cup, Lineup.of(deck), OffFaction.FREE));
        assertEquals(OffFaction.FREE, run.current().orElseThrow().offFaction());
        var played = won(cup);
        run = run.withCurrent(run.current().orElseThrow().withCup(played));
        assertEquals(Optional.of(130), run.allowance(Entrant.PLAYER), "the Series' gains come with their ends");
        run = run.finishCup();
        assertEquals(134, run.holdings().orElseThrow().player().allowance(), "the Cup won, at its end");
        assertEquals(Optional.of(134), run.allowance(Entrant.PLAYER));
        assertEquals(Mode.MODERN, run.ended(Instant.EPOCH).mode());
    }
}
