package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Given/when/then per card. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NilfgaardCardsTest {

    @Test
    void peterSaarResetsAUnit() {
        var state = Given.state().hand(0, card(PETER_SAAR_GWYNLEVE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 10);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void vanhemarDestroysALockedEnemyFromTheRangedRowOnly() {
        // p0: 0 vanhemar, 1 | p1: 2 locked, 3 not, 4
        var ranged = Given.state().hand(0, card(VANHEMAR), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));

        var melee = Given.state().hand(0, card(VANHEMAR), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        melee.addStatus(2, Status.LOCK);
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
        assertEquals(Zone.MELEE, melee.zoneOf(2));
    }

    @Test
    void nilfgaardianKnightBoostsAnEnemy() {
        var state = Given.state().hand(0, card(NILFGAARDIAN_KNIGHT), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(5, state.power(2));
    }

    @Test
    void standardBearerCountsBoostedEnemies() {
        var state = Given.state().hand(0, card(STANDARD_BEARER), unit(1, 1)).melee(1, unit(2, 3), unit(3, 3), unit(4, 3))
                .hand(1, unit(5, 1)).build();
        state.setPower(2, 4);
        state.setPower(3, 9);
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0));
    }

    @Test
    void albaCavalryLocksFromTheMeleeRowOnly() {
        var state = Given.state().hand(0, card(ALBA_ARMORED_CAVALRY), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
        assertEquals(1, state.armor(0), "reference armor");

        var ranged = Given.state().hand(0, card(ALBA_ARMORED_CAVALRY), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty());
    }

    @Test
    void vincentDestroysAnEnemyWithAStatus() {
        var state = Given.state().hand(0, card(VINCENT_VAN_MOORLEHEM), unit(1, 1)).melee(1, unit(2, 9), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        state.addStatus(3, Status.SHIELD);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "destroy is not damage: the Shield does not help");
    }
}
