package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.fixture.Given;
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
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Iron Judgment set's Skellige cards (slice 3c). Ids: player 0's cards in the order added, then
/// player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class SkelligeIronJudgmentCardsTest {

    @Test
    void raidingFleetMakesAnEnemyBleedThenPlaysABronzeShipFromTheDeck() {
        // p0: 0 fleet, 1, deck 2 drakkar, 3 | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(RAIDING_FLEET), unit(1, 1)).deck(0, card(ARMORED_DRAKKAR), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 4);
        assertEquals(-4, state.vitality(4), "Bleeding (4)");
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2), "the only bronze Ship");
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void stunningBlowHitsHarderThroughArmor() {
        // p0: 0 blow, 1 | p1: 2 (10) melee, 3 (10) melee, 4
        var given = Given.state().hand(0, card(STUNNING_BLOW), unit(1, 1)).melee(1, unit(2, 10), unit(3, 10))
                .hand(1, unit(4, 1));
        var bare = given.build();
        special(bare, 0);
        choose(bare, 2);
        assertEquals(5, bare.power(2));

        var armored = given.build();
        armored.setArmor(3, 2);
        special(armored, 0);
        choose(armored, 3);
        assertEquals(0, armored.armor(3));
        assertEquals(5, armored.power(3), "7 damage, 2 taken by armor");
    }

    @Test
    void armoredDrakkarRearmsAtTurnEndAndGrowsWhenExposed() {
        // p0: 0 drakkar melee, 1 | p1: 2
        var rearm = Given.state().melee(0, card(ARMORED_DRAKKAR)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        rearm.setArmor(0, 0);
        play(rearm, 1, Row.RANGED);
        assertEquals(2, rearm.armor(0));

        // p0: 0 drakkar melee, 1, 2 | p1: 3 (5) melee, 4 (5) melee, 5 axe-wielder, 6
        var given = Given.state().melee(0, card(ARMORED_DRAKKAR)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5)).hand(1, card(TERROR_CREW_AXE_WIELDER), unit(6, 1));
        var exposed = given.build();
        play(exposed, 1, Row.RANGED);
        play(exposed, 5, Row.RANGED);
        choose(exposed, 0);
        assertEquals(0, exposed.armor(0));
        assertEquals(card(ARMORED_DRAKKAR).power() + 1, exposed.power(0), "Exposed: +1");

        var thirsty = given.build();
        thirsty.setPower(3, 4);
        thirsty.setPower(4, 4);
        play(thirsty, 1, Row.RANGED);
        play(thirsty, 5, Row.RANGED);
        choose(thirsty, 0);
        assertEquals(card(ARMORED_DRAKKAR).power() + 2, thirsty.power(0), "Bloodthirst 2: +2");
    }

    @Test
    void terrorCrewPlundererGrowsWhenItHitsAnAlly() {
        // p0: 0 (5) melee, 1 plunderer, 2 | p1: 3 (5) melee, 4
        var given = Given.state().melee(0, unit(0, 5)).hand(0, card(TERROR_CREW_PLUNDERER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var ally = given.build();
        play(ally, 1, Row.MELEE);
        assertEquals(List.of(0, 3), options(ally));
        choose(ally, 0);
        assertEquals(3, ally.power(0));
        assertEquals(card(TERROR_CREW_PLUNDERER).power() + 4, ally.power(1));

        var enemy = given.build();
        play(enemy, 1, Row.MELEE);
        choose(enemy, 3);
        assertEquals(3, enemy.power(3));
        assertEquals(card(TERROR_CREW_PLUNDERER).power(), enemy.power(1));
    }

    @Test
    void boatbuildersArmorAnAllyAndGainZealNextToAShip() {
        // p0: 0 drakkar melee, 1 boatbuilders, 2 | p1: 3
        var ship = Given.state().melee(0, card(ARMORED_DRAKKAR)).hand(0, card(BOATBUILDERS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(ship, 1, Row.MELEE);
        assertEquals(List.of(0), options(ship));
        choose(ship, 0);
        assertEquals(card(ARMORED_DRAKKAR).armor() + 2, ship.armor(0));
        assertTrue(canUseOrder(ship, 1), "a Ship: Zeal");
        order(ship, 1);
        choose(ship, 0);
        assertEquals(card(ARMORED_DRAKKAR).armor() + 3, ship.armor(0));

        // p0: 0 (5) melee, 1 boatbuilders, 2 | p1: 3
        var plain = Given.state().melee(0, unit(0, 5)).hand(0, card(BOATBUILDERS), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(plain, 1, Row.MELEE);
        choose(plain, 0);
        assertEquals(2, plain.armor(0));
        assertFalse(plain.hasStatus(1, Status.ZEAL), "no Ship: no Zeal");
    }

    @Test
    void terrorCrewAxeWielderDamagesOnDeployAndARandomEnemyWhenExposed() {
        // p0: 0 axe-wielder melee, 1 | p1: 2 (10) melee, 3 axe-wielder, 4
        var state = Given.state().melee(0, card(TERROR_CREW_AXE_WIELDER)).hand(0, unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, card(TERROR_CREW_AXE_WIELDER), unit(4, 1)).build();
        play(state, 1, Row.RANGED);
        play(state, 3, Row.RANGED);
        assertEquals(List.of(0, 1), options(state));
        choose(state, 0);
        assertEquals(0, state.armor(0), "Deploy: 2 damage");
        int axeArmor = card(TERROR_CREW_AXE_WIELDER).armor();
        assertEquals(2, (10 - state.power(2)) + (axeArmor - state.armor(3)), "Exposed: 2 to a random enemy");
    }

    @Test
    void dracoturtleArmorsUpAndTurnsLostArmorIntoPower() {
        // p0: 0 dracoturtle melee, 1 | p1: 2 blow, 3
        var state = Given.state().melee(0, card(DRACOTURTLE)).hand(0, unit(1, 1)).hand(1, card(STUNNING_BLOW), unit(3, 1))
                .build();
        int armor = card(DRACOTURTLE).armor();
        int power = card(DRACOTURTLE).power();
        play(state, 1, Row.RANGED);
        assertEquals(armor + 1, state.armor(0), "Barricade");
        special(state, 2);
        choose(state, 0);
        assertEquals(armor + 1 - 7, state.armor(0));
        assertEquals(power + 7, state.power(0), "7 Armor lost, 7 boost");
    }

    @Test
    void covenantOfSteelDefendsAndArmorsWhileBerserk() {
        // p0: 0 covenant, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(COVENANT_OF_STEEL), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        int armor = card(COVENANT_OF_STEEL).armor();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        assertEquals(armor, state.armor(0), "7 power: no Berserk");
        state.setPower(0, 6);
        play(state, 2, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(armor + 1, state.armor(0), "Berserk 6");
    }

    @Test
    void morkvargHeartOfTerrorHitsUntilTheTargetIsDamaged() {
        // p0: 0 morkvarg, 1 | p1: 2 (5) melee, 3 (5) melee, 4
        var given = Given.state().hand(0, card(MORKVARG_HEART_OF_TERROR), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1));
        var armored = given.build();
        armored.setArmor(2, 2);
        play(armored, 0, Row.MELEE);
        choose(armored, 2);
        assertEquals(0, armored.armor(2));
        assertEquals(4, armored.power(2), "two hits for the armor, one for the power");

        var boosted = given.build();
        boosted.setPower(3, 7);
        play(boosted, 0, Row.MELEE);
        choose(boosted, 3);
        assertEquals(4, boosted.power(3), "down below its base power");

        var damaged = given.build();
        damaged.setPower(2, 3);
        play(damaged, 0, Row.MELEE);
        choose(damaged, 2);
        assertEquals(2, damaged.power(2), "one hit at least");
    }

    @Test
    void terrorOfTheSeasArmorsOnPiratesAndThrowsItsArmorAtAnEnemy() {
        // p0: 0 terror melee, 1 axe-wielder, 2 | p1: 3 (10) melee, 4
        var state = Given.state().melee(0, card(TERROR_OF_THE_SEAS)).hand(0, card(TERROR_CREW_AXE_WIELDER), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        int armor = card(TERROR_OF_THE_SEAS).armor();
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(8, state.power(3));
        assertEquals(armor + 1, state.armor(0), "a Pirate played");
        order(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(0, state.armor(0));
        assertEquals(8 - (armor + 1), state.power(3));
    }
}
