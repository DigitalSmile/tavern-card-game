package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.GERALT_OF_RIVIA;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralProgressCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsProgressCards.SIEGE;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 8 (Counter, Scenario, Dwimveandra).
@Tag("data")
class NeutralProgressCardsTest {

    @Test
    void alzurSpawnsARandomUnitOfTheSpellsCostThreeTimes() {
        // p0: 0 alzur (melee), 1 tremors, 2 tremors | p1: 3, 4 (20) ranged
        var state = Given.state().melee(0, card(ALZUR)).hand(0, card(STAMMELFORDS_TREMORS), card(STAMMELFORDS_TREMORS))
                .hand(1, unit(3, 1)).ranged(1, unit(4, 20)).build();
        int spawned = state.instanceCount();
        special(state, 1);
        // the first card made is Alzur's; a spawned unit's own abilities may make more (ADR 0115)
        assertEquals(Zone.MELEE, state.zoneOf(spawned));
        assertEquals(6, state.def(spawned).provision(), "the Spell's provision cost");
        assertEquals(1, state.counter(0));

        state.setCounter(0, 3);
        if (state.activePlayer() == 0) {
            apply(state, new EndTurn()); // the spawned unit may have a usable Order
        }
        play(state, 3, Row.MELEE);
        int instances = state.instanceCount();
        special(state, 2);
        // other cards may make tokens meanwhile (an Endrega Queen's Drones): none of the Spell's cost is new
        for (int id = instances; id < state.instanceCount(); id++) {
            assertNotEquals(6, state.def(id).provision(), "no Counter left: nothing spawned");
        }
    }

    @Test
    void raghNarRoogFloodsTheEnemyRowsAndProgressesWithGoldUnits() {
        // p0: 0 ragh nar roog, 1 geralt, 2 geralt | p1: 3 (12) melee, 4, 5
        var state = Given.state().hand(0, card(RAGH_NAR_ROOG), card(GERALT_OF_RIVIA), card(GERALT_OF_RIVIA))
                .melee(1, unit(3, 12)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.MELEE));
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.RANGED));
        play(state, 4, Row.MELEE);
        int before = state.power(3);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.counter(0));
        assertTrue(state.power(3) <= before - 5, "Chapter 1: damage by 5 (then Cataclysm may tick)");
    }

    @Test
    void dwimveandraTurnsAnAlliedScenarioToItsLastChapter() {
        // p0: 0 siege (melee), 1 dwimveandra | p1: 2
        var state = Given.state().melee(0, card(SIEGE)).hand(0, card(DWIMVEANDRA)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(1, state.counter(0));

        var noLocation = Given.state().hand(0, card(DWIMVEANDRA)).hand(1, unit(2, 1)).build();
        play(noLocation, 0, Row.RANGED);
        assertTrue(noLocation.pendingChoice().isEmpty(), "no allied Location: no question");
    }
}
