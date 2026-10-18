package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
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
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Scoia'tael cards of the "Elven Vanguard" starter deck. Ids: player 0's cards in the order
/// added, then player 1's; created cards follow. Vrihedd Dragoon stands in for "something moves a
/// unit" where a reaction to a move is under test.
@Tag("data")
class ScoiataelStarterCardsTest {

    private static int melee(int side) {
        return new RowRef(side, Row.MELEE).code();
    }

    private static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    // ---------------------------------------------------------------- leader

    @Test
    void guerillaTacticsMovesAUnitThenRewardsAnAllyOrPunishesAnEnemy() {
        // p0: 0 (3) melee, 1 | p1: 2 (5) melee, 3; leader of p0
        var given = Given.state().leader(0, card(GUERILLA_TACTICS)).melee(0, unit(0, 3)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var ally = given.build();
        ally.setCharges(ally.leaderInstance(0), 3);
        leader(ally);
        assertEquals(List.of(0, 2), options(ally), "a unit");
        choose(ally, 0);
        assertEquals(Zone.RANGED, ally.zoneOf(0));
        assertEquals(6, ally.power(0), "an ally: boosted by 3");
        assertEquals(2, ally.charges(ally.leaderInstance(0)));

        var enemy = given.build();
        enemy.setCharges(enemy.leaderInstance(0), 3);
        leader(enemy);
        choose(enemy, 2);
        assertEquals(Zone.RANGED, enemy.zoneOf(2));
        assertEquals(1, enemy.sideOf(2), "the other row of its own side");
        assertEquals(4, enemy.power(2), "an enemy: damaged by 1");
    }

    // ---------------------------------------------------------------- bronzes

    @Test
    void vriheddDragoonMovesAUnitThenBoostsAnAllyOrDamagesAnEnemy() {
        // p0: 0 dragoon, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var given = Given.state().hand(0, card(VRIHEDD_DRAGOON)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var ally = given.build();
        play(ally, 0, Row.MELEE);
        assertEquals(List.of(1, 3), options(ally), "any other unit");
        choose(ally, 1);
        assertEquals(Zone.RANGED, ally.zoneOf(1));
        assertEquals(5, ally.power(1));

        var enemy = given.build();
        play(enemy, 0, Row.MELEE);
        choose(enemy, 3);
        assertEquals(Zone.RANGED, enemy.zoneOf(3));
        assertEquals(1, enemy.sideOf(3));
        assertEquals(4, enemy.power(3));
    }

    @Test
    void vriheddBrigadeDamagesOnDeployAndARandomEnemyWheneverItMoves() {
        // p0: 0 brigade, 1 dragoon, 2 | p1: 3 (8) melee, 4
        var state = Given.state().hand(0, card(VRIHEDD_BRIGADE), card(VRIHEDD_DRAGOON), unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(6, state.power(3));
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(6, state.power(0), "boosted by the Dragoon");
        assertEquals(4, state.power(3), "the only enemy unit, damaged by 2 for the move");
    }

    @Test
    void vriheddOfficerDamagesFromMeleeBoostsFromRangedAndDoesBothWhenBonded() {
        // p0: 0 officer, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var given = Given.state().hand(0, card(VRIHEDD_OFFICER)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(3), options(melee));
        choose(melee, 3);
        assertEquals(3, melee.power(3));
        assertTrue(melee.pendingChoice().isEmpty(), "no boost from the melee row");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(1), options(ranged));
        choose(ranged, 1);
        assertEquals(5, ranged.power(1));
        assertTrue(ranged.pendingChoice().isEmpty(), "no damage from the ranged row");

        // p0: 0 officer, 1 officer melee, 2 (3) melee, 3 | p1: 4 (5) melee, 5
        var bonded = Given.state().hand(0, card(VRIHEDD_OFFICER)).melee(0, card(VRIHEDD_OFFICER), unit(2, 3))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(bonded, 0, Row.RANGED);
        assertEquals(List.of(4), options(bonded), "Bonded: the damage first");
        choose(bonded, 4);
        assertEquals(3, bonded.power(4));
        assertEquals(List.of(1, 2), options(bonded), "then the boost");
        choose(bonded, 2);
        assertEquals(5, bonded.power(2));
    }

    @Test
    void dolBlathannaBowmanDamagesByTheRowsBetweenItAndItsTarget() {
        // p0: 0 bowman, 1 | p1: 2 (5) melee, 3 (5) ranged, 4
        var given = Given.state().hand(0, card(DOL_BLATHANNA_BOWMAN), unit(1, 1))
                .melee(1, unit(2, 5)).ranged(1, unit(3, 5)).hand(1, unit(4, 1));
        record Shot(Row from, int target, int power) {
        }
        for (var shot : List.of(new Shot(Row.MELEE, 2, 5), new Shot(Row.MELEE, 3, 4),
                new Shot(Row.RANGED, 2, 4), new Shot(Row.RANGED, 3, 3))) {
            var state = given.build();
            play(state, 0, shot.from());
            choose(state, shot.target());
            assertEquals(shot.power(), state.power(shot.target()), shot.toString());
        }
    }

    @Test
    void hawkerHealerBoostsFromMeleeAndHealsFromRanged() {
        // p0: 0 healer, 1 (6, damaged to 1) melee, 2 | p1: 3
        var given = Given.state().hand(0, card(HAWKER_HEALER)).melee(0, unit(1, 6)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1));
        var melee = given.build();
        melee.setPower(1, 1);
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(1), options(melee));
        choose(melee, 1);
        assertEquals(3, melee.power(1));

        var ranged = given.build();
        ranged.setPower(1, 1);
        play(ranged, 0, Row.RANGED);
        choose(ranged, 1);
        assertEquals(5, ranged.power(1), "healed by 4");
    }

    @Test
    void dolBlathannaArcherDamagesOneFromMeleeOrTwoFromRangedAndSpawnsADeadeyeOnAKill() {
        // p0: 0 archer, 1 | p1: 2 (3) melee, 3 (5) melee, 4
        var given = Given.state().hand(0, card(DOL_BLATHANNA_ARCHER), unit(1, 1))
                .melee(1, unit(2, 3), unit(3, 5)).hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(melee));
        choose(melee, 2);
        assertEquals(Zone.GRAVEYARD, melee.zoneOf(2));
        int deadeye = melee.cardAt(0, Zone.MELEE, 1);
        assertEquals(ELVEN_DEADEYE, melee.def(deadeye).id(), "Deathblow: a Deadeye on this row");
        assertTrue(melee.hasStatus(deadeye, Status.DOOMED));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 3), options(ranged), "any unit but itself");
        choose(ranged, 3);
        choose(ranged, 2);
        assertTrue(ranged.pendingChoice().isEmpty(), "two targets");
        assertEquals(List.of(4, 2), powers(ranged, 3, 2));
        assertEquals(1, ranged.zoneSize(0, Zone.RANGED), "no kill, no Deadeye");
    }

    @Test
    void elvenWardancerHitsHarderWhenAlreadyBoosted() {
        // p0: 0 wardancer, 1 | p1: 2 (5) melee, 3
        var given = Given.state().hand(0, card(ELVEN_WARDANCER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 2);
        assertEquals(4, plain.power(2));

        var boosted = given.build();
        boosted.setPower(0, 5);
        play(boosted, 0, Row.MELEE);
        choose(boosted, 2);
        assertEquals(2, boosted.power(2), "boosted in hand: damage by 3");
    }

    @Test
    void blueMountainEliteHitsALoneEnemyFromTheRangedRow() {
        // p0: 0 elite, 1 | p1: 2 (5) melee, 3 (5) ranged, 4 (5) ranged, 5
        var given = Given.state().hand(0, card(BLUE_MOUNTAIN_ELITE), unit(1, 1))
                .melee(1, unit(2, 5)).ranged(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1));
        var alone = given.build();
        play(alone, 0, Row.RANGED);
        assertEquals(List.of(2, 3, 4), options(alone), "any enemy unit");
        choose(alone, 2);
        assertEquals(2, alone.power(2));

        var crowded = given.build();
        play(crowded, 0, Row.RANGED);
        choose(crowded, 3);
        assertEquals(5, crowded.power(3), "not alone on its row");

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void waylayDamagesAnEnemyAndSpawnsADeadeyeEvenWithoutATarget() {
        // p0: 0 waylay, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(WAYLAY), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(2, state.power(2));
        int deadeye = state.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, state.def(deadeye).id());
        assertTrue(state.zoneOf(deadeye).isRow());
        assertEquals(0, state.sideOf(deadeye), "an allied row");

        // p0: 0 waylay, 1 | p1: 2
        var empty = Given.state().hand(0, card(WAYLAY), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(empty, 0);
        assertTrue(empty.pendingChoice().isEmpty());
        int spawned = empty.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, empty.def(spawned).id(), "no enemy, still a Deadeye");
        assertTrue(empty.zoneOf(spawned).isRow());
    }

    @Test
    void dolBlathannaSentryOnMeleeDamagesEnemiesThatMove() {
        // p0: 0 sentry melee, 1 (3) melee, 2 dragoon, 3 | p1: 4 (5) melee, 5
        var given = Given.state().melee(0, card(DOL_BLATHANNA_SENTRY), unit(1, 3))
                .hand(0, card(VRIHEDD_DRAGOON), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var enemy = given.build();
        play(enemy, 2, Row.MELEE);
        choose(enemy, 4);
        assertEquals(3, enemy.power(4), "1 from the Dragoon, 1 from the Sentry");

        var ally = given.build();
        play(ally, 2, Row.MELEE);
        choose(ally, 1);
        assertEquals(5, ally.power(1), "the Dragoon's boost only");
    }

    @Test
    void dolBlathannaSentryOnRangedBoostsAlliesThatMove() {
        // p0: 0 sentry ranged, 1 (3) melee, 2 dragoon, 3 | p1: 4 (5) melee, 5
        var given = Given.state().ranged(0, card(DOL_BLATHANNA_SENTRY)).melee(0, unit(1, 3))
                .hand(0, card(VRIHEDD_DRAGOON), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var ally = given.build();
        play(ally, 2, Row.MELEE);
        choose(ally, 1);
        assertEquals(6, ally.power(1), "2 from the Dragoon, 1 from the Sentry");

        var enemy = given.build();
        play(enemy, 2, Row.MELEE);
        choose(enemy, 4);
        assertEquals(4, enemy.power(4), "the Dragoon's damage only");
    }

    @Test
    void vriheddVanguardCountsElvesInHandFromMeleeAndOnItsRowFromRanged() {
        // p0: 0 vanguard, 1 dragoon, 2 brigade, 3 | p1: 4
        var melee = Given.state().hand(0, card(VRIHEDD_VANGUARD), card(VRIHEDD_DRAGOON), card(VRIHEDD_BRIGADE), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(4, melee.power(0), "2 Elves in hand");

        // p0: 0 vanguard, 1 dragoon ranged, 2 (1) ranged, 3 | p1: 4
        var ranged = Given.state().hand(0, card(VRIHEDD_VANGUARD)).ranged(0, card(VRIHEDD_DRAGOON), unit(2, 1))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(4, ranged.power(0), "the Dragoon and itself");
    }

    // ---------------------------------------------------------------- golds

    @Test
    void malenaMovesAUnitTheTurnSheIsPlayed() {
        // p0: 0 malena, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(MALENA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(5, state.power(2), "just a move");
        assertEquals(1, state.cooldown(0));
    }

    @Test
    void ciaranLocksAUnitAndMovesIt() {
        // p0: 0 ciaran, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(CIARAN_AEP_EASNILLEN)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 3), options(state), "a unit");
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.LOCK));
        assertEquals(Zone.RANGED, state.zoneOf(3));
        assertEquals(5, state.power(3));
    }

    @Test
    void idaEmeanPurifiesFromMeleeAndGivesVitalityFromRanged() {
        // p0: 0 ida, 1 (3) melee, 2 | p1: 3 (5) melee Locked, 4
        var given = Given.state().hand(0, card(IDA_EMEAN_AEP_SIVNEY)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var melee = given.build();
        melee.addStatus(3, Status.LOCK);
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(1, 3), options(melee), "a unit");
        choose(melee, 3);
        assertFalse(melee.hasStatus(3, Status.LOCK));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(1), options(ranged), "an allied unit");
        choose(ranged, 1);
        assertEquals(4, ranged.power(1), "Vitality ticked once at the turn's end");
        assertEquals(2, ranged.vitality(1), "two turns of Vitality left");
    }

    @Test
    void milvaIsImmuneAndGrowsWheneverAnAllyMoves() {
        // p0: 0 milva, 1 (3) melee, 2 dragoon, 3 | p1: 4 (5) melee, 5
        var given = Given.state().hand(0, card(MILVA)).melee(0, unit(1, 3)).hand(0, card(VRIHEDD_DRAGOON), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var ally = given.build();
        play(ally, 0, Row.MELEE);
        assertTrue(ally.hasStatus(0, Status.IMMUNITY));
        apply(ally, new Pass());
        play(ally, 2, Row.MELEE);
        assertEquals(List.of(1, 4), options(ally), "Immunity: not a target");
        choose(ally, 1);
        assertEquals(5, ally.power(0), "an ally moved");

        var enemy = given.build();
        play(enemy, 0, Row.MELEE);
        apply(enemy, new Pass());
        play(enemy, 2, Row.MELEE);
        choose(enemy, 4);
        assertEquals(4, enemy.power(0), "an enemy moved");
    }

    @Test
    void yaevinnDamagesByTheElvesOnHisRow() {
        // p0: 0 yaevinn, 1 dragoon melee, 2 (1) melee, 3 | p1: 4 (6) melee, 5
        var state = Given.state().hand(0, card(YAEVINN)).melee(0, card(VRIHEDD_DRAGOON), unit(2, 1)).hand(0, unit(3, 1))
                .melee(1, unit(4, 6)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 4);
        assertEquals(4, state.power(4), "the Dragoon and Yaevinn himself");
    }

    @Test
    void isengrimBoostsAlliedElvesAndGrowsWithEachElfPlayed() {
        // p0: 0 isengrim, 1 dragoon melee, 2 (1) melee, 3 wardancer, 4 | p1: 5 (5) melee, 6
        var state = Given.state().hand(0, card(ISENGRIM_FAOILTIARNA)).melee(0, card(VRIHEDD_DRAGOON), unit(2, 1))
                .hand(0, card(ELVEN_WARDANCER), unit(4, 1)).melee(1, unit(5, 5)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(7, 5, 1), powers(state, 0, 1, 2), "Elves, Isengrim included");
        apply(state, new Pass());
        play(state, 3, Row.MELEE);
        choose(state, 5);
        assertEquals(8, state.power(0), "an Elf played");
    }

    @Test
    void toruvielHitsTheEndsFromMeleeEveryUnitFromRangedAndBothWithADeadeye() {
        // p0: 0 toruviel, 1 | p1: 2 (5), 3 (5), 4 (5) melee, 5
        var given = Given.state().hand(0, card(TORUVIEL), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(melee(1), new RowRef(1, Row.RANGED).code()), options(melee), "an enemy row");
        choose(melee, melee(1));
        assertEquals(List.of(3, 5, 3), powers(melee, 2, 3, 4));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, melee(1));
        assertEquals(List.of(4, 4, 4), powers(ranged, 2, 3, 4));

        // p0: 0 toruviel, 1 deadeye melee, 2 | p1: 3 (5), 4 (5), 5 (5) melee, 6
        var both = Given.state().hand(0, card(TORUVIEL)).melee(0, card(ELVEN_DEADEYE)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        play(both, 0, Row.RANGED);
        choose(both, melee(1));
        assertEquals(List.of(2, 4, 2), powers(both, 3, 4, 5), "with a Deadeye: both");
    }

    @Test
    void milaenHitsOneHardFromMeleeAndFourLightlyFromRanged() {
        // p0: 0 milaen, 1 | p1: 2 (5), 3 (5), 4 (5) melee, 5 (5), 6 (5) ranged, 7
        var given = Given.state().hand(0, card(MILAEN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5), unit(4, 5))
                .ranged(1, unit(5, 5), unit(6, 5)).hand(1, unit(7, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertEquals(1, melee.power(2));
        assertTrue(melee.pendingChoice().isEmpty());

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        for (int target : List.of(2, 3, 4, 5)) {
            choose(ranged, target);
        }
        assertTrue(ranged.pendingChoice().isEmpty(), "four targets");
        assertEquals(List.of(4, 4, 4, 4, 5), powers(ranged, 2, 3, 4, 5, 6));
    }
}
