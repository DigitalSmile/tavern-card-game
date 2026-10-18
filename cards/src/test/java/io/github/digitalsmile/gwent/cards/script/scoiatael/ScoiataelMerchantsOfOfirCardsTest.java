package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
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
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.RADEYAH;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.SCOIATAEL_NEOPHYTE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCrimsonCurseCards.CALL_OF_HARMONY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelMerchantsOfOfirCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Scoia'tael cards of the Merchants of Ofir set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class ScoiataelMerchantsOfOfirCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    @Test
    void aenSeidheSaberSpawnsAndPlaysANeophyte() {
        // p0: 0 saber melee, 1 | p1: 2
        var state = Given.state().melee(0, card(AEN_SEIDHE_SABER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, OWN_MELEE);
        assertEquals(List.of(AEN_SEIDHE_SABER, SCOIATAEL_NEOPHYTE), cardIds(state, row(state, 0, Row.MELEE)));
        assertEquals(List.of(SCOIATAEL_NEOPHYTE), cardIds(state, row(state, 0, Row.RANGED)),
                "the Neophyte's Deploy: a copy on the other row");
        assertEquals(0, state.charges(0));
    }

    @Test
    void aenSeidheSaberIsTheStratagemRadeyahSpawnsForScoiatael() {
        // p0: 0 radeyah, 1 | p1: 2
        var state = Given.state().leader(0, card(CALL_OF_HARMONY)).hand(0, card(RADEYAH), unit(1, 1))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(RADEYAH, AEN_SEIDHE_SABER), cardIds(state, row(state, 0, Row.MELEE)));
    }

    @Test
    void etrielDamagesBySevenWithMuirlega() {
        // p0: 0 etriel, 1 | p1: 2 (10) melee, 3
        var alone = Given.state().hand(0, card(ETRIEL), unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
        play(alone, 0, Row.MELEE);
        choose(alone, 2);
        assertEquals(7, alone.power(2));

        // p0: 0 muirlega melee, 1 etriel, 2 | p1: 3 (10) melee, 4
        var paired = Given.state().melee(0, card(MUIRLEGA)).hand(0, card(ETRIEL), unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, unit(4, 1)).build();
        play(paired, 1, Row.MELEE);
        choose(paired, 3);
        assertEquals(3, paired.power(3));
    }

    @Test
    void muirlegaAlsoDamagesTheAdjacentUnitsWithEtriel() {
        // p0: 0 etriel melee, 1 muirlega, 2 | p1: 3, 4, 5 (10) melee, 6
        var paired = Given.state().melee(0, card(ETRIEL)).hand(0, card(MUIRLEGA), unit(2, 1))
                .melee(1, unit(3, 10), unit(4, 10), unit(5, 10)).hand(1, unit(6, 1)).build();
        play(paired, 1, Row.MELEE);
        choose(paired, 4);
        assertEquals(List.of(7, 7, 7), List.of(paired.power(3), paired.power(4), paired.power(5)));

        // p0: 0 muirlega, 1 | p1: 2, 3, 4 (10) melee, 5
        var alone = Given.state().hand(0, card(MUIRLEGA), unit(1, 1)).melee(1, unit(2, 10), unit(3, 10), unit(4, 10))
                .hand(1, unit(5, 1)).build();
        play(alone, 0, Row.MELEE);
        choose(alone, 3);
        assertEquals(List.of(10, 7, 10), List.of(alone.power(2), alone.power(3), alone.power(4)));
    }

    @Test
    void vernossielSpawnsTwoDeadeyesFromRanged() {
        // p0: 0 vernossiel, 1 | p1: 2
        var state = Given.state().hand(0, card(VERNOSSIEL), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(VERNOSSIEL, ELVEN_DEADEYE, ELVEN_DEADEYE), cardIds(state, row(state, 0, Row.RANGED)));
    }

    @Test
    void vernossielsDeadeyesEachShootARandomEnemyFromMelee() {
        // p0: 0 deadeye, 1 deadeye ranged, 2 vernossiel, 3 | p1: 4 (10) melee, 5
        var state = Given.state().ranged(0, card(ELVEN_DEADEYE), card(ELVEN_DEADEYE)).hand(0, card(VERNOSSIEL), unit(3, 1))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(6, state.power(4), "two Deadeyes, 2 each");
    }

    @Test
    void feignDeathSpawnsTheCommandoThenDeadeyesThenPlaysWaylay() {
        // p0: 0 feign death, 1 deadeye, 2 deadeye, 3 | p1: 4 (10) melee, 5, 6, 7
        var state = Given.state().hand(0, card(FEIGN_DEATH), card(ELVEN_DEADEYE), card(ELVEN_DEADEYE), unit(3, 1))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(FEIGN_DEATH, VERNOSSIELS_COMMANDO), cardIds(state, row(state, 0, Row.MELEE)), "Prologue");
        play(state, 5, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(List.of(FEIGN_DEATH, VERNOSSIELS_COMMANDO, ELVEN_DEADEYE, ELVEN_DEADEYE),
                cardIds(state, row(state, 0, Row.MELEE)), "Chapter 1 on the Scenario's row");
        play(state, 6, Row.MELEE);
        play(state, 2, Row.RANGED);
        assertEquals(List.of(4, 5, 6), options(state), "Chapter 2: Waylay's target");
        choose(state, 4);
        assertEquals(7, state.power(4));
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story is over");
    }

    @Test
    void vernossielsCommandoGrowsWithOnlyElvesOrWithVernossiel() {
        // p0: 0 commando melee, 1 deadeye | p1: 2
        var elves = Given.state().melee(0, card(VERNOSSIELS_COMMANDO)).hand(0, card(ELVEN_DEADEYE))
                .hand(1, unit(2, 1)).build();
        play(elves, 1, Row.MELEE);
        assertEquals(card(VERNOSSIELS_COMMANDO).power() + 1, elves.power(0));

        // p0: 0 commando melee, 1 | p1: 2
        var mixed = Given.state().melee(0, card(VERNOSSIELS_COMMANDO)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(mixed, 1, Row.MELEE);
        assertEquals(card(VERNOSSIELS_COMMANDO).power(), mixed.power(0), "a non-Elf unit");

        // p0: 0 commando, 1 vernossiel melee, 2 | p1: 3
        var led = Given.state().melee(0, card(VERNOSSIELS_COMMANDO), card(VERNOSSIEL)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(led, 2, Row.MELEE);
        assertEquals(card(VERNOSSIELS_COMMANDO).power() + 1, led.power(0), "Vernossiel lifts the condition");
    }

    @Test
    void vriheddSaboteurSpawnsADeadeyeWithAnArtifact() {
        // p0: 0 artifact melee, 1 saboteur | p1: 2
        var state = Given.state().melee(0, artifact(0)).hand(0, card(VRIHEDD_SABOTEUR)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(VRIHEDD_SABOTEUR, ELVEN_DEADEYE), cardIds(state, row(state, 0, Row.RANGED)));

        // p0: 0 saboteur | p1: 1
        var none = Given.state().hand(0, card(VRIHEDD_SABOTEUR)).hand(1, unit(1, 1)).build();
        play(none, 0, Row.RANGED);
        assertEquals(1, none.zoneSize(0, Zone.RANGED));
    }

    @Test
    void naturesRebukeBoostsATreantOnAKill() {
        // p0: 0 treant melee, 1 rebuke, 2 rebuke, 3 | p1: 4 (5) melee, 5 (9) melee, 6, 7
        var state = Given.state().melee(0, card(WANDERING_TREANT)).hand(0, card(NATURES_REBUKE), card(NATURES_REBUKE),
                unit(3, 1)).melee(1, unit(4, 5), unit(5, 9)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 1);
        choose(state, 5);
        assertEquals(4, state.power(5));
        assertEquals(card(WANDERING_TREANT).power(), state.power(0), "no kill");
        play(state, 6, Row.RANGED);
        special(state, 2);
        choose(state, 4);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        assertEquals(card(WANDERING_TREANT).power() + 2, state.power(0), "Deathblow");
    }

    @Test
    void trainedHawkDamagesFromMeleeMovesFromRangedAndHasHarmony() {
        // p0: 0 hawk | p1: 1 (5) melee, 2
        var melee = Given.state().hand(0, card(TRAINED_HAWK)).melee(1, unit(1, 5)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 1);
        assertEquals(3, melee.power(1));

        // p0: 0 hawk, 1 guard | p1: 2 (5) melee, 3, 4
        var ranged = Given.state().hand(0, card(TRAINED_HAWK), card(MAHAKAM_GUARD)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged), "a unit");
        choose(ranged, 2);
        assertEquals(Zone.RANGED, ranged.zoneOf(2));
        play(ranged, 3, Row.MELEE);
        play(ranged, 1, Row.MELEE);
        assertEquals(card(TRAINED_HAWK).power() + 1, ranged.power(0), "Harmony: the first Dwarf");
    }
}
