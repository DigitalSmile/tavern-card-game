package io.github.digitalsmile.tavern.net.lobby;

import io.github.digitalsmile.tavern.host.clock.TimerRules;
import io.github.digitalsmile.tavern.net.lobby.run.RunTerms;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Payout;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSetupTest {

    private static final SeriesFormat BO3_ONE_BAN = new SeriesFormat(3, 3, 1);

    @Test
    void aSeriesOfTwoHasTheDefaultTimers() {
        var setup = GameSetup.series(Mode.MODERN, BO3_ONE_BAN);
        assertTrue(setup.oneSeries());
        assertEquals(MultiplayerRules.OPEN, setup.rules());
        assertEquals(Optional.of(Duration.ofSeconds(90)), setup.timers().turn());
        assertEquals(Optional.of(TimerRules.MULLIGAN), setup.timers().mulligan());
        assertEquals(Optional.of(Duration.ofMinutes(5)), setup.deckTimer());
        assertEquals(OffFaction.FREE, setup.offFaction());
        assertEquals(OffFaction.NONE, GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1).offFaction());
    }

    @Test
    void theDeckRulesAreTheModesAtTheStandardAllowance() {
        var rules = RuleSet.STANDARD;
        assertEquals(OffFaction.NONE, GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1).deckRules(rules).offFaction());
        var limited = GameSetup.series(Mode.MODERN, SeriesFormat.BO1).withOffFaction(OffFaction.LIMITED).deckRules(rules);
        assertEquals(OffFaction.LIMITED, limited.offFaction());
        assertEquals(rules.baseProvisions(), limited.allowance());
    }

    @Test
    void aSetupThatCannotBeIsRefused() {
        var series = GameSetup.series(Mode.MODERN, SeriesFormat.BO1);
        assertThrows(IllegalArgumentException.class, () -> new GameSetup(Mode.CLASSIC, MultiplayerRules.RUN, 4,
                SeriesFormat.BO1, TimerRules.NONE, Optional.empty(), OffFaction.NONE, BracketKind.KNOCKOUT, List.of(),
                RunTerms.STANDARD));
        assertThrows(IllegalArgumentException.class, () -> new GameSetup(Mode.MODERN, MultiplayerRules.OPEN, 17,
                SeriesFormat.BO1, TimerRules.NONE, Optional.empty(), OffFaction.FREE, BracketKind.KNOCKOUT, List.of(),
                RunTerms.STANDARD));
        assertThrows(IllegalArgumentException.class, () -> GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1)
                .withOffFaction(OffFaction.FREE));
        assertThrows(IllegalArgumentException.class, () -> series.withDeckTimer(Optional.of(Duration.ZERO)));
    }

    @Test
    void aCupIsAKnockoutOf4To16OrALeagueOf3To8WithAPlaceForAPerson() {
        // ADR 0202
        var josta = new CharacterPick.Named("josta");
        var league = GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 3, SeriesFormat.BO1);
        assertFalse(league.oneSeries());
        assertEquals(2, league.withCharacters(List.of(josta)).places());
        assertThrows(IllegalArgumentException.class, () -> league.withCharacters(List.of(josta, josta, josta)),
                "no place left for a person");
        assertThrows(IllegalArgumentException.class, () -> GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 9,
                SeriesFormat.BO1));
        assertThrows(IllegalArgumentException.class, () -> GameSetup.cup(Mode.CLASSIC, BracketKind.KNOCKOUT, 6,
                SeriesFormat.BO1));
        assertEquals(16, GameSetup.cup(Mode.CLASSIC, BracketKind.KNOCKOUT, 16, SeriesFormat.BO1).field());
        assertThrows(IllegalArgumentException.class, () -> GameSetup.series(Mode.CLASSIC, SeriesFormat.BO1)
                .withCharacters(List.of(josta)), "a Series is between two people");
    }

    @Test
    void aRunIsAModernCupWhoseDecksStartAtAPersonsAllowance() {
        // ADR 0231
        var run = GameSetup.run(BracketKind.LEAGUE, 4, SeriesFormat.BO1);
        assertEquals(MultiplayerRules.RUN, run.rules());
        assertEquals(Mode.MODERN, run.mode());
        assertTrue(run.holdsCollections());
        assertEquals(RunTerms.STANDARD, run.terms());
        assertEquals(new StakeRules(true, Band.I, Payout.SPLIT), run.terms().stakes());
        assertEquals(RuleSet.STANDARD.baseProvisions() - 20, run.deckRules(RuleSet.STANDARD).allowance());
        assertEquals(OffFaction.FREE, run.deckRules(RuleSet.STANDARD).offFaction());
        assertFalse(GameSetup.cup(Mode.MODERN, BracketKind.LEAGUE, 4, SeriesFormat.BO1).holdsCollections());
        assertThrows(IllegalArgumentException.class, () -> GameSetup.series(Mode.MODERN, SeriesFormat.BO1)
                .withRules(MultiplayerRules.RUN), "a run is a Cup");
        assertThrows(IllegalArgumentException.class, () -> GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 4,
                SeriesFormat.BO1).withRules(MultiplayerRules.RUN), "a run is Modern");
        var off = run.withTerms(run.terms().withStakes(StakeRules.OFF));
        assertFalse(off.terms().stakes().on());
        assertEquals(run.terms().allowances(), off.terms().allowances());
    }
}
