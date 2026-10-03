package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RowChoiceRequested;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Poison, Immunity, Seize, Deathblow, Duel, gaining charges, Grace, Exposed and banishing from
/// the graveyard (M2 batch 4). Ids: player 0's cards in the order added, then player 1's.
class KeywordMechanicsTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> play(GameState state, int id, Row row) {
        return apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
    }

    private List<Event> choose(GameState state, int option) {
        return apply(state, new Choose(List.of(option)));
    }

    @Test
    void aSecondPoisonDestroysTheUnit() {
        // p0: 0 viper, 1 viper | p1: 2 (9) board, 3
        var state = Given.state().hand(0, TestScripts.VIPER, TestScripts.VIPER)
                .melee(1, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        assertEquals(Zone.MELEE, state.zoneOf(2), "one Poison does nothing by itself");
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void veilBlocksPoisonAndPurifyRemovesIt() {
        // p0: 0 viper, 1 cleanser | p1: 2 (9) veiled, 3 (9), 4
        var state = Given.state().hand(0, TestScripts.VIPER, TestScripts.CLEANSER)
                .melee(1, unit(1, 9), unit(2, 9)).hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.VEIL);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.POISON));
        state.addStatus(3, Status.POISON);
        play(state, 4, Row.MELEE);
        apply(state, new PlaySpecial(1));
        choose(state, 3);
        assertFalse(state.hasStatus(3, Status.POISON));
    }

    @Test
    void immuneUnitsAreNoOption() {
        // p0: 0 viper, 1 viper | p1: 2 untouchable, 3 (4), 4
        var state = Given.state().hand(0, TestScripts.VIPER, TestScripts.VIPER)
                .melee(1, TestScripts.UNTOUCHABLE, unit(1, 4)).hand(1, unit(2, 1)).build();
        state.addStatus(2, Status.IMMUNITY);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3), state.pendingChoice().orElseThrow().options());
        choose(state, 3);
        // when only immune units are left, the ability fizzles
        apply(state, new PlayCard(4, Row.RANGED, 0));
        for (int id : List.of(3, 4)) {
            state.moveCard(id, 1, Zone.GRAVEYARD);
            state.clearBoardData(id);
        }
        play(state, 1, Row.MELEE);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(1, state.activePlayer());
    }

    @Test
    void seizeTakesAUnitToTheSameRowOnTheOtherSideWithSpying() {
        // p0: 0 kidnapper, 1 kidnapper | p1: 2 (5) ranged, 3 (4) melee spy, 4, 5
        var state = Given.state().hand(0, TestScripts.KIDNAPPER, TestScripts.KIDNAPPER)
                .ranged(1, unit(1, 5)).melee(1, unit(2, 4)).hand(1, unit(3, 1), unit(4, 1)).build();
        state.addStatus(3, Status.SPYING);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.SPYING));
        assertEquals(2 + 5, state.score(0));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(0, state.sideOf(3));
        assertFalse(state.hasStatus(3, Status.SPYING), "a seized spy loses Spying");
    }

    @Test
    void deathblowSeesTheVictimsNeighboursAndTheExcessDamage() {
        // p0: 0 butcher | p1: 1 (2), 2 (5) melee, 3
        var state = Given.state().hand(0, TestScripts.BUTCHER)
                .melee(1, unit(1, 2), unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        var events = choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertTrue(events.contains(new AbilityTriggered(0, Trigger.DEATHBLOW)));
        assertEquals(4, state.power(2), "the unit right of the victim");
        assertEquals(4 + 1, state.power(0), "3 damage on a 2: 1 excess");
    }

    @Test
    void noDeathblowWhenTheTargetSurvives() {
        var state = Given.state().hand(0, TestScripts.BUTCHER).melee(1, unit(1, 5), unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        var events = choose(state, 1);
        assertFalse(events.contains(new AbilityTriggered(0, Trigger.DEATHBLOW)));
        assertEquals(5, state.power(2));
    }

    @Test
    void aDuelEndsWhenOneUnitIsDestroyed() {
        // p0: 0 duelist (6) board, 1 | p1: 2 (9) shielded, 3
        var state = Given.state().melee(0, TestScripts.DUELIST).hand(0, unit(1, 1))
                .melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.SHIELD);
        apply(state, new UseOrder(0));
        choose(state, 2);
        // shield eats the first 6; 9 hits the duelist (6 → 0)
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(9, state.power(2));
    }

    @Test
    void aDuelWonByTheAttacker() {
        var state = Given.state().melee(0, TestScripts.DUELIST).hand(0, unit(1, 1))
                .melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        apply(state, new UseOrder(0));
        choose(state, 2);
        // 6 → 3, 3 → duelist 3, 3 → dead
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(3, state.power(0));
    }

    @Test
    void chargesCanBeGained() {
        var state = Given.state().hand(0, TestScripts.QUARTERMASTER, unit(1, 1)).hand(1, unit(2, 1)).build();
        var events = play(state, 0, Row.MELEE);
        assertTrue(events.contains(new ChargesChanged(0, 1, 3)), events.toString());
        assertEquals(3, state.charges(0));
    }

    @Test
    void graceTriggersOnceWhenPowerReachesItsThreshold() {
        // p0: 0 (1) melee, 1 aspirant (4) melee, 2 (1) melee, 3 | p1: 4 | leader p0: commander (boost 2)
        var state = Given.state().leader(0, TestScripts.COMMANDER).melee(0, unit(1, 1), TestScripts.ASPIRANT, unit(2, 1))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 3);
        apply(state, new UseLeader());
        choose(state, 1);
        assertEquals(List.of(2, 6, 2), List.of(state.power(0), state.power(1), state.power(2)), "Grace 6");
        assertFalse(state.hasStatus(1, Status.SHIELD));
        apply(state, new UseLeader());
        choose(state, 1);
        assertTrue(state.hasStatus(1, Status.SHIELD), "Grace 8");
        state.setPower(1, 5);
        apply(state, new UseLeader());
        choose(state, 1);
        assertEquals(List.of(2, 7, 2), List.of(state.power(0), state.power(1), state.power(2)), "only the first time");
    }

    @Test
    void graceTriggersRightAwayWhenTheUnitEntersStrongEnough() {
        var state = Given.state().hand(0, TestScripts.ASPIRANT).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setPower(0, 9);
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.SHIELD));
        assertEquals(2, state.power(1));
        assertEquals(0b11, state.marks(0));
    }

    @Test
    void exposedFiresWhenDamageTakesTheLastArmor() {
        // p0: 0 striker (3 damage), 1 ballista board | p1: 2 turtle (3, armor 2), 3, 4
        var state = Given.state().hand(0, TestScripts.STRIKER).melee(0, TestScripts.BALLISTA)
                .melee(1, TestScripts.TURTLE).hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(1, 1);
        apply(state, new UseOrder(1));
        choose(state, 2);
        assertEquals(1, state.armor(2));
        assertEquals(3, state.power(2), "armor left: not exposed");
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(0, state.armor(2));
        assertEquals(3 - 2 + 4, state.power(2));
    }

    @Test
    void aRowChoiceOffersRowCodesAndHitsThePickedRow() {
        // p0: 0 squall, 1 (3) melee | p1: 2 (3), 3 (4) melee, 4 (5) ranged, 5
        var state = Given.state().hand(0, TestScripts.SQUALL).melee(0, unit(1, 3))
                .melee(1, unit(2, 3), unit(3, 4)).ranged(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        var events = apply(state, new PlaySpecial(0));
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(ChoiceKind.ROW, choice.kind());
        assertFalse(choice.placement());
        var enemyMelee = new RowRef(1, Row.MELEE).code();
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code(), enemyMelee,
                new RowRef(1, Row.RANGED).code()), choice.options());
        assertTrue(events.contains(new RowChoiceRequested(0, 0, choice.options())));
        choose(state, enemyMelee);
        assertEquals(List.of(3, 2, 3, 5), List.of(state.power(1), state.power(2), state.power(3), state.power(4)));
        assertEquals(RowRef.of(enemyMelee), new RowRef(1, Row.MELEE));
    }

    @Test
    void aCardInTheGraveyardCanBeBanished() {
        var state = Given.state().hand(0, TestScripts.GRAVEDIGGER).graveyard(1, unit(1, 3)).hand(1, unit(2, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, 1);
        assertEquals(Zone.BANISHED, state.zoneOf(1));
    }
}
