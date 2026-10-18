package io.github.digitalsmile.gwent.cards.script.neutral;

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

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 batch 5 (existing primitives and row choices).
@Tag("data")
class NeutralStandardCardsTest {

    private static int row(int side, Row row) {
        return new RowRef(side, row).code();
    }

    private static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    @Test
    void clearSkiesBoostsAnAlliedRow() {
        // p0: 0 skies, 1 (1), 2 (2) melee | p1: 3 (1) melee, 4
        var state = Given.state().hand(0, card(CLEAR_SKIES)).melee(0, unit(1, 1), unit(2, 2)).melee(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(row(0, Row.MELEE), row(0, Row.RANGED)), options(state));
        choose(state, row(0, Row.MELEE));
        assertEquals(List.of(2, 3, 1), powers(state, 1, 2, 3));
    }

    @Test
    void adrenalineRushNeedsAnEmptyRow() {
        // p0: 0 rush, 1 rush, 2 (1) melee, 3 (1) ranged, 4 (1) ranged | p1: 5, 6
        var state = Given.state().hand(0, card(ADRENALINE_RUSH), card(ADRENALINE_RUSH)).melee(0, unit(2, 1))
                .ranged(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(9, state.power(2));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(1, state.power(3));
    }

    @Test
    void epidemicDestroysAFourProvisionUnit() {
        // TestCards units cost 4 provisions; Harness scripted units have their real cost
        var state = Given.state().hand(0, card(EPIDEMIC), unit(1, 1)).melee(1, unit(2, 9), card(LEO))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void lacerateDamagesEveryUnitOnARow() {
        var state = Given.state().hand(0, card(LACERATE), unit(1, 1)).melee(1, unit(2, 3), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(4, options(state).size());
        choose(state, row(1, Row.MELEE));
        assertEquals(1, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void rockBarrageDamagesAndMoves() {
        var state = Given.state().hand(0, card(ROCK_BARRAGE), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        assertEquals(5, state.power(2));
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void sandstormHitsBothEndsOfAnEnemyRow() {
        var state = Given.state().hand(0, card(SANDSTORM), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(row(1, Row.MELEE), row(1, Row.RANGED)), options(state));
        choose(state, row(1, Row.MELEE));
        assertEquals(List.of(2, 5, 2), powers(state, 2, 3, 4));
    }

    @Test
    void inspirationalBalladGivesVitalityPerCategory() {
        // p0: 0 ballad, 1 leo (Witcher) melee | p1: 2
        var state = Given.state().hand(0, card(INSPIRATIONAL_BALLAD)).melee(0, card(LEO)).hand(1, unit(2, 1)).build();
        special(state, 0);
        // Vitality (6), one tick at the end of the turn
        assertEquals(5, state.vitality(1));
    }

    @Test
    void caravanGuardHitsHarderOnStrongUnits() {
        var state = Given.state().hand(0, card(CARAVAN_GUARD), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(5, state.power(2));
    }

    @Test
    void yenneferDamagesFromMeleeAndBoostsFromRanged() {
        var melee = Given.state().hand(0, card(YENNEFER_OF_VENGERBERG), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 3), powers(melee, 0, 2, 3));
        var ranged = Given.state().hand(0, card(YENNEFER_OF_VENGERBERG), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 7, 7), powers(ranged, 0, 2, 3));
    }

    @Test
    void zoltanPlaysDudaAgitatorFromMelee() {
        // p0: 0 zoltan, 1 | p1: 2 (3) melee, 3
        var state = Given.state().hand(0, card(ZOLTAN_SCOUNDREL), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        int duda = state.instanceCount() - 1;
        assertEquals(DUDA_AGITATOR, state.def(duda).id());
        choose(state, row(1, Row.MELEE));
        assertEquals(2, state.power(2));
        assertEquals(Zone.BANISHED, state.zoneOf(duda), "Doomed");
    }

    @Test
    void zoltanPlaysDudaCompanionFromRanged() {
        var state = Given.state().hand(0, card(ZOLTAN_SCOUNDREL), unit(1, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, row(0, Row.RANGED));
        assertEquals(5, state.power(0));
    }

    @Test
    void caretakerPurifiesWithItsCooldownOrder() {
        var state = Given.state().hand(0, card(CARETAKER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void korathiHeatwaveBanishesAUnit() {
        var state = Given.state().hand(0, card(KORATHI_HEATWAVE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void aguaraLocksFromMeleeAndUnlocksFromRanged() {
        var melee = Given.state().hand(0, card(AGUARA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertTrue(melee.hasStatus(2, Status.LOCK));
        var ranged = Given.state().hand(0, card(AGUARA), unit(1, 1)).melee(0, unit(2, 5)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertFalse(ranged.hasStatus(2, Status.LOCK));
    }

    @Test
    void nivellenMovesAWholeEnemyRow() {
        var state = Given.state().hand(0, card(NIVELLEN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, row(1, Row.MELEE));
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(2), state.zoneOf(3)));
    }

    @Test
    void lambertSwordmasterHitsEveryEnemyCopy() {
        // p1: 2 and 3 are copies (card id 7), 4 is not
        var state = Given.state().hand(0, card(LAMBERT_SWORDMASTER), unit(1, 1))
                .melee(1, unit(7, 5), unit(7, 5), unit(8, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(3, 3, 5), powers(state, 2, 3, 4));
    }

    @Test
    void germainPiquantSurroundsHimselfWithCows() {
        var state = Given.state().hand(0, card(GERMAIN_PIQUANT), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        var row = Arrays.stream(state.cards(0, Zone.MELEE)).map(id -> state.def(id).id()).boxed().toList();
        assertEquals(List.of(COW, COW, GERMAIN_PIQUANT, COW, COW), row);
        play(state, 2, Row.MELEE);
        order(state, 0);
        assertEquals(6, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void dandelionVaingloryDestroysABeast() {
        // p1: 2 aguara (Beast), 3 (no category)
        var state = Given.state().hand(0, card(DANDELION_VAINGLORY), unit(1, 1)).melee(1, card(AGUARA), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void curseOfCorruptionDestroysTheHighestUnit() {
        var state = Given.state().hand(0, card(CURSE_OF_CORRUPTION), unit(1, 1)).melee(0, unit(2, 9))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "either side");
    }

    @Test
    void triangleBoostsAlliesAndDamagesEnemiesByProvision() {
        // p0: 0 triangle, 1 triangle, 2 (1) melee | p1: 3 (9) melee, 4, 5
        var state = Given.state().hand(0, card(TRIANGLE_WITHIN_A_TRIANGLE), card(TRIANGLE_WITHIN_A_TRIANGLE))
                .melee(0, unit(2, 1)).melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(5, state.power(2));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(5, state.power(3));
    }

    @Test
    void leoCountsAlliedWitchersHimselfIncluded() {
        var state = Given.state().hand(0, card(LEO), unit(1, 1)).melee(0, card(LEO)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void tokensAreDoomed() {
        for (int token : List.of(COW, WITCHER_STUDENT)) {
            var state = Given.state().hand(0, card(token), unit(1, 1)).hand(1, unit(2, 1)).build();
            play(state, 0, Row.MELEE);
            assertTrue(state.hasStatus(0, Status.DOOMED));
        }
    }
}
