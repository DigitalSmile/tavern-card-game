package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.ENDREGA_EGGS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.ENDREGA_LARVA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.NATURAL_SELECTION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMerchantsOfOfirCards.DESERT_BANSHEE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.NEKKER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RAT;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersWayOfTheWitcherCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Way of the Witcher set (slice 3c). Ids: player 0's cards in the order added,
/// then player 1's; a spawned card is the newest instance. Playing a card ends the turn, so a turn-end
/// ability is reached by playing a filler.
@Tag("data")
class MonstersWayOfTheWitcherCardsTest {

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    /// Player 1 kills `target` (set to 1 power) with Natural Selection, the instance `selection`.
    private static void kill(GameState state, int target, int selection) {
        state.setPower(target, 1);
        special(state, selection);
        choose(state, target);
    }

    @Test
    void viyGoesBackIntoTheDeckThreeStronger() {
        // p0: 0 viy melee, 1 | p1: 2 natural selection
        var state = Given.state().melee(0, card(VIY)).hand(0, unit(1, 1)).hand(1, card(NATURAL_SELECTION))
                .turnOf(1).build();
        kill(state, 0, 2);
        assertEquals(Zone.DECK, state.zoneOf(0));
        assertEquals(power(VIY) + 3, state.basePower(0));
        assertEquals(power(VIY) + 3, state.power(0));
    }

    @Test
    void koshcheySpawnsADroneOrWithAdrenalineALarvaWhenItThrives() {
        // p0: 0 koshchey melee, 1 (9), 2..6 | p1: 7
        var full = Given.state().melee(0, card(KOSHCHEY)).hand(0, unit(1, 9), unit(2, 1), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1)).hand(1, unit(7, 1)).build();
        play(full, 1, Row.RANGED);
        assertEquals(power(KOSHCHEY) + 1, full.power(0));
        assertEquals(1, instancesOf(full, DRONE).size());
        assertEquals(List.of(), instancesOf(full, ENDREGA_LARVA));

        // p0: 0 koshchey melee, 1 (9), 2 | p1: 3
        var adrenaline = Given.state().melee(0, card(KOSHCHEY)).hand(0, unit(1, 9), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(adrenaline, 1, Row.RANGED);
        var larvae = instancesOf(adrenaline, ENDREGA_LARVA);
        assertEquals(1, larvae.size());
        assertEquals(Zone.MELEE, adrenaline.zoneOf(larvae.getFirst()));
        assertEquals(1, larvae.size(), "spawned, not played: no copy");
    }

    @Test
    void dolDhuLokkePlaysABeastAndSendsTheHighestUnitToTheDeckBetweenTwoDrones() {
        // p0: 0 lokke, 1 | p1: 2
        var state = Given.state().hand(0, card(DOL_DHU_LOKKE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        assertEquals(List.of(SUCCUBUS, PHOOCA, CHIMERA, HYBRID), options(state));
        choose(state, PHOOCA);
        choose(state, Row.MELEE.ordinal());
        assertEquals(PHOOCA, state.def(state.cardAt(0, Zone.MELEE, 0)).id());

        // p0: 0 (2) ranged, 1 lokke ranged, 2 | p1: 3 (10) melee, 4
        var ordered = Given.state().ranged(0, unit(0, 2), card(DOL_DHU_LOKKE)).hand(0, unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).build();
        ordered.setCharges(1, 1);
        order(ordered, 1);
        assertEquals(Zone.DECK, ordered.zoneOf(3));
        assertEquals(0, ordered.sideOf(3), "into your deck");
        assertEquals(3, ordered.cardAt(0, Zone.DECK, ordered.zoneSize(0, Zone.DECK) - 1), "on top");
        var ranged = ordered.cards(0, Zone.RANGED);
        assertEquals(4, ranged.length);
        assertEquals(0, ranged[0]);
        assertEquals(DRONE, ordered.def(ranged[1]).id());
        assertEquals(1, ranged[2]);
        assertEquals(DRONE, ordered.def(ranged[3]).id());
    }

    @Test
    void idrHitsEveryEnemyUnitPlayedAndChargesItsDrones() {
        // p0: 0 idr melee, 1 | p1: 2 (5)
        var state = Given.state().melee(0, card(IDR)).hand(0, unit(1, 1)).hand(1, unit(2, 5)).turnOf(1).build();
        play(state, 2, Row.MELEE);
        assertEquals(4, state.power(2));
        assertEquals(1, state.charges(0));
        order(state, 0);
        assertEquals(1, instancesOf(state, DRONE).size());
        assertEquals(0, state.charges(0));
    }

    @Test
    void wereratTurnsItsBoostIntoRatsAndEatsItsRightNeighbourBeforeTheTurnEnds() {
        // p0: 0 wererat melee, 1 (3) melee, 2, 3 | p1: 4, 5
        var state = Given.state().melee(0, card(WERERAT), unit(1, 3)).hand(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setPower(0, power(WERERAT) + 3);
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(3, instancesOf(state, RAT).size());
        assertEquals(power(WERERAT), state.power(0));
        assertEquals(Zone.MELEE, state.zoneOf(1), "the turn is still on");
        play(state, 2, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(power(WERERAT) + 3, state.power(0));
    }

    @Test
    void succubusReturnsAtTheEndOfYourTurnBesideAnotherSuccubus() {
        // p0: 0 succubus melee, 1 succubus graveyard, 2..7 | p1: 8 natural selection
        var doomed = Given.state().melee(0, card(SUCCUBUS)).graveyard(0, card(SUCCUBUS))
                .hand(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1))
                .hand(1, card(NATURAL_SELECTION)).turnOf(1).build();
        kill(doomed, 0, 8);
        assertEquals(Zone.GRAVEYARD, doomed.zoneOf(0), "it waits for your turn's end");
        play(doomed, 2, Row.MELEE);
        assertTrue(doomed.zoneOf(0).isRow());
        assertTrue(doomed.hasStatus(0, Status.DOOMED));
        assertEquals(0, doomed.counter(0));

        // p0: 0 succubus melee, 1 succubus graveyard, 2, 3 | p1: 4 natural selection, 5
        var adrenaline = Given.state().melee(0, card(SUCCUBUS)).graveyard(0, card(SUCCUBUS))
                .hand(0, unit(2, 1), unit(3, 1)).hand(1, card(NATURAL_SELECTION), unit(5, 1)).turnOf(1).build();
        kill(adrenaline, 0, 4);
        play(adrenaline, 2, Row.MELEE);
        assertTrue(adrenaline.zoneOf(0).isRow());
        assertFalse(adrenaline.hasStatus(0, Status.DOOMED));

        // p0: 0 succubus melee, 1 | p1: 2 natural selection
        var alone = Given.state().melee(0, card(SUCCUBUS)).hand(0, unit(1, 1)).hand(1, card(NATURAL_SELECTION))
                .turnOf(1).build();
        kill(alone, 0, 2);
        play(alone, 1, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, alone.zoneOf(0), "no other Succubus");
    }

    @Test
    void phoocaThrivesByTwo() {
        // p0: 0 phooca melee, 1 (9) | p1: 2
        var state = Given.state().melee(0, card(PHOOCA)).hand(0, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(power(PHOOCA) + 2, state.power(0));
    }

    @Test
    void chimeraConsumesAndWithAdrenalineBoostsTheCopiesOfItsMeal() {
        // p0: 0..2 (2) melee copies, 3 chimera | p1: 4
        var state = Given.state().melee(0, unit(50, 2), unit(50, 2), unit(50, 2)).hand(0, card(CHIMERA))
                .hand(1, unit(4, 1)).build();
        play(state, 3, Row.RANGED);
        choose(state, 1);
        assertEquals(power(CHIMERA) + 2, state.power(3));
        assertEquals(3, state.power(0));
        assertEquals(3, state.power(2));

        // p0: 0..1 (2) melee copies, 2 chimera, 3..8 | p1: 9
        var full = Given.state().melee(0, unit(50, 2), unit(50, 2)).hand(0, card(CHIMERA), unit(3, 1), unit(4, 1),
                unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1)).hand(1, unit(9, 1)).build();
        play(full, 2, Row.RANGED);
        choose(full, 0);
        assertEquals(2, full.power(1), "no Adrenaline");
    }

    @Test
    void spontaneousEvolutionAddsAnEffectByCategory() {
        // p0: 0 eggs melee, 1 chimera melee, 2 phooca ranged, 3..5 evolution | p1: 6, 7, 8
        var state = Given.state().melee(0, card(ENDREGA_EGGS), card(CHIMERA)).ranged(0, card(PHOOCA))
                .hand(0, card(SPONTANEOUS_EVOLUTION), card(SPONTANEOUS_EVOLUTION), card(SPONTANEOUS_EVOLUTION))
                .hand(1, unit(6, 1), unit(7, 1), unit(8, 1)).build();
        special(state, 3);
        choose(state, 0);
        assertEquals(power(ENDREGA_EGGS) + 5, state.power(0));
        var drones = instancesOf(state, DRONE);
        assertEquals(3, drones.size(), "Insectoid");
        drones.forEach(drone -> assertEquals(Zone.MELEE, state.zoneOf(drone)));
        play(state, 6, Row.MELEE);
        special(state, 4);
        choose(state, 1);
        assertEquals(power(CHIMERA) + 9, state.power(1), "Beast");
        play(state, 7, Row.MELEE);
        special(state, 5);
        choose(state, 2);
        assertEquals(power(PHOOCA) + 5, state.power(2));
        var nekkers = instancesOf(state, NEKKER);
        assertEquals(1, nekkers.size(), "Ogroid");
        assertEquals(Zone.RANGED, state.zoneOf(nekkers.getFirst()));
    }

    @Test
    void hybridGrowsOnTheMeleeRowAfterADeathThisTurnAndConsumesOnTheRanged() {
        // p0: 0 banshee melee, 1 (2) melee, 2 hybrid | p1: 3
        var state = Given.state().melee(0, card(DESERT_BANSHEE), unit(1, 2)).hand(0, card(HYBRID))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        play(state, 2, Row.MELEE);
        assertEquals(power(HYBRID) + 5, state.power(2));

        // p0: 0 hybrid, 1 | p1: 2
        var quiet = Given.state().hand(0, card(HYBRID), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(quiet, 0, Row.MELEE);
        assertEquals(power(HYBRID), quiet.power(0));

        // p0: 0 (2) melee, 1 hybrid | p1: 2
        var ranged = Given.state().melee(0, unit(0, 2)).hand(0, card(HYBRID)).hand(1, unit(2, 1)).build();
        play(ranged, 1, Row.RANGED);
        choose(ranged, 0);
        assertEquals(power(HYBRID) + 2, ranged.power(1));
    }

    @Test
    void aHybridFromDolDhuLokkeKnowsOfThisTurnsDeath() {
        // p0: 0 banshee melee, 1 (2) melee, 2 lokke | p1: 3
        var state = Given.state().melee(0, card(DESERT_BANSHEE), unit(1, 2)).hand(0, card(DOL_DHU_LOKKE))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        play(state, 2, Row.RANGED);
        choose(state, HYBRID);
        choose(state, Row.MELEE.ordinal());
        int hybrid = instancesOf(state, HYBRID).getFirst();
        assertEquals(power(HYBRID) + 5, state.power(hybrid));
    }
}
