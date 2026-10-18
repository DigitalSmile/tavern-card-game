package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.DANCING_STAR;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.KING_COBRA;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards with Deathblow, Duel, Grace, Exposed, Barricade, Crew, Adrenaline,
/// Bonded and Devotion (M2 batch 4).
@Tag("data")
class NorthernRealmsKeywordCardsTest {

    private static long copiesOn(GameState state, int side, Zone zone, int cardId) {
        return Arrays.stream(state.cards(side, zone)).filter(id -> state.def(id).id() == cardId).count();
    }

    @Test
    void kaedweniRevenantSpawnsACopyWhenItsOrderKills() {
        // p0: 0 revenant (melee), 1 | p1: 2 (1), 3
        var state = Given.state().melee(0, card(KAEDWENI_REVENANT)).hand(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(2, copiesOn(state, 0, Zone.MELEE, KAEDWENI_REVENANT));
    }

    @Test
    void forbiddenMagicSpawnsARevenantOnAKill() {
        var state = Given.state().hand(0, card(FORBIDDEN_MAGIC), unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(1, copiesOn(state, 0, Zone.MELEE, KAEDWENI_REVENANT)
                + copiesOn(state, 0, Zone.RANGED, KAEDWENI_REVENANT));
    }

    @Test
    void boilingOilPurifiesTheVictimsNeighbours() {
        // p0: 0 oil, 1 | p1: 2 (3) locked, 3 (5), 4 (4) poisoned, 5
        var state = Given.state().hand(0, card(BOILING_OIL), unit(1, 1)).melee(1, unit(2, 3), unit(3, 5), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.addStatus(4, Status.POISON);
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(0, 0), List.of(state.statuses(2), state.statuses(4)));
    }

    @Test
    void cintrianKnightGracesThenGainsVitalityOnAKill() {
        // p0: 0 knight (power 6 in hand), 1 | p1: 2 (2), 3
        var state = Given.state().hand(0, card(CINTRIAN_KNIGHT), unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        state.setPower(0, 6);
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0), "Grace 6 on entering");
        choose(state, 2);
        // Deathblow: Vitality (2), then the turn ends and it ticks once
        assertEquals(9, state.power(0));
        assertEquals(1, state.vitality(0));
    }

    @Test
    void seltkirkDuelsFromTheMeleeRowOnly() {
        // p0: 0 seltkirk (melee), 1 | p1: 2 (5), 3
        var state = Given.state().melee(0, card(SELTKIRK_OF_GULET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(6, state.power(0));
        var ranged = Given.state().ranged(0, card(SELTKIRK_OF_GULET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        ranged.setCharges(0, 1);
        assertFalse(canUseOrder(ranged, 0));
    }

    @Test
    void bernardLoredoDuelsARandomEnemy() {
        // p0: 0 bernard (5), 1 | p1: 2 (8), 3
        var state = Given.state().melee(0, card(BERNARD_LOREDO)).hand(0, unit(1, 1)).melee(1, unit(2, 8))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        // 5 → 3, 3 → bernard 2, 2 → 1, 1 → bernard 1, 1 → 0
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(1, state.power(0));
    }

    @Test
    void vandergriftGainsResilienceAtTwelvePower() {
        // p0: 0 vandergrift (melee), 1 | p1: 2
        var state = Given.state().melee(0, card(VANDERGRIFT)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setPower(0, 12);
        play(state, 1, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void redanianEliteResetsWhenItLosesItsArmor() {
        // p0: 0 elite, 1 | p1: 2 dancing star, 3
        var state = Given.state().hand(0, card(REDANIAN_ELITE), unit(1, 1)).hand(1, card(DANCING_STAR), unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0));
        special(state, 2);
        choose(state, 0);
        assertEquals(0, state.armor(0));
        assertEquals(1, state.power(0));
    }

    @Test
    void redanianArcherGainsAChargeAtTurnEndBehindArmor() {
        // p0: 0 archer (ranged, armor 2), 1 | p1: 2
        var state = Given.state().ranged(0, card(REDANIAN_ARCHER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(1, state.charges(0));
    }

    @Test
    void redanianKnightGrowsBehindArmorAndChargesWhenExposed() {
        // p0: 0 knight (ranged, armor 2), 1 | p1: 2 (8) melee, 3 dancing star, 4
        var state = Given.state().ranged(0, card(REDANIAN_KNIGHT)).hand(0, unit(1, 1)).melee(1, unit(2, 8))
                .hand(1, card(DANCING_STAR), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(3, state.power(0), "Barricade (Ranged)");
        special(state, 3);
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(2, state.power(0));
        assertEquals(6, state.power(2), "the highest-power enemy unit takes 2");
    }

    @Test
    void redanianKnightBoostsItsNeighboursAtEight() {
        // p0: 0 (1), 1 knight, 2 (1) melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(1, 1), card(REDANIAN_KNIGHT), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(1, 8);
        play(state, 3, Row.RANGED);
        assertEquals(List.of(2, 2), List.of(state.power(0), state.power(2)));
    }

    @Test
    void siegeTowerBoostsWithACrewAndGainsVitalityWithout() {
        // p0: 0 elite (Soldier), 1 tower, 2 elite (Soldier) melee, 3 | p1: 4
        var crewed = Given.state().melee(0, card(REDANIAN_ELITE), card(SIEGE_TOWER), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        crewed.setCharges(1, -1);
        order(crewed, 1);
        assertEquals(5, crewed.power(1));
        var alone = Given.state().melee(0, card(SIEGE_TOWER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        alone.setCharges(0, -1);
        order(alone, 0);
        assertEquals(2, alone.vitality(0));
        assertFalse(canUseOrder(alone, 0), "Cooldown: 2");
    }

    @Test
    void odrinIsAOneManCrew() {
        // p0: 0 tower, 1 odrin melee, 2 | p1: 3
        var state = Given.state().melee(0, card(SIEGE_TOWER), card(ODRIN)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(5, state.power(0));
    }

    @Test
    void reinforcedTrebuchetHitsTheRangedRowOrAnyEnemyWithACrew() {
        // p0: 0 trebuchet (ranged), 1 | p1: 2 (5) melee, 3
        var alone = Given.state().ranged(0, card(REINFORCED_TREBUCHET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(alone, 1, Row.MELEE);
        assertEquals(5, alone.power(2), "no enemy on the Ranged row");
        // p0: 0 elite, 1 trebuchet, 2 elite (ranged), 3 | p1: 4 (5) melee, 5
        var crewed = Given.state().ranged(0, card(REDANIAN_ELITE), card(REINFORCED_TREBUCHET), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(crewed, 3, Row.MELEE);
        assertEquals(4, crewed.power(4));
    }

    @Test
    void siegeLadderMovesAnAllyAndBoostsItWithACrew() {
        // p0: 0 elite, 1 ladder, 2 elite (melee), 3 | p1: 4
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(SIEGE_LADDER), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(3, state.power(0));
    }

    @Test
    void griffinWitcherStrikesAndLocksItselfWithAdrenaline() {
        // p0: 0 griffin (melee), 1 | p1: 2 (5), 3
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(2, state.power(2));
        assertTrue(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void griffinWitcherWaitsWithAFullerHand() {
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER)).hand(0, unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 6);
        assertEquals(4, state.power(6));
        play(state, 1, Row.RANGED);
        assertFalse(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void cintrianEnchantressGivesMoreVitalityWhenBonded() {
        // p0: 0 enchantress, 1 (2) melee, 2 | p1: 3
        var lone = Given.state().hand(0, card(CINTRIAN_ENCHANTRESS)).melee(0, unit(1, 2)).hand(1, unit(3, 1)).build();
        play(lone, 0, Row.RANGED);
        choose(lone, 1);
        // the turn ends after the play: one tick
        assertEquals(1, lone.vitality(1));
        // p0: 0 enchantress (hand), 1 enchantress (melee) | p1: 2
        var bonded = Given.state().hand(0, card(CINTRIAN_ENCHANTRESS)).melee(0, card(CINTRIAN_ENCHANTRESS))
                .hand(1, unit(2, 1)).build();
        play(bonded, 0, Row.RANGED);
        choose(bonded, 1);
        assertEquals(3, bonded.vitality(1));
    }

    @Test
    void kerackMarineBoostsMoreWithDevotion() {
        // p0: 0 marine (melee), 1 (1) melee, 2 | p1: 3
        var devoted = Given.state().melee(0, card(KERACK_MARINE), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        devoted.setCharges(0, 1);
        order(devoted, 0);
        choose(devoted, 1);
        assertEquals(5, devoted.power(1));
        // a Neutral card in the starting deck breaks Devotion
        var mixed = Given.state().melee(0, card(KERACK_MARINE), unit(1, 1)).hand(0, unit(2, 1)).deck(0, card(KING_COBRA))
                .hand(1, unit(4, 1)).build();
        mixed.setCharges(0, 1);
        order(mixed, 0);
        choose(mixed, 1);
        assertEquals(3, mixed.power(1));
    }
}
