package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.SAVAGE_BEAR;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige base set's bronze units beyond the starter deck.
/// Ids: player 0's cards in the order added, then player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeBaseSetBronzesTest {

    @Test
    void brokvarHunterShootsFromTheRangedRowAndBeastsShortenTheCooldown() {
        // p0: 0 hunter ranged, 1 bear | p1: 2 (5) melee, 3, 4
        var state = Given.state().ranged(0, card(BROKVAR_HUNTER)).hand(0, card(SAVAGE_BEAR)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(4, state.power(2));
        assertEquals(2, state.cooldown(0));
        play(state, 1, Row.MELEE);
        assertEquals(1, state.cooldown(0), "a Beast played: Cooldown reduced by 1");

        // p0: 0 hunter melee, 1 | p1: 2
        var melee = Given.state().melee(0, card(BROKVAR_HUNTER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        melee.setCharges(0, -1);
        assertFalse(canUseOrder(melee, 0), "Order (Ranged)");
    }

    @Test
    void dimunPirateCaptainGainsZealAtBloodthirstTwo() {
        // p0: 0 captain, 1 | p1: 2 (5), 3 (5) melee, 4
        var given = Given.state().hand(0, card(DIMUN_PIRATE_CAPTAIN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        assertFalse(plain.hasStatus(0, Status.ZEAL));
        assertFalse(canUseOrder(plain, 0), "no Zeal: not this turn");
        assertEquals(3, plain.charges(0));

        var bloodthirst = given.build();
        bloodthirst.setPower(2, 4);
        bloodthirst.setPower(3, 4);
        play(bloodthirst, 0, Row.MELEE);
        assertTrue(bloodthirst.hasStatus(0, Status.ZEAL));
        order(bloodthirst, 0);
        choose(bloodthirst, 2);
        assertEquals(3, bloodthirst.power(2));
        assertEquals(2, bloodthirst.charges(0));
    }

    @Test
    void heymaeySkaldDrawsThenDiscardsOnTheRangedRow() {
        // p0: 0 skald, 1, deck 2 | p1: 3
        var given = Given.state().hand(0, card(HEYMAEY_SKALD), unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 2), options(state), "the drawn card is in the hand");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
        assertEquals(Zone.DECK, melee.zoneOf(2), "Deploy (Ranged) only");
    }

    @Test
    void dimunLightLongshipHurtsItselfAndAnEnemyFromTheRangedRow() {
        // p0: 0 longship ranged, 1 | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, card(DIMUN_LIGHT_LONGSHIP)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(4, state.power(0));
        assertEquals(4, state.power(2));
        assertEquals(1, state.cooldown(0));
    }

    @Test
    void anCraiteBlacksmithBoostsWithAChargePerWarriorPlayed() {
        // p0: 0 blacksmith melee, 1 (5) melee, 2 warrior | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(AN_CRAITE_BLACKSMITH), unit(1, 5)).hand(0, card(AN_CRAITE_WARRIOR))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertEquals(0, state.charges(0));
        play(state, 2, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.charges(0), "a Warrior played: 1 Charge");
    }

    @Test
    void tuirseachSkirmisherComesBackToTheMeleeRowWhenDiscarded() {
        // p0: 0 skirmisher, 1 kambi | p1: 2, 3
        var state = Given.state().hand(0, card(TUIRSEACH_SKIRMISHER), card(KAMBI)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(Zone.MELEE, state.zoneOf(0), "discarded by Kambi, summoned from the graveyard");
        assertEquals(3, state.power(0));
    }

    @Test
    void anCraiteArmorsmithBoostsByHalfTheHighestArmorInHand() {
        // p0: 0 armorsmith, 1, 2, 3 (5) melee | p1: 4
        var given = Given.state().hand(0, card(AN_CRAITE_ARMORSMITH), unit(1, 1), unit(2, 1)).melee(0, unit(3, 5))
                .hand(1, unit(4, 1));
        var state = given.build();
        state.setArmor(1, 5);
        state.setArmor(2, 3);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(7, state.power(3), "5 Armor: 2 boosts");

        var bare = given.build();
        play(bare, 0, Row.MELEE);
        assertTrue(bare.pendingChoice().isEmpty(), "no armor in hand: nothing");
    }

    @Test
    void heymaeyHerbalistHealsAndBoostsByThreeOnTheRangedRow() {
        // p0: 0 herbalist, 1, 2 (8) melee | p1: 3
        var given = Given.state().hand(0, card(HEYMAEY_HERBALIST), unit(1, 1)).melee(0, unit(2, 8)).hand(1, unit(3, 1));
        var state = given.build();
        state.setPower(2, 4);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(10, state.power(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void dimunWarshipFiresPerPirateAndSummonsTheBiggestBronzePirateWhenItSinks() {
        // p0: 0 warship melee, 1 pirate, graveyard 2 pirate (8), 3 smuggler (3) | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(DIMUN_WARSHIP)).hand(0, card(DIMUN_PIRATE))
                .graveyard(0, card(DIMUN_PIRATE), card(DIMUN_SMUGGLER)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(4), "a random enemy unit takes 1");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "the 1-power warship sinks");
        assertEquals(Zone.MELEE, state.zoneOf(2), "Deathwish: the highest-power bronze Pirate");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void tuirseachBearmasterCountsUniqueBeastsAndSpendsTheBoostOnEnemies() {
        // p0: 0 bearmaster, 1, 2 bear, 3 bear, 4 raging bear melee | p1: 5
        var state = Given.state().hand(0, card(TUIRSEACH_BEARMASTER), unit(1, 1))
                .melee(0, card(SAVAGE_BEAR), card(SAVAGE_BEAR), card(RAGING_BEAR)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0), "two unique Beasts");

        // p0: 0 bearmaster melee, 1 | p1: 2 (5), 3 (5), 4 (5) melee, 5
        var order = Given.state().melee(0, card(TUIRSEACH_BEARMASTER)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        order.setPower(0, 6);
        order.setCharges(0, 1);
        order(order, 0);
        assertEquals(4, order.power(0), "damaged by own boost");
        choose(order, 2);
        choose(order, 4);
        assertTrue(order.pendingChoice().isEmpty(), "that many enemy units");
        assertEquals(List.of(4, 5, 4), List.of(order.power(2), order.power(3), order.power(4)));
    }

    @Test
    void dimunCorsairTakesUpToTwoArmorFromAnAllyAndShipsShortenTheCooldown() {
        // p0: 0 corsair melee, 1 (5) melee, 2 harpooner | p1: 3 (5) melee, 4
        var given = Given.state().melee(0, card(DIMUN_CORSAIR), unit(1, 5)).hand(0, card(WHALE_HARPOONER))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        state.setArmor(1, 3);
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "allies with armor");
        choose(state, 1);
        assertEquals(1, state.armor(1));
        assertEquals(6, state.power(0));
        assertEquals(2, state.cooldown(0));
        play(state, 2, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.cooldown(0), "a Ship played: Cooldown decreased by 1");

        var thin = given.build();
        thin.setArmor(1, 1);
        thin.setCharges(0, -1);
        order(thin, 0);
        choose(thin, 1);
        assertEquals(0, thin.armor(1));
        assertEquals(5, thin.power(0), "only 1 Armor to take");
    }

    @Test
    void whaleHarpoonerMovesAnEnemyAndHitsItByItsNewRowsSize() {
        // p0: 0 harpooner, 1 | p1: 2 (5) melee, 3 (5), 4 (5) ranged, 5
        var state = Given.state().hand(0, card(WHALE_HARPOONER), unit(1, 1)).melee(1, unit(2, 5))
                .ranged(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(2, state.power(2), "three units on the ranged row");
    }

    @ParameterizedTest
    @CsvSource({"MELEE, 7, three damage on the only enemy", "RANGED, 10, Deploy (Melee) only"})
    void anCraiteMarauderSplitsThreeDamageOnTheMeleeRow(Row row, int power, String why) {
        // p0: 0 marauder, 1 | p1: 2 (10) melee, 3
        var state = Given.state().hand(0, card(AN_CRAITE_MARAUDER), unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1))
                .build();
        play(state, 0, row);
        assertEquals(power, state.power(2), why);
    }

    @Test
    void dimunPirateMillsTheTopCardUnlessAShipIsAround() {
        // p0: 0 pirate, 1, deck 2, 3 (top) | p1: 4
        var state = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(Zone.DECK, state.zoneOf(2));

        // p0: 0 pirate, 1, 2 harpooner melee, deck 3, 4 (top) | p1: 5
        var ship = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).melee(0, card(WHALE_HARPOONER))
                .deck(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(ship, 0, Row.MELEE);
        assertEquals(Zone.DECK, ship.zoneOf(4), "a Ship cancels the ability");
    }

    @Test
    void drummondQueensguardCopiesHerselfAtBerserkThree() {
        // p0: 0 queensguard melee, 1 | p1: 2; the copy follows the leaders
        var state = Given.state().melee(0, card(DRUMMOND_QUEENSGUARD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "5 is above Berserk 3");
        state.setPower(0, 3);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        int copy = state.instanceCount() - 1;
        assertEquals(DRUMMOND_QUEENSGUARD, state.def(copy).id());
        assertEquals(Zone.MELEE, state.zoneOf(copy));
        assertEquals(5, state.power(copy), "a base copy");
    }

    @Test
    void anCraiteLongshipPunishesEnemyPlaysWhileOnTheMeleeRow() {
        // p0: 0 longship melee, 1 | p1: 2 (5); player 1 to act
        var melee = Given.state().melee(0, card(AN_CRAITE_LONGSHIP)).hand(0, unit(1, 1)).hand(1, unit(2, 5)).turnOf(1).build();
        play(melee, 2, Row.MELEE);
        assertEquals(4, melee.power(2));

        var ranged = Given.state().ranged(0, card(AN_CRAITE_LONGSHIP)).hand(0, unit(1, 1)).hand(1, unit(2, 5)).turnOf(1).build();
        play(ranged, 2, Row.MELEE);
        assertEquals(5, ranged.power(2), "Melee: only");
    }

    @Test
    void drummondShieldmaidenCallsHerDeckCopiesWhenHurt() {
        // p0: 0 shieldmaiden melee, 1 slash, deck 2 shieldmaiden, 3, 4 shieldmaiden | p1: 5
        var state = Given.state().melee(0, card(DRUMMOND_SHIELDMAIDEN)).hand(0, card(GUTTING_SLASH))
                .deck(0, card(DRUMMOND_SHIELDMAIDEN), unit(3, 1), card(DRUMMOND_SHIELDMAIDEN)).hand(1, unit(5, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(1, state.power(0));
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(Zone.MELEE, state.zoneOf(4));
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void ragingBearMaulsAnAlly() {
        // p0: 0 bear, 1, 2 (5) melee | p1: 3
        var state = Given.state().hand(0, card(RAGING_BEAR), unit(1, 1)).melee(0, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void dimunSmugglerDoublesNextToAShipAndStabsWithZeal() {
        // p0: 0 smuggler, 1, 2 harpooner melee | p1: 3 (5) melee, 4; the copy follows the leaders
        var given = Given.state().hand(0, card(DIMUN_SMUGGLER), unit(1, 1)).melee(0, card(WHALE_HARPOONER))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        int before = state.instanceCount();
        play(state, 0, Row.MELEE);
        assertEquals(before + 1, state.instanceCount(), "next to a Ship: a base copy");
        assertEquals(DIMUN_SMUGGLER, state.def(before).id());
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));

        var apart = given.build();
        play(apart, 0, Row.RANGED);
        assertEquals(before, apart.instanceCount(), "not next to a Ship");
    }
}
