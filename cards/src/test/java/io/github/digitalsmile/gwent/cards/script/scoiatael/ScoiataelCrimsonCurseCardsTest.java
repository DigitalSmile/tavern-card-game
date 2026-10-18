package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCrimsonCurseCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DANA_MEADBH;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TREANT_MANTIS_STRIKE;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Crimson Curse set (ADR 0112). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class ScoiataelCrimsonCurseCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();
    private static final int OWN_RANGED = new RowRef(0, Row.RANGED).code();

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    @Test
    void callOfHarmonySpawnsAndPlaysDanaMeadbhWhoIsDoomedAndHasHarmony() {
        // p0: 0 guard | p1: 1, 2; 3 Dana
        var state = Given.state().leader(0, card(CALL_OF_HARMONY)).hand(0, card(MAHAKAM_GUARD))
                .hand(1, unit(1, 1), unit(2, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        assertEquals(List.of(OWN_MELEE, OWN_RANGED), options(state), "Dana's row");
        choose(state, OWN_RANGED);
        int dana = state.instanceCount() - 1;
        assertEquals(DANA_MEADBH, state.def(dana).id());
        assertEquals(Zone.RANGED, state.zoneOf(dana));
        assertTrue(state.hasStatus(dana, Status.DOOMED));
        assertEquals(0, state.charges(state.leaderInstance(0)));
        play(state, 0, Row.MELEE);
        assertEquals(card(DANA_MEADBH).power() + 1, state.power(dana), "Harmony: the first Dwarf");
    }

    @Test
    void fauvePlaysANatureCardFromTheDeck() {
        // p0: 0 fauve, deck 1 (5), 2 caress | p1: 3
        var state = Given.state().hand(0, card(FAUVE)).deck(0, unit(1, 5), card(DRYADS_CARESS))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "the Nature card only");
        choose(state, 2);
        assertEquals(List.of(0), options(state), "the Caress's target: Fauve");
        choose(state, 0);
        assertEquals(card(FAUVE).power() + 3 + 1, state.power(0), "boosted by 3, then a Vitality tick");
        assertEquals(2, state.vitality(0), "Fauve is a Dryad: Vitality (3)");
    }

    @Test
    void theGreatOakDamagesByTheCardsToItsLeftAndBoostsByThoseToItsRight() {
        // p0: 0 (1), 1 (1), 2 (1) melee, 3 oak | p1: 4 (10) melee, 5
        var state = Given.state().melee(0, unit(0, 1), unit(1, 1), unit(2, 1)).hand(0, card(THE_GREAT_OAK))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(3, Row.MELEE, 2));
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(8, state.power(4), "two cards to the left");
        assertEquals(card(THE_GREAT_OAK).power() + 1, state.power(3), "one card to the right");
    }

    @Test
    void theGreatOakAtTheLeftEndOnlyBoosts() {
        // p0: 0 (1) melee, 1 oak | p1: 2 (10) melee, 3
        var state = Given.state().melee(0, unit(0, 1)).hand(0, card(THE_GREAT_OAK)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertTrue(state.pendingChoice().isEmpty(), "nothing to the left: no damage to deal");
        assertEquals(10, state.power(2));
        assertEquals(card(THE_GREAT_OAK).power() + 1, state.power(1));
    }

    @Test
    void weepingWillowPoisonsFromTheRangedRowAndCountsCategoriesFromTheMeleeRow() {
        // p0: 0 willow | p1: 1 (5) melee, 2
        var ranged = Given.state().hand(0, card(WEEPING_WILLOW)).melee(1, unit(1, 5)).hand(1, unit(2, 1)).build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 1);
        assertTrue(ranged.hasStatus(1, Status.POISON));
        assertFalse(canUseOrder(ranged, 0), "Order (Melee)");

        // p0: 0 willow, 1 fledgling, 2 guard, 3 (1) melee, 4 | p1: 5
        var melee = Given.state().melee(0, card(WEEPING_WILLOW), card(DRYAD_FLEDGLING), card(MAHAKAM_GUARD), unit(3, 1))
                .hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        melee.setCharges(0, 1);
        assertTrue(canUseOrder(melee, 0));
        order(melee, 0);
        assertEquals(card(WEEPING_WILLOW).power() + 3, melee.power(0), "Treant, Dryad and Dwarf");
        assertFalse(canUseOrder(melee, 0), "once");
    }

    @Test
    void waterOfBrokilonSpawnsTwoFledglingsOnAnAlliedRow() {
        // p0: 0 water | p1: 1; the Fledglings are the last two instances
        var state = Given.state().hand(0, card(WATER_OF_BROKILON)).hand(1, unit(1, 1)).build();
        special(state, 0);
        assertEquals(List.of(OWN_MELEE, OWN_RANGED), options(state));
        choose(state, OWN_RANGED);
        var fledglings = row(state, 0, Row.RANGED);
        assertEquals(List.of(state.instanceCount() - 2, state.instanceCount() - 1), fledglings);
        assertEquals(List.of(DRYAD_FLEDGLING, DRYAD_FLEDGLING),
                fledglings.stream().map(id -> state.def(id).id()).toList());
    }

    @Test
    void sirssaBoostsARandomHandUnitWhenTheEnemySurvives() {
        // p0: 0 sirssa, 1 (1) | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(SIRSSA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(2));
        assertEquals(3, state.power(1), "the only unit in hand");
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void sirssasDeathblowBoostsAChosenHandUnitInstead() {
        // p0: 0 sirssa, 1 (1), 2 (1) | p1: 3 (2) melee, 4
        var state = Given.state().hand(0, card(SIRSSA), unit(1, 1), unit(2, 1)).melee(1, unit(3, 2))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(List.of(1, 2), options(state), "a unit in hand");
        choose(state, 2);
        assertEquals(List.of(1, 3), List.of(state.power(1), state.power(2)), "the chosen one only");
        assertEquals(0, state.counter(0));
    }

    @Test
    void treantBoarGainsZealWithADryadAndAlternatesItsRows() {
        // p0: 0 boar, 1 (1), 2 fledgling melee | p1: 3 (5) melee, 4, 5
        var state = Given.state().hand(0, card(TREANT_BOAR), unit(2, 1)).melee(0, card(DRYAD_FLEDGLING))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        state.setPower(0, 2);
        order(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(card(TREANT_BOAR).power(), state.power(0), "healed");
        assertFalse(canUseOrder(state, 0), "Cooldown: 1");
        play(state, 4, Row.MELEE);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(List.of(3, 4), options(state));
        choose(state, 3);
        assertEquals(3, state.power(3));
    }

    @Test
    void treantBoarHasNoZealWithoutADryad() {
        // p0: 0 boar, 1 | p1: 2
        var state = Given.state().hand(0, card(TREANT_BOAR), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertFalse(state.hasStatus(0, Status.ZEAL));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void dryadGrovekeeperGainsVitalityAndMoreWhenBonded() {
        // p0: 0 grovekeeper, 1 grovekeeper, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(DRYAD_GROVEKEEPER), card(DRYAD_GROVEKEEPER), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.vitality(0), "Vitality (2), one tick at the end of the turn");
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(3, state.vitality(1), "Bonded: Vitality (4)");
    }

    @Test
    void treantMantisStalkPoisonsTheNextEnemyUnitAndBecomesTheStrike() {
        // p0: 0 stalk, 1 | p1: 2 (5), 3
        var state = Given.state().hand(0, card(TREANT_MANTIS_STALK), unit(1, 1)).hand(1, unit(2, 5), unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertTrue(state.faceDown(0));
        play(state, 2, Row.MELEE);
        assertTrue(state.hasStatus(2, Status.POISON));
        assertFalse(state.faceDown(0));
        assertEquals(TREANT_MANTIS_STRIKE, state.def(0).id());
        assertEquals(card(TREANT_MANTIS_STRIKE).power(), state.power(0));
    }

    @Test
    void treantMantisStalksSpringTransformsIt() {
        // p0: 0 stalk, 1 | p1: 2
        var state = Given.state().hand(0, card(TREANT_MANTIS_STALK), unit(1, 1)).hand(1, unit(2, 5)).build();
        play(state, 0, Row.MELEE);
        apply(state, new Pass());
        assertTrue(state.faceDown(0), "the opponent passed without playing a unit");
        order(state, 0);
        assertEquals(TREANT_MANTIS_STRIKE, state.def(0).id());
        assertFalse(state.faceDown(0));
    }

    @Test
    void forestWhispererPoisonsFromMeleeAndGivesVitalityFromRanged() {
        // p0: 0 whisperer | p1: 1 (5) melee, 2
        var melee = Given.state().hand(0, card(FOREST_WHISPERER)).melee(1, unit(1, 5)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 1);
        assertTrue(melee.hasStatus(1, Status.POISON));
        assertFalse(canUseOrder(melee, 0), "Order (Ranged)");

        // p0: 0 whisperer ranged, 1 (3) melee, 2 | p1: 3
        var ranged = Given.state().ranged(0, card(FOREST_WHISPERER)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        ranged.setCharges(0, 1);
        order(ranged, 0);
        assertEquals(List.of(1), options(ranged), "an allied unit");
        choose(ranged, 1);
        assertEquals(3, ranged.vitality(1));
    }

    @Test
    void dryadRangerDamagesFromMeleeAndPoisonsFromRanged() {
        // p0: 0 ranger, 1 ranger | p1: 2 (5) melee, 3, 4
        var state = Given.state().hand(0, card(DRYAD_RANGER), card(DRYAD_RANGER)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(2));
        play(state, 3, Row.RANGED);
        play(state, 1, Row.RANGED);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
    }

    @Test
    void dryadMatronMovesToTheRightEndAndBoostsTheUnitToItsLeft() {
        // p0: 0 matron, 1 (1), 2 (1) melee, 3 (1) | p1: 4
        var state = Given.state().melee(0, card(DRYAD_MATRON), unit(1, 1), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(List.of(1, 2, 3, 0), row(state, 0, Row.MELEE), "the turn ended");
        assertEquals(List.of(1, 1, 2), List.of(state.power(1), state.power(2), state.power(3)));
        assertEquals(card(DRYAD_MATRON).power(), state.power(0));
    }

    @Test
    void dryadMatronAlreadyOnTheRightBoostsItsLeftNeighbour() {
        // p0: 0 (1), 1 matron melee, 2 (1) | p1: 3
        var state = Given.state().melee(0, unit(0, 1), card(DRYAD_MATRON)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(List.of(0, 1), row(state, 0, Row.MELEE));
        assertEquals(2, state.power(0));
    }

    @Test
    void dryadFledglingHasHarmony() {
        // p0: 0 fledgling melee, 1 guard, 2 guard | p1: 3, 4
        var state = Given.state().melee(0, card(DRYAD_FLEDGLING)).hand(0, card(MAHAKAM_GUARD), card(MAHAKAM_GUARD))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(card(DRYAD_FLEDGLING).power() + 1, state.power(0), "the first Dwarf");
        play(state, 3, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(card(DRYAD_FLEDGLING).power() + 1, state.power(0), "a second Dwarf");
    }
}
