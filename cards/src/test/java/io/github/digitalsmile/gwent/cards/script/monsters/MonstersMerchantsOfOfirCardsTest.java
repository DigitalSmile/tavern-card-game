package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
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
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.NATURAL_SELECTION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.WHITE_FROST;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMerchantsOfOfirCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RAT;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.RADEYAH;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Merchants of Ofir set (slice 3c). Ids: player 0's cards in the order added, then
/// player 1's; a spawned card is the newest instance. Playing a card ends the turn, so a turn-end ability is
/// reached by playing a filler.
@Tag("data")
class MonstersMerchantsOfOfirCardsTest {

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
    void urnOfShadowsTriggersAnAlliedDeathwish() {
        // p0: 0 urn melee, 1 nightwraith melee, 2 (3) melee, 3 | p1: 4
        var state = Given.state().melee(0, card(URN_OF_SHADOWS), card(NIGHTWRAITH), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "units with a Deathwish");
        choose(state, 1);
        assertEquals(2, instancesOf(state, RAT).size());
        assertEquals(Zone.MELEE, state.zoneOf(1));
    }

    @Test
    void urnOfShadowsIsTheMonstersStratagemRadeyahSpawns() {
        // p0: 0 radeyah, 1 | p1: 2
        var state = Given.state().leader(0, card(WHITE_FROST)).hand(0, card(RADEYAH), unit(1, 1))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(URN_OF_SHADOWS, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
    }

    @Test
    void plagueMaidenTradesARatForAPoisonAndLeavesSevenRats() {
        // p0: 0 maiden melee, 1 rat melee, 2, 3 | p1: 4 (5) melee, 5 natural selection
        var state = Given.state().melee(0, card(PLAGUE_MAIDEN), card(RAT)).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, card(NATURAL_SELECTION)).build();
        state.setCharges(0, -1);
        state.addStatus(1, Status.DOOMED);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.BANISHED, state.zoneOf(1), "a Doomed Rat");
        choose(state, 4);
        assertTrue(state.hasStatus(4, Status.POISON));
        play(state, 2, Row.RANGED);
        kill(state, 0, 5);
        var rats = instancesOf(state, RAT).stream().filter(id -> state.zoneOf(id) == Zone.MELEE).toList();
        assertEquals(7, rats.size());

        // p0: 0 maiden melee, 1 | p1: 2 (5) melee, 3
        var ratless = Given.state().melee(0, card(PLAGUE_MAIDEN)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        ratless.setCharges(0, -1);
        assertFalse(canUseOrder(ratless, 0), "no Rat to destroy");
    }

    @Test
    void penitentThrivesAndSummonsASevenProvisionUnitWhenItDies() {
        // p0: 0 penitent melee, 1 (9), deck 2 the beast, deck 3 (2) | p1: 4, 5 natural selection
        var state = Given.state().melee(0, card(PENITENT)).hand(0, unit(1, 9)).deck(0, card(THE_BEAST), unit(3, 2))
                .hand(1, unit(4, 1), card(NATURAL_SELECTION)).build();
        play(state, 1, Row.RANGED);
        assertEquals(power(PENITENT) + 1, state.power(0));
        kill(state, 0, 5);
        assertEquals(Zone.MELEE, state.zoneOf(2), "The Beast costs 7");
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void theBeastGrowsWhileItIsNotTheHighest() {
        // p0: 0 beast melee, 1, 2 | p1: 3 (10) melee, 4, 5
        var state = Given.state().melee(0, card(THE_BEAST)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(power(THE_BEAST) + 2, state.power(0));
        state.setPower(3, power(THE_BEAST) + 2);
        play(state, 4, Row.MELEE);
        play(state, 2, Row.RANGED);
        assertEquals(power(THE_BEAST) + 2, state.power(0), "tied for the highest");
    }

    @Test
    void hauntTellsItsStoryWithDeathwishUnits() {
        // p0: 0 haunt, 1 noonwraith, 2 penitent | p1: 3, 4, 5
        var state = Given.state().hand(0, card(HAUNT), card(NOONWRAITH), card(PENITENT))
                .hand(1, unit(3, 1), unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        var banshees = instancesOf(state, DESERT_BANSHEE);
        assertEquals(1, banshees.size(), "Prologue");
        assertEquals(Zone.MELEE, state.zoneOf(banshees.getFirst()));
        play(state, 3, Row.MELEE);
        play(state, 1, Row.RANGED);
        choose(state, Row.RANGED.ordinal());
        var barghests = instancesOf(state, BARGHEST);
        assertEquals(1, barghests.size(), "Chapter 1");
        choose(state, 1);
        assertEquals(power(BARGHEST) + power(NOONWRAITH), state.power(barghests.getFirst()), "it Consumed the Noonwraith");
        assertEquals(1, state.counter(0));
        apply(state, new EndTurn());
        play(state, 4, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, Row.RANGED.ordinal());
        assertEquals(1, instancesOf(state, NIGHTWRAITH).size(), "Chapter 2");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story is over");
    }

    @Test
    void barghestConsumesOnDeployAndWithDominance() {
        // p0: 0 barghest melee, 1 (2) melee, 2 (3) melee, 3 barghest, 4 | p1: 5 (10) melee, 6
        var state = Given.state().melee(0, card(BARGHEST), unit(1, 2), unit(2, 3)).hand(0, card(BARGHEST), unit(4, 1))
                .melee(1, unit(5, 10)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "the opponent has the highest unit");
        state.setPower(5, power(BARGHEST));
        assertTrue(canUseOrder(state, 0), "a tie is Dominance");
        order(state, 0);
        choose(state, 1);
        assertEquals(power(BARGHEST) + 2, state.power(0));
        play(state, 3, Row.RANGED);
        choose(state, 2);
        assertEquals(power(BARGHEST) + 3, state.power(3));
    }

    @Test
    void desertBansheeConsumesAndGrowsOnDeathwishUnits() {
        // p0: 0 banshee melee, 1 (2) melee, 2 nightwraith | p1: 3
        var state = Given.state().melee(0, card(DESERT_BANSHEE), unit(1, 2)).hand(0, card(NIGHTWRAITH))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(power(DESERT_BANSHEE) + 2, state.power(0));
        play(state, 2, Row.RANGED);
        assertEquals(power(DESERT_BANSHEE) + 3, state.power(0));
    }

    @Test
    void noonwraithLeavesTwoRatsOnAnEnemyRow() {
        // p0: 0 noonwraith melee, 1 | p1: 2 natural selection
        var state = Given.state().melee(0, card(NOONWRAITH)).hand(0, unit(1, 1)).hand(1, card(NATURAL_SELECTION))
                .turnOf(1).build();
        kill(state, 0, 2);
        var rats = instancesOf(state, RAT);
        assertEquals(2, rats.size());
        rats.forEach(rat -> assertEquals(1, state.sideOf(rat)));
        assertEquals(state.zoneOf(rats.getFirst()), state.zoneOf(rats.getLast()), "one row");
    }

    @Test
    void nightwraithSpawnsTwoRatsWhenPlayedAndWhenItDies() {
        // p0: 0 nightwraith, 1 | p1: 2 natural selection
        var state = Given.state().hand(0, card(NIGHTWRAITH), unit(1, 1)).hand(1, card(NATURAL_SELECTION)).build();
        play(state, 0, Row.RANGED);
        assertEquals(2, instancesOf(state, RAT).size());
        kill(state, 0, 2);
        var rats = instancesOf(state, RAT).stream().filter(id -> state.zoneOf(id) == Zone.RANGED).toList();
        assertEquals(4, rats.size());
    }
}
