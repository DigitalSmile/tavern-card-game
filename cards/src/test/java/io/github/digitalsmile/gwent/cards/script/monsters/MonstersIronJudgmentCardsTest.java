package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Iron Judgment set (slice 3c). Ids: player 0's cards in the order added, then
/// player 1's; a spawned card is the newest instance. Playing a card ends the turn, so a turn-end ability is
/// reached by playing a filler.
@Tag("data")
class MonstersIronJudgmentCardsTest {

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static int armor(int cardId) {
        return card(cardId).armor();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void kikimoreQueenThrivesWithItsInsectoidsAndOnOrganicCards() {
        // p0: 0 queen melee, 1 eggs melee, 2 (9), 3 natural selection, 4 | p1: 5 (10) melee, 6, 7
        var state = Given.state().melee(0, card(KIKIMORE_QUEEN), card(ENDREGA_EGGS))
                .hand(0, unit(2, 9), card(NATURAL_SELECTION), unit(4, 1))
                .melee(1, unit(5, 10)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(power(KIKIMORE_QUEEN) + 2, state.power(0), "Thrive 1, then the Insectoids on the row 1");
        assertEquals(power(ENDREGA_EGGS) + 1, state.power(1));
        assertEquals(9, state.power(2), "not an Insectoid");
        play(state, 6, Row.MELEE);
        special(state, 3);
        choose(state, 5);
        assertEquals(power(KIKIMORE_QUEEN) + 4, state.power(0), "an Organic card triggers the Thrive");
        assertEquals(power(ENDREGA_EGGS) + 2, state.power(1));
    }

    @Test
    void caveTrollIsADefender() {
        // p0: 0 cave troll | p1: 1
        var state = Given.state().hand(0, card(CAVE_TROLL)).hand(1, unit(1, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        assertEquals(armor(CAVE_TROLL), state.armor(0));
    }

    @Test
    void yghernArmorsByTheHandOrDestroysItself() {
        // p0: 0 yghern, 1, 2 | p1: 3
        var armored = Given.state().hand(0, card(YGHERN), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(armored, 0, Row.MELEE);
        assertEquals(2, armored.armor(0));
        assertEquals(Zone.MELEE, armored.zoneOf(0));

        // p0: 0 yghern | p1: 1
        var alone = Given.state().hand(0, card(YGHERN)).hand(1, unit(1, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, alone.zoneOf(0));
    }

    @Test
    void endregaQueenConsumesForArmorAndSpawnsDronesBehindItsBarricade() {
        // p0: 0 (3) melee, 1 endrega queen, 2 | p1: 3, 4
        var state = Given.state().melee(0, unit(0, 3)).hand(0, card(ENDREGA_QUEEN), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(power(ENDREGA_QUEEN) + 3, state.power(1));
        assertEquals(armor(ENDREGA_QUEEN) + 4 - 1, state.armor(1), "its provision cost, then 1 at the turn's end");
        assertEquals(1, instancesOf(state, DRONE).size());

        state.setArmor(1, 0);
        play(state, 3, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(1, instancesOf(state, DRONE).size(), "no Barricade without armor");
    }

    @Test
    void armoredArachasLocksItselfBesideAnotherCardAndGrowsOnAFullRow() {
        // p0: 0 (1) melee, 1 arachas | p1: 2
        var crowded = Given.state().melee(0, unit(0, 1)).hand(0, card(ARMORED_ARACHAS)).hand(1, unit(2, 1)).build();
        play(crowded, 1, Row.MELEE);
        assertTrue(crowded.hasStatus(1, Status.LOCK));

        var alone = Given.state().hand(0, card(ARMORED_ARACHAS)).hand(1, unit(1, 1)).build();
        play(alone, 0, Row.RANGED);
        assertFalse(alone.hasStatus(0, Status.LOCK));
        assertEquals(3 - 1, alone.timer(0), "one turn end gone");

        // p0: 0 arachas ranged, 1..8 ranged, 9 | p1: 10
        var full = Given.state().ranged(0, card(ARMORED_ARACHAS), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1)).hand(0, unit(9, 1)).hand(1, unit(10, 1)).build();
        full.setTimer(0, 1);
        play(full, 9, Row.MELEE);
        assertEquals(power(ARMORED_ARACHAS) + 12, full.power(0));
    }

    @Test
    void endregaLarvaSpawnsACopyAndThrives() {
        // p0: 0 larva, 1 (9) | p1: 2, 3
        var state = Given.state().hand(0, card(ENDREGA_LARVA), unit(1, 9)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        var larvae = instancesOf(state, ENDREGA_LARVA);
        assertEquals(2, larvae.size());
        assertEquals(Zone.MELEE, state.zoneOf(larvae.getLast()));
        play(state, 2, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(power(ENDREGA_LARVA) + 1, state.power(0));
    }

    @Test
    void endregaWarriorConsumesItsNeighboursAndChargesPerInsectoid() {
        // p0: 0 worker melee, 1 (2) melee, 2 warrior | p1: 3
        var state = Given.state().melee(0, card(KIKIMORE_WORKER), unit(1, 2)).hand(0, card(ENDREGA_WARRIOR))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(power(ENDREGA_WARRIOR) + power(KIKIMORE_WORKER) + 2, state.power(2));
        assertEquals(2, state.charges(2), "Charge 1 and one Insectoid");
        order(state, 2);
        assertEquals(1, instancesOf(state, DRONE).size(), "Zeal");
        assertEquals(1, state.charges(2));
    }

    @Test
    void naturalSelectionSpawnsADroneForEachPointOfExcessDamage() {
        // p0: 0 natural selection, 1 | p1: 2 (1) melee, 3
        var state = Given.state().hand(0, card(NATURAL_SELECTION), unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        var drones = instancesOf(state, DRONE);
        assertEquals(3, drones.size());
        drones.forEach(drone -> assertEquals(0, state.sideOf(drone)));

        // p0: 0 natural selection, 1 | p1: 2 (9) melee, 3
        var survives = Given.state().hand(0, card(NATURAL_SELECTION), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        special(survives, 0);
        choose(survives, 2);
        assertEquals(5, survives.power(2));
        assertEquals(List.of(), instancesOf(survives, DRONE));
    }

    @Test
    void kikimoreWorkerArmorsOnInsectoidsAndDiesWhenExposed() {
        // p0: 0 worker melee, 1 larva, 2 | p1: 3 natural selection, 4
        var state = Given.state().melee(0, card(KIKIMORE_WORKER)).hand(0, card(ENDREGA_LARVA), unit(2, 1))
                .hand(1, card(NATURAL_SELECTION), unit(4, 1)).build();
        int armor = state.armor(0);
        play(state, 1, Row.RANGED);
        assertEquals(armor + 1, state.armor(0), "the spawned copy is not played");
        state.setArmor(0, 1);
        special(state, 3);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }

    @Test
    void endregaEggsHatchThreeDrones() {
        // p0: 0 eggs melee, 1 | p1: 2 natural selection, 3
        var state = Given.state().melee(0, card(ENDREGA_EGGS)).hand(0, unit(1, 1))
                .hand(1, card(NATURAL_SELECTION), unit(3, 1)).turnOf(1).build();
        special(state, 2);
        choose(state, 0);
        var drones = instancesOf(state, DRONE);
        assertEquals(3, drones.size());
        drones.forEach(drone -> assertEquals(Zone.MELEE, state.zoneOf(drone)));
        drones.forEach(drone -> assertEquals(0, state.sideOf(drone)));
    }
}
