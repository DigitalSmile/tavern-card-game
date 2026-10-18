package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.DIMERITIUM_SHACKLES;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.THIRSTY_DAME;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.MENAGERIE_KEEPER;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeCrimsonCurseCards.SIGVALD;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 8 (Counter, evolve, Scenario).
@Tag("data")
class NilfgaardProgressCardsTest {

    @Test
    void deithwenPunishesStatusesOnItsTurnUntilTheCounterRunsOut() {
        // p0: 0 deithwen (ranged), 1 shackles, 2 shackles, 3 | p1: 4 (9) melee, 5 (9) melee, 6, 7
        var state = Given.state().ranged(0, card(DEITHWEN_ARBALEST))
                .hand(0, card(DIMERITIUM_SHACKLES), card(DIMERITIUM_SHACKLES), unit(3, 1))
                .melee(1, unit(4, 9), unit(5, 9)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 1);
        choose(state, 4);
        assertEquals(5, state.power(4), "Shackles 3 and Deithwen 1");
        assertEquals(1, state.counter(0));

        state.setCounter(0, 6);
        play(state, 6, Row.RANGED);
        special(state, 2);
        choose(state, 5);
        assertEquals(6, state.power(5), "no Counter left");
    }

    @Test
    void deithwenStopsAtItsCounterOnAUnitWhoseDamageIsAStatus() {
        // p0: 0 deithwen (ranged), 1 menagerie keeper, 2 | p1: 3 sigvald (melee), 4, 5
        // Sigvald bleeds instead of taking damage, and more Bleeding is a status gained: each of
        // Deithwen's hits makes Deithwen hit again. It looped for ever while the Counter was spent after
        // the hit (ADR 0147).
        var state = Given.state().ranged(0, card(DEITHWEN_ARBALEST)).hand(0, card(MENAGERIE_KEEPER), unit(2, 1))
                .melee(1, card(SIGVALD)).hand(1, unit(4, 1), unit(5, 1)).build();
        int power = state.power(3);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(6, state.counter(0), "six hits, then no Counter left");
        assertEquals(power, state.power(3), "every hit became Bleeding");
        assertEquals(-8, state.vitality(3), "the Keeper's 2 and Deithwen's six 1s as Bleeding");
    }

    @Test
    void usurperSpawnsSpyingOperativesAndSeizesThem() {
        // p0: 0 officer, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(USURPER_OFFICER), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, new RowRef(1, Row.RANGED).code());
        int operative = state.cardAt(1, Zone.RANGED, 0);
        assertEquals(OPERATIVE, state.def(operative).id());
        assertTrue(state.hasStatus(operative, Status.SPYING));
        order(state, 0);
        assertEquals(List.of(0, Zone.RANGED), List.of(state.sideOf(operative), state.zoneOf(operative)), "Seized");
        assertFalse(state.hasStatus(operative, Status.SPYING));
        assertTrue(state.hasStatus(operative, Status.DOOMED));
    }

    @Test
    void theEmperorGrowsWithEnemySpies() {
        // p0: 0 emperor, 1 | p1: 2
        var state = Given.state().hand(0, card(USURPER_EMPEROR), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.VEIL));
        assertEquals(7, state.power(0), "two Operatives gained Spying");
        assertEquals(2, state.zoneSize(1, Zone.MELEE) + state.zoneSize(1, Zone.RANGED));
    }

    @Test
    void theUsurperEvolvesFromTheDeck() {
        var state = Given.state().deck(0, card(USURPER_OFFICER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(USURPER_GENERAL, state.def(0).id());
    }

    @Test
    void masqueradeBallProgressesWithAristocratsOnYourSide() {
        // p0: 0 ball, 1 dame, 2 | p1: 3 (9) melee, 4, 5
        var state = Given.state().hand(0, card(MASQUERADE_BALL), card(THIRSTY_DAME), unit(2, 1)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(THIRSTY_DAME, state.def(state.cardAt(0, Zone.RANGED, 1)).id(), "Prologue on this row");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(1, state.counter(0));
        choose(state, Row.MELEE.ordinal());
        int fangs = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(FANGS_OF_THE_EMPIRE, state.def(fangs).id(), "Chapter 1: Spawn and play");
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.POISON));
    }
}
