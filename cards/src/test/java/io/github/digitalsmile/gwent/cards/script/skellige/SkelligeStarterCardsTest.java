package io.github.digitalsmile.gwent.cards.script.skellige;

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
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.EXPERIMENTAL_REMEDY;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Skellige cards of the "Raiders of An Craite" starter deck. Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class SkelligeStarterCardsTest {

    // ---------------------------------------------------------------- leader

    @Test
    void recklessFlurrySplitsFourDamageIgnoringArmor() {
        // p0: 0 | p1: 1 (20, armor 3) melee, 2; leader instance 3
        var state = Given.state().leader(0, card(RECKLESS_FLURRY)).hand(0, unit(0, 1)).melee(1, unit(1, 20))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        state.setArmor(1, 3);
        leader(state);
        assertEquals(16, state.power(1));
        assertEquals(3, state.armor(1), "ignoring their Armor");
        assertEquals(1, state.charges(leader));
    }

    // ---------------------------------------------------------------- bronzes

    @Test
    void warcrierBoostsAtTurnEndWhileAnEnemyIsDamaged() {
        // p0: 0 warcrier melee, 1 | p1: 2 (5) melee, 3
        var given = Given.state().melee(0, card(AN_CRAITE_WARCRIER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1));
        var damaged = given.build();
        damaged.setPower(2, 4);
        apply(damaged, new Pass());
        assertEquals(5, damaged.power(0), "Bloodthirst 1");

        var whole = given.build();
        apply(whole, new Pass());
        assertEquals(4, whole.power(0));
    }

    @Test
    void spearmaidenWoundsAnEnemyAndHerself() {
        // p0: 0 spearmaiden, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(HEYMAEY_SPEARMAIDEN), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(2));
        assertEquals(5, state.power(0), "then damage self by 2");
    }

    @Test
    void axemanHitsByTheDamageAlreadyTakenOnTheMeleeRow() {
        // p0: 0 axeman, 1 | p1: 2 (8) melee, 3 (8) melee, 4
        var given = Given.state().hand(0, card(TUIRSEACH_AXEMAN), unit(1, 1)).melee(1, unit(2, 8), unit(3, 8))
                .hand(1, unit(4, 1));
        var state = given.build();
        state.setPower(2, 5);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "a unit");
        choose(state, 2);
        assertEquals(2, state.power(2), "damaged by 3 already");

        var whole = given.build();
        play(whole, 0, Row.MELEE);
        choose(whole, 3);
        assertEquals(8, whole.power(3), "not damaged: nothing");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void brokvarArcherHitsByTheNumberOfDamagedEnemiesOnTheRangedRow() {
        // p0: 0 archer, 1 | p1: 2 (5), 3 (5), 4 (5) melee, 5
        var given = Given.state().hand(0, card(BROKVAR_ARCHER), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1));
        var state = given.build();
        state.setPower(2, 4);
        state.setPower(3, 4);
        play(state, 0, Row.RANGED);
        choose(state, 4);
        assertEquals(3, state.power(4), "two damaged enemies");

        var melee = given.build();
        melee.setPower(2, 4);
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");

        var whole = given.build();
        play(whole, 0, Row.RANGED);
        assertTrue(whole.pendingChoice().isEmpty(), "no damaged enemy: nothing to deal");
    }

    @Test
    void veteranWoundsHimselfAndHealsAtBerserkThree() {
        // p0: 0 veteran, 1 | p1: 2
        var played = Given.state().hand(0, card(TUIRSEACH_VETERAN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(played, 0, Row.MELEE);
        assertEquals(5, played.power(0), "Deploy: damage self by 3; 5 is above Berserk 3");

        // p0: 0 veteran melee, 1 gutting slash | p1: 2 (5) melee, 3
        var given = Given.state().melee(0, card(TUIRSEACH_VETERAN)).hand(0, card(GUTTING_SLASH)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1));
        var berserk = given.build();
        berserk.setPower(0, 5);
        special(berserk, 1);
        choose(berserk, 0);
        assertEquals(8, berserk.power(0), "damaged to 1: Berserk 3 heals him");

        var above = given.build();
        special(above, 1);
        choose(above, 0);
        assertEquals(4, above.power(0), "damaged to 4: no Berserk");
    }

    @Test
    void protectorBoostsWhenANeighbourTakesDamage() {
        // p0: 0 (5) melee, 1 protector melee, 2 (5) ranged, 3 gutting slash | p1: 4
        var given = Given.state().melee(0, unit(0, 5), card(HEYMAEY_PROTECTOR)).ranged(0, unit(2, 5))
                .hand(0, card(GUTTING_SLASH)).hand(1, unit(4, 1));
        var adjacent = given.build();
        special(adjacent, 3);
        choose(adjacent, 0);
        assertEquals(1, adjacent.power(0));
        assertEquals(6, adjacent.power(1), "an adjacent unit took damage");

        var apart = given.build();
        special(apart, 3);
        choose(apart, 2);
        assertEquals(5, apart.power(1), "not adjacent");
    }

    @Test
    void savageBearGainsAChargePerBearInTheGraveyardAndBleedsWithZeal() {
        // p0: 0 bear, 1, graveyard 2 bear, 3 bear | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(SAVAGE_BEAR), unit(1, 1)).graveyard(0, card(SAVAGE_BEAR), card(SAVAGE_BEAR))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(3, state.charges(0), "1 plus one per Savage Bear in the graveyard");
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        choose(state, 4);
        assertEquals(-2, state.vitality(4), "Bleeding (2)");
        assertEquals(2, state.charges(0));

        // p0: 0 bear, 1 | p1: 2
        var alone = Given.state().hand(0, card(SAVAGE_BEAR), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(1, alone.charges(0));
    }

    @Test
    void anCraiteWarriorBleedsFromTheHandAndDamagesFromTheGraveyard() {
        // p0: 0 warrior, 1 | p1: 2 (5) melee, 3
        var hand = Given.state().hand(0, card(AN_CRAITE_WARRIOR), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(hand, 0, Row.MELEE);
        choose(hand, 2);
        assertEquals(-3, hand.vitality(2), "Bleeding (3)");
        assertEquals(5, hand.power(2));

        // p0: 0 (5) melee, 1, graveyard 2 warrior | p1: 3 remedy, 4; player 1 to act
        var graveyard = Given.state().melee(0, unit(0, 5)).hand(0, unit(1, 1)).graveyard(0, card(AN_CRAITE_WARRIOR))
                .hand(1, card(EXPERIMENTAL_REMEDY), unit(4, 1)).turnOf(1).build();
        special(graveyard, 3);
        assertEquals(List.of(2), options(graveyard), "the opponent plays it from the graveyard");
        choose(graveyard, 2);
        choose(graveyard, Row.MELEE.ordinal());
        assertEquals(1, graveyard.sideOf(2));
        choose(graveyard, 0);
        assertEquals(2, graveyard.power(0), "damaged by 3 instead");
        assertEquals(0, graveyard.vitality(0));
    }

    @Test
    void guttingSlashHitsHarderWithTwoDamagedEnemies() {
        // p0: 0 slash, 1 | p1: 2 (10), 3 (5), 4 (5) melee, 5
        var given = Given.state().hand(0, card(GUTTING_SLASH), unit(1, 1)).melee(1, unit(2, 10), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1));
        var plain = given.build();
        special(plain, 0);
        choose(plain, 2);
        assertEquals(6, plain.power(2));

        var bloodthirst = given.build();
        bloodthirst.setPower(3, 4);
        bloodthirst.setPower(4, 4);
        special(bloodthirst, 0);
        choose(bloodthirst, 2);
        assertEquals(4, bloodthirst.power(2), "Bloodthirst 2: by 6 instead");
    }

    @Test
    void mardroemeDamagesThenBoostsUnlessTheDamageKills() {
        // p0: 0 mardroeme, 1 | p1: 2 (5) melee, 3 (3) melee, 4
        var given = Given.state().hand(0, card(MARDROEME), unit(1, 1)).melee(1, unit(2, 5), unit(3, 3))
                .hand(1, unit(4, 1));
        var state = given.build();
        special(state, 0);
        choose(state, 2);
        assertEquals(11, state.power(2));

        var killed = given.build();
        special(killed, 0);
        choose(killed, 3);
        assertEquals(Zone.GRAVEYARD, killed.zoneOf(3), "destroyed before the boost");
    }

    @Test
    void warmongerHitsThreeNeighboursOrAWholeRowAtBloodthirstFive() {
        // p0: 0 warmonger, 1 | p1: 2 (5), 3 (5), 4 (5), 5 (5) melee, 6 (5) ranged, 7
        var given = Given.state().hand(0, card(DRUMMOND_WARMONGER), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5), unit(5, 5)).ranged(1, unit(6, 5)).hand(1, unit(7, 1));
        var three = given.build();
        play(three, 0, Row.MELEE);
        choose(three, 3);
        assertEquals(List.of(4, 4, 4, 5, 5), List.of(three.power(2), three.power(3), three.power(4), three.power(5),
                three.power(6)), "the target and its neighbours");

        var row = given.build();
        for (int id = 2; id <= 6; id++) {
            row.setPower(id, 4);
        }
        play(row, 0, Row.MELEE);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(row));
        choose(row, new RowRef(1, Row.MELEE).code());
        assertEquals(List.of(3, 3, 3, 3, 4), List.of(row.power(2), row.power(3), row.power(4), row.power(5),
                row.power(6)), "Bloodthirst 5: all enemies on a row");
    }

    // ---------------------------------------------------------------- golds

    @Test
    void djengeFrettLocksOnlyWithADamagedEnemy() {
        // p0: 0 djenge, 1 | p1: 2 (5) melee, 3
        var given = Given.state().hand(0, card(DJENGE_FRETT), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var whole = given.build();
        play(whole, 0, Row.MELEE);
        assertTrue(whole.pendingChoice().isEmpty(), "Bloodthirst 1 not met");

        var damaged = given.build();
        damaged.setPower(2, 4);
        play(damaged, 0, Row.MELEE);
        choose(damaged, 2);
        assertTrue(damaged.hasStatus(2, Status.LOCK));
    }

    @Test
    void juttaWoundsHerselfOnlyAsTheHighestUnit() {
        // p0: 0 jutta, 1 | p1: 2 (n) melee, 3
        for (int enemy : new int[]{5, 13, 20}) {
            var state = Given.state().hand(0, card(JUTTA_AN_DIMUN), unit(1, 1)).melee(1, unit(2, enemy))
                    .hand(1, unit(3, 1)).build();
            play(state, 0, Row.MELEE);
            assertEquals(enemy <= 13 ? 7 : 13, state.power(0), "against a " + enemy + " (a tie counts)");
        }
    }

    @Test
    void blueboyLugosStrikesBackWhenDamaged() {
        // p0: 0 blueboy melee, 1 gutting slash | p1: 2 (10) melee, 3
        var state = Given.state().melee(0, card(BLUEBOY_LUGOS)).hand(0, card(GUTTING_SLASH)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(3, state.power(0));
        assertEquals(8, state.power(2), "a random enemy unit takes 2");
    }

    @Test
    void donarHitsHarderWithTwoDamagedEnemies() {
        // p0: 0 donar, 1 | p1: 2 (10), 3 (5), 4 (5) melee, 5
        var given = Given.state().hand(0, card(DONAR_AN_HINDAR), unit(1, 1)).melee(1, unit(2, 10), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 2);
        assertEquals(8, plain.power(2));

        var bloodthirst = given.build();
        bloodthirst.setPower(3, 4);
        bloodthirst.setPower(4, 4);
        play(bloodthirst, 0, Row.RANGED);
        choose(bloodthirst, 2);
        assertEquals(6, bloodthirst.power(2), "Bloodthirst 2: by 4 instead");
    }

    @Test
    void madmanLugosHitsByTwiceTheDamagedEnemiesOnTheMeleeRow() {
        // p0: 0 madman, 1 | p1: 2 (10), 3 (5), 4 (5) melee, 5
        var given = Given.state().hand(0, card(MADMAN_LUGOS), unit(1, 1)).melee(1, unit(2, 10), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1));
        var state = given.build();
        state.setPower(3, 4);
        state.setPower(4, 4);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(6, state.power(2), "two damaged enemies: by 4");

        var ranged = given.build();
        ranged.setPower(3, 4);
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");

        var whole = given.build();
        play(whole, 0, Row.MELEE);
        assertTrue(whole.pendingChoice().isEmpty(), "no damaged enemy: nothing to deal");
    }

    @Test
    void hjalmarBanishesAFallenUnitAndHitsByItsPowerOnTheMeleeRow() {
        // p0: 0 hjalmar, 1, graveyard 2 (6), 3 special | p1: 4 (10) melee, 5
        var given = Given.state().hand(0, card(HJALMAR_AN_CRAITE), unit(1, 1)).graveyard(0, unit(2, 6), special(3))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "a unit in your graveyard");
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(4, state.power(4), "damaged by the banished unit's power");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void hemdallSplitsOnePointPerUnitAcrossAnEnemyRow() {
        // p0: 0 hemdall, 1 | p1: 2 (10), 3 (10), 4 (10) melee, 5 (10) ranged, 6
        var state = Given.state().hand(0, card(HEMDALL), unit(1, 1)).melee(1, unit(2, 10), unit(3, 10), unit(4, 10))
                .ranged(1, unit(5, 10)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(state));
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(27, state.power(2) + state.power(3) + state.power(4), "3 units: 3 damage on that row");
        assertEquals(10, state.power(5));
    }

    @Test
    void wildBoarHitsDamagedEnemiesTwiceOnTheMeleeRow() {
        // p0: 0 boar, 1 | p1: 2 (5), 3 (5) melee, 4
        var given = Given.state().hand(0, card(WILD_BOAR_OF_THE_SEA), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1));
        var state = given.build();
        state.setPower(2, 4);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 4), List.of(state.power(2), state.power(3)));

        var ranged = given.build();
        ranged.setPower(2, 4);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(4, 5), List.of(ranged.power(2), ranged.power(3)), "Deploy (Melee) only");
        assertFalse(ranged.pendingChoice().isPresent());
    }
}
