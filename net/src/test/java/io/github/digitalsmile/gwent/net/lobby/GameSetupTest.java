package io.github.digitalsmile.gwent.net.lobby;

import io.github.digitalsmile.gwent.host.clock.TimerRules;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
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
                SeriesFormat.BO1, TimerRules.NONE, Optional.empty(), OffFaction.NONE, BracketKind.KNOCKOUT, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new GameSetup(Mode.MODERN, MultiplayerRules.OPEN, 17,
                SeriesFormat.BO1, TimerRules.NONE, Optional.empty(), OffFaction.FREE, BracketKind.KNOCKOUT, List.of()));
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
}
