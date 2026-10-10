package io.github.digitalsmile.gwent.app.tournament;

import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup.Opponents;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The setup page's Cup: a preset or the custom one (ADR 0177).
class TournamentSetupTest {

    private static final Roster ROSTER = Roster.standard();

    @Test
    void theCustomCupSetsTheLineupAndIsKeptWhileAPresetIsChosen() {
        // given: the Tavern Cup, one place
        var setup = new TournamentSetup(DeckPool.standard(), 5);
        assertEquals(Optional.of(CupPreset.TAVERN_CUP), setup.preset());
        assertEquals(1, setup.places().size());
        // when: the custom Cup is made a best of five with one Ban
        setup.edit(cup -> cup.withLength(5).withBans(1));
        // then: four places, each of another faction
        assertTrue(setup.customised());
        assertEquals(SeriesFormat.BO5, setup.format());
        assertEquals(4, setup.places().size());
        assertEquals(4, setup.places().stream().map(deck -> deck.faction()).distinct().count());
        assertEquals(setup.custom().rules(), setup.rules());
        // and a preset and back finds it as it was
        setup.choose(CupPreset.HIGH_STAKES);
        assertEquals(2, setup.places().size());
        setup.customise();
        assertEquals(CustomCup.DEFAULT.withLength(5).withBans(1), setup.custom());
        assertEquals(4, setup.places().size());
    }

    @Test
    void aCustomCupIsReadyOnlyWhenItsFieldCanBeFilled() {
        var setup = new TournamentSetup(DeckPool.standard(), 5);
        assertTrue(setup.ready(ROSTER), "a preset is always ready");
        setup.edit(cup -> cup.withOpponents(Opponents.HAND_PICKED));
        assertFalse(setup.ready(ROSTER));
        assertThrows(IllegalArgumentException.class, setup::rules);
        setup.edit(cup -> cup.withOpponents(Opponents.BY_TIER).withFaction(Optional.of(Faction.SKELLIGE)));
        assertTrue(setup.ready(ROSTER), "three Skellige Characters of T1–T2 for a field of four");
    }
}
