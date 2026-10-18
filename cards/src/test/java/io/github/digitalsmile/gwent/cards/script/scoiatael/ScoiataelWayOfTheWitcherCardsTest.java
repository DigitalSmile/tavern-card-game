package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.card.CardType;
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
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SABER_TOOTH_TIGER_STEALTH;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Way of the Witcher set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow. A hand of four or more cards after the play keeps Adrenaline 3 off.
@Tag("data")
class ScoiataelWayOfTheWitcherCardsTest {

    private static final int OWN_RANGED = new RowRef(0, Row.RANGED).code();
    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();
    private static final int ENEMY_RANGED = new RowRef(1, Row.RANGED).code();

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    @Test
    void makingABombDamagesAUnitLeftAloneOnItsNewRow() {
        // p0: 0 bomb, 1 | p1: 2 (5), 3 (5) melee, 4
        var state = Given.state().hand(0, card(MAKING_A_BOMB), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(1, state.power(2), "alone: damaged by 4");
        assertEquals(0, state.vitality(2));
    }

    @Test
    void makingABombGivesBleedingToAUnitInCompany() {
        // p0: 0 bomb, 1 | p1: 2 (5) melee, 3 (5) ranged, 4
        var state = Given.state().hand(0, card(MAKING_A_BOMB), unit(1, 1)).melee(1, unit(2, 5)).ranged(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(-4, state.vitality(2), "Bleeding (4)");
        assertEquals(5, state.power(2));
    }

    @Test
    void catWitcherChangesRowsAndHitsTheEnemyRowItLandsOpposite() {
        // p0: 0 cat melee, 1..5 | p1: 6 (5) melee, 7 (5) ranged, 8
        var state = Given.state().melee(0, card(CAT_WITCHER))
                .hand(0, unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .melee(1, unit(6, 5)).ranged(1, unit(7, 5)).hand(1, unit(8, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(List.of(5, 4), List.of(state.power(6), state.power(7)));
    }

    @Test
    void catWitcherHitsHarderUnderAdrenaline() {
        // p0: 0 cat melee, 1 | p1: 2 (5) ranged, 3
        var state = Given.state().melee(0, card(CAT_WITCHER)).hand(0, unit(1, 1)).ranged(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(3, state.power(2), "Adrenaline 3: damage by 2");
    }

    @Test
    void catWitcherMentorCountsTheCardsOnItsRowAndGrowsAsCardsEnterIt() {
        // p0: 0 (1), 1 artifact melee, 2 mentor, 3, 4, 5 | p1: 6, 7, 8
        var state = Given.state().melee(0, unit(0, 1), artifact(1)).hand(0, card(CAT_WITCHER_MENTOR), unit(3, 1),
                unit(4, 1), unit(5, 1)).hand(1, unit(6, 1), unit(7, 1), unit(8, 1)).build();
        play(state, 2, Row.MELEE);
        int deployed = card(CAT_WITCHER_MENTOR).power() + 2;
        assertEquals(deployed, state.power(2), "two other cards");
        play(state, 6, Row.MELEE);
        assertEquals(deployed, state.power(2), "the enemy's row");
        play(state, 3, Row.MELEE);
        assertEquals(deployed + 1, state.power(2), "Adrenaline 4: a card entered the row");
        play(state, 7, Row.MELEE);
        play(state, 4, Row.RANGED);
        assertEquals(deployed + 1, state.power(2), "the other row");
    }

    @Test
    void catWitcherMentorWithoutAdrenalineDoesNotGrow() {
        // p0: 0 mentor, 1..6 | p1: 7, 8
        var state = Given.state().hand(0, card(CAT_WITCHER_MENTOR), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1)).hand(1, unit(7, 1), unit(8, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 7, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(card(CAT_WITCHER_MENTOR).power(), state.power(0), "five cards in hand after the play");
    }

    @Test
    void catWitcherSaboteurPullsAUnitLeftAndHitsItForEachCardPassed() {
        // p0: 0 saboteur, 1 | p1: 2 (5), 3 (5), 4 (10) melee, 5
        var state = Given.state().hand(0, card(CAT_WITCHER_SABOTEUR), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 4);
        assertEquals(List.of(4, 2, 3), row(state, 1, Row.MELEE));
        assertEquals(7, state.power(4), "1, and 2 for the cards passed");
    }

    @Test
    void catWitcherAdeptBleedsFromMeleeAndGivesVitalityFromRanged() {
        // p0: 0 adept, 1 | p1: 2, 3, 4 (5) melee, 5
        var melee = Given.state().hand(0, card(CAT_WITCHER_ADEPT), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 3);
        assertEquals(-3, melee.vitality(3), "three units on its row");

        // p0: 0 adept, 1, 2 (3), 3 (3) melee | p1: 4
        var ranged = Given.state().hand(0, card(CAT_WITCHER_ADEPT), unit(1, 1)).melee(0, unit(2, 3), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 3), options(ranged));
        choose(ranged, 2);
        assertEquals(1, ranged.vitality(2), "Vitality (2), one tick at the end of the turn");
        assertEquals(4, ranged.power(2));
    }

    @Test
    void gezrasMovesToRangedAndBoostsARandomAllyThere() {
        // p0: 0 gezras melee, 1 (1), 2 (1) ranged, 3..7 | p1: 8
        var state = Given.state().melee(0, card(GEZRAS_OF_LEYDA)).ranged(0, unit(1, 1), unit(2, 1))
                .hand(0, unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1)).hand(1, unit(8, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(3, state.power(1) + state.power(2), "one of them");
        assertEquals(card(GEZRAS_OF_LEYDA).power(), state.power(0));
    }

    @Test
    void gezrasUnderAdrenalineBoostsAllOtherAlliesOnTheRow() {
        // p0: 0 gezras melee, 1 (1), 2 (1) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(GEZRAS_OF_LEYDA)).ranged(0, unit(1, 1), unit(2, 1))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(List.of(2, 2), List.of(state.power(1), state.power(2)));
    }

    @Test
    void gezrasMovesToMeleeAndDamagesTheOppositeRow() {
        // p0: 0 gezras ranged, 1..5 | p1: 6 (5), 7 (5) melee, 8 (5) ranged, 9
        var random = Given.state().ranged(0, card(GEZRAS_OF_LEYDA))
                .hand(0, unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .melee(1, unit(6, 5), unit(7, 5)).ranged(1, unit(8, 5)).hand(1, unit(9, 1)).build();
        play(random, 1, Row.RANGED);
        assertEquals(Zone.MELEE, random.zoneOf(0));
        assertEquals(9, random.power(6) + random.power(7), "one of them");
        assertEquals(5, random.power(8));

        // p0: 0 gezras ranged, 1 | p1: 2 (5), 3 (5) melee, 4 (5) ranged, 5
        var all = Given.state().ranged(0, card(GEZRAS_OF_LEYDA)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5)).ranged(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(all, 1, Row.RANGED);
        assertEquals(List.of(4, 4, 5), List.of(all.power(2), all.power(3), all.power(4)), "Adrenaline 3: the whole row");
    }

    @Test
    void saberToothTigerHidesAsAnArtifactAndPouncesOnLoneUnits() {
        // p0: 0 tiger, 1 | p1: 2 (5) melee, 3 (5), 4 (5) ranged, 5
        var state = Given.state().hand(0, card(SABER_TOOTH_TIGER), unit(1, 1)).melee(1, unit(2, 5))
                .ranged(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        order(state, 0);
        assertEquals(SABER_TOOTH_TIGER_STEALTH, state.def(0).id());
        assertEquals(CardType.ARTIFACT, state.def(0).type());
        assertEquals(Zone.MELEE, state.zoneOf(0));
        play(state, 5, Row.RANGED);
        assertEquals(3, state.power(2), "alone on its row");
        assertEquals(List.of(5, 5, 1), List.of(state.power(3), state.power(4), state.power(5)));
        assertEquals(SABER_TOOTH_TIGER, state.def(0).id(), "back as the Tiger");
        assertEquals(card(SABER_TOOTH_TIGER).power(), state.power(0));
    }

    @Test
    void styggaCastleIsResilientAndSpawnsAndPlaysACatWitcher() {
        // p0: 0 castle, 1 | p1: 2
        var state = Given.state().hand(0, card(STYGGA_CASTLE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        assertEquals(List.of(CAT_WITCHER_ADEPT, CAT_WITCHER, CAT_WITCHER_MENTOR, CAT_WITCHER_SABOTEUR), options(state));
        choose(state, CAT_WITCHER_MENTOR);
        choose(state, OWN_RANGED);
        int mentor = state.instanceCount() - 1;
        assertEquals(CAT_WITCHER_MENTOR, state.def(mentor).id());
        assertEquals(Zone.RANGED, state.zoneOf(mentor));
    }

    @Test
    void styggaCastlesOrderMovesThreeAlliedUnits() {
        // p0: 0 castle, 1, 2, 3, 4 melee, 5 | p1: 6
        var state = Given.state().melee(0, card(STYGGA_CASTLE), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(0, unit(5, 1)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1, 2, 3, 4), options(state));
        choose(state, 1);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(1, 3, 4), row(state, 0, Row.RANGED));
        assertEquals(List.of(0, 2), row(state, 0, Row.MELEE));
    }

    @Test
    void brehenDestroysTheRightmostUnitOfAFullEnoughEnemyRow() {
        // p0: 0 brehen, 1..5 | p1: 6..10 melee, 11, 12, 13 ranged, 14
        var state = Given.state().hand(0, card(BREHEN), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .melee(1, unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1), unit(10, 1))
                .ranged(1, unit(11, 1), unit(12, 1), unit(13, 1)).hand(1, unit(14, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(ENEMY_MELEE), options(state), "at least 5 units");
        choose(state, ENEMY_MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(10));
        assertEquals(4, state.zoneSize(1, Zone.MELEE));
    }

    @Test
    void brehenUnderAdrenalineSettlesForThreeUnits() {
        // p0: 0 brehen, 1 | p1: 2, 3, 4 ranged, 5
        var state = Given.state().hand(0, card(BREHEN), unit(1, 1)).ranged(1, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(ENEMY_RANGED), options(state));
        choose(state, ENEMY_RANGED);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
    }

    @Test
    void gaetanMovesTheOtherCardsOfItsRowAndPingsAnEnemyForEach() {
        // p0: 0 (1), 1 artifact melee, 2 gaetan, 3 | p1: 4 (10) melee, 5
        var state = Given.state().melee(0, unit(0, 1), artifact(1)).hand(0, card(GAETAN), unit(3, 1))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(List.of(2), row(state, 0, Row.MELEE));
        assertEquals(List.of(0, 1), row(state, 0, Row.RANGED));
        assertEquals(8, state.power(4), "two cards moved");
    }
}
