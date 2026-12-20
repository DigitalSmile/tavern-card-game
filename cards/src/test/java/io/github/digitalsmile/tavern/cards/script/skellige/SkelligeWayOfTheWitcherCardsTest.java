package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.WITCHER_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeWayOfTheWitcherCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Way of the Witcher set's Skellige cards (slice 3c). Ids: player 0's cards in the order added, then
/// player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class SkelligeWayOfTheWitcherCardsTest {

    @Test
    void armorUpDamagesAnEnemyAndSpawnsThreeArmoredStudentsOnTheRowFacingIt() {
        // p0: 0 armor up, 1 | p1: 2 (5) ranged, 3
        var state = Given.state().hand(0, card(ARMOR_UP), unit(1, 1)).ranged(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(3, state.power(2));
        var students = Board.row(state, 0, Row.RANGED);
        assertEquals(3, students.size(), "on the allied row opposite the target");
        for (int student : students) {
            assertEquals(WITCHER_STUDENT, state.def(student).id());
            assertEquals(1, state.power(student));
            assertEquals(1, state.armor(student));
        }
    }

    @Test
    void haernCaduchPlaysABearWitcherAndHealsItsNeighbours() {
        // p0: 0 haern caduch, 1 | p1: 2
        var state = Given.state().hand(0, card(HAERN_CADUCH), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        assertEquals(List.of(BEAR_WITCHER_ADEPT, BEAR_WITCHER, BEAR_WITCHER_MENTOR, BEAR_WITCHER_QUARTERMASTER),
                options(state));
        choose(state, BEAR_WITCHER_MENTOR);
        choose(state, Row.RANGED.ordinal());
        assertEquals(BEAR_WITCHER_MENTOR, state.def(state.cardAt(0, Zone.RANGED, 0)).id());

        // p0: 0 (5) melee, 1 haern caduch melee, 2 (5) melee, 3 | p1: 4
        var heal = Given.state().melee(0, unit(0, 5), card(HAERN_CADUCH), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        heal.setPower(0, 1);
        heal.setPower(2, 4);
        heal.setCharges(1, 1);
        order(heal, 1);
        assertEquals(List.of(3, 5), List.of(heal.power(0), heal.power(2)), "by 2, up to the base power");
    }

    @Test
    void bearWitcherWoundsItselfAndWithAdrenalineAnEnemyToo() {
        // p0: 0 bear witcher, 1..5 | p1: 6 (5) melee, 7
        var full = Given.state().hand(0, card(BEAR_WITCHER), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        play(full, 0, Row.MELEE);
        assertEquals(card(BEAR_WITCHER).power() - 3, full.power(0));
        assertTrue(full.pendingChoice().isEmpty(), "five cards in hand: no Adrenaline");

        // p0: 0 bear witcher, 1 | p1: 2 (5) melee, 3
        var adrenaline = Given.state().hand(0, card(BEAR_WITCHER), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(adrenaline, 0, Row.MELEE);
        choose(adrenaline, 2);
        assertEquals(2, adrenaline.power(2));
        assertEquals(card(BEAR_WITCHER).power() - 3, adrenaline.power(0));
    }

    @Test
    void bearWitcherMentorCountsDamagedAlliesOrWithAdrenalineAllDamagedUnits() {
        // p0: 0 (5) melee, 1 mentor, 2..5 | p1: 6 (5) melee, 7
        var full = Given.state().melee(0, unit(0, 5)).hand(0, card(BEAR_WITCHER_MENTOR), unit(2, 1), unit(3, 1),
                unit(4, 1), unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        full.setPower(0, 3);
        full.setPower(6, 3);
        play(full, 1, Row.MELEE);
        assertEquals(card(BEAR_WITCHER_MENTOR).power() + 1, full.power(1));

        // p0: 0 (5) melee, 1 mentor, 2 | p1: 3 (5) melee, 4
        var adrenaline = Given.state().melee(0, unit(0, 5)).hand(0, card(BEAR_WITCHER_MENTOR), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        adrenaline.setPower(0, 3);
        adrenaline.setPower(3, 3);
        play(adrenaline, 1, Row.MELEE);
        assertEquals(card(BEAR_WITCHER_MENTOR).power() + 2, adrenaline.power(1));
    }

    @Test
    void bearWitcherQuartermasterWoundsAnAllyForAStudentTwice() {
        // p0: 0 (5) melee, 1 quartermaster, 2 | p1: 3
        var state = Given.state().melee(0, unit(0, 5)).hand(0, card(BEAR_WITCHER_QUARTERMASTER), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(canUseOrder(state, 1), "Zeal");
        order(state, 1);
        assertEquals(List.of(0), options(state), "an allied unit, not itself");
        choose(state, 0);
        assertEquals(4, state.power(0));
        int student = state.instanceCount() - 1;
        assertEquals(WITCHER_STUDENT, state.def(student).id());
        assertEquals(Zone.MELEE, state.zoneOf(student));
        order(state, 1);
        choose(state, 0);
        assertEquals(3, state.power(0));
        assertFalse(canUseOrder(state, 1), "Charges: 2");
    }

    @Test
    void bearWitcherAdeptWoundsItselfThenHealsOrArmorsAtTurnEnd() {
        // p0: 0 adept, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(BEAR_WITCHER_ADEPT), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(card(BEAR_WITCHER_ADEPT).power() - 4 + 1, state.power(0), "damaged by 4, healed by 1");

        // p0: 0 adept melee, 1 | p1: 2
        var whole = Given.state().melee(0, card(BEAR_WITCHER_ADEPT)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(whole, 1, Row.RANGED);
        assertEquals(card(BEAR_WITCHER_ADEPT).power(), whole.power(0));
        assertEquals(1, whole.armor(0), "not damaged: 1 Armor");
    }

    @Test
    void arnaghadArmorsForDamagedUnitsAndClashesWithEnemyPlaysUnderAdrenaline() {
        // p0: 0 (5) melee, 1 arnaghad, 2 | p1: 3 (5) melee, 4
        var deploy = Given.state().melee(0, unit(0, 5)).hand(0, card(ARNAGHAD), unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        deploy.setPower(0, 4);
        deploy.setPower(3, 4);
        play(deploy, 1, Row.MELEE);
        assertEquals(card(ARNAGHAD).armor() + 2, deploy.armor(1));

        // p0: 0 arnaghad melee, 1 | p1: 2 (3), 3
        var clash = Given.state().melee(0, card(ARNAGHAD)).hand(0, unit(1, 1)).hand(1, unit(2, 3), unit(3, 1)).build();
        play(clash, 1, Row.RANGED);
        play(clash, 2, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, clash.zoneOf(2), "7 damage");
        assertEquals(card(ARNAGHAD).power() - 1, clash.power(0), "3 damage, 2 taken by armor");

        // p0: 0 arnaghad melee, 1..6 | p1: 7 (3), 8
        var calm = Given.state().melee(0, card(ARNAGHAD)).hand(0, unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1)).hand(1, unit(7, 3), unit(8, 1)).build();
        play(calm, 1, Row.RANGED);
        play(calm, 7, Row.MELEE);
        assertEquals(3, calm.power(7), "five cards in hand: no Clash");
    }

    @Test
    void direBearBlocksBoostsOnTheOppositeRowAndOnItsOwnAboveSevenPower() {
        // p0: 0 dire bear melee, 1 (5) melee, 2 mardroeme, 3 mardroeme, 4 | p1: 5 (10) melee, 6, 7
        var given = Given.state().melee(0, card(DIRE_BEAR), unit(1, 5)).hand(0, card(MARDROEME), card(MARDROEME),
                unit(4, 1)).melee(1, unit(5, 10)).hand(1, unit(6, 1), unit(7, 1));
        var berserk = given.build();
        special(berserk, 2);
        choose(berserk, 1);
        assertEquals(11, berserk.power(1), "Berserk 7: its own row is boosted");
        play(berserk, 6, Row.MELEE);
        special(berserk, 3);
        choose(berserk, 5);
        assertEquals(7, berserk.power(5), "the opposite row can't be boosted");

        var strong = given.build();
        strong.setPower(0, 8);
        special(strong, 2);
        choose(strong, 1);
        assertEquals(2, strong.power(1), "above 7 power: its own row too");
    }

    @Test
    void gerdSpawnsASirenOppositeAndWoundsTheRowOrWithAdrenalineOnlyTheSiren() {
        // p0: 0 gerd, 1..4 | p1: 5 (5) melee, 6 (5) melee, 7
        var full = Given.state().hand(0, card(GERD), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
                .melee(1, unit(5, 5), unit(6, 5)).hand(1, unit(7, 1)).build();
        play(full, 0, Row.MELEE);
        int siren = full.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, full.def(siren).id());
        assertEquals(1, full.sideOf(siren));
        assertEquals(List.of(4, 4, 1), List.of(full.power(5), full.power(6), full.power(siren)));

        // p0: 0 gerd, 1 | p1: 2 (5) melee, 3
        var adrenaline = Given.state().hand(0, card(GERD), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(adrenaline, 0, Row.MELEE);
        int wounded = adrenaline.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, adrenaline.def(wounded).id());
        assertEquals(1, adrenaline.power(wounded));
        assertEquals(5, adrenaline.power(2), "only the Siren");
    }

    @Test
    void junodOfBelhavenDestroysADamagedEnemy() {
        // p0: 0 junod, 1 | p1: 2 (5) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(JUNOD_OF_BELHAVEN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.setPower(3, 4);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }
}
