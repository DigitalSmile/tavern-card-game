package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WOLF_PACK;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.*;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael base set's Ambush cards (ADR 0111). Ids: player 0's cards in the order added, then
/// player 1's. A Trap is played face down, its Spring is usable from its controller's next turn.
@Tag("data")
class ScoiataelAmbushCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    private static int sum(GameState state, int... ids) {
        return IntStream.of(ids).map(state::power).sum();
    }

    @Test
    void serpentTrapDestroysTheHighestEnemyWhenTheOpponentPlaysASpecial() {
        // p0: 0 serpent, 1 | p1: 2 (8) melee, 3 (2) melee, 4 frost, 5
        var state = Given.state().hand(0, card(SERPENT_TRAP), unit(1, 1)).melee(1, unit(2, 8), unit(3, 2))
                .hand(1, card(BITING_FROST), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.faceDown(0));
        special(state, 4);
        assertFalse(state.faceDown(0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "the highest enemy, before the special resolves");
        assertEquals(Zone.MELEE, state.zoneOf(3));
    }

    @Test
    void serpentTrapsSpringDestroysTheLowestEnemy() {
        // p0: 0 serpent, 1 | p1: 2 (8) melee, 3 (2) melee, 4
        var state = Given.state().hand(0, card(SERPENT_TRAP), unit(1, 1)).melee(1, unit(2, 8), unit(3, 2))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertFalse(canUseOrder(state, 0));
        play(state, 4, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "the next own turn");
        order(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4), "the unit just played: 1 power");
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertFalse(state.faceDown(0));
        assertFalse(canUseOrder(state, 0), "once");
    }

    @Test
    void pitfallTrapSplitsTheProvisionCostOfACardPlayedFaceUp() {
        // p0: 0 pitfall, 1 | p1: 2 (10) melee, 3 (10, 4 provisions), 4
        var state = Given.state().hand(0, card(PITFALL_TRAP), unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 10), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertFalse(state.faceDown(0));
        assertEquals(16, sum(state, 2, 3), "4 damage split");
    }

    @Test
    void pitfallTrapIgnoresACardPlayedFaceDownAndSpringsForSix() {
        // p0: 0 pitfall, 1, 2 | p1: 3 (10) melee, 4 incinerating, 5
        var state = Given.state().hand(0, card(PITFALL_TRAP), unit(1, 1), unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, card(INCINERATING_TRAP), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 4, Row.MELEE);
        assertTrue(state.faceDown(0), "a face-down play is not face up");
        assertTrue(state.faceDown(4));
        order(state, 0);
        assertEquals(4, state.power(3), "the Spring: 6 damage on the only enemy unit");
    }

    @Test
    void crushingTrapFlipsWhenItsTimerRunsOut() {
        // p0: 0 crushing, 1, 2 | p1: 3 (5) melee, 4 (5) melee, 5 (5) ranged, 6, 7
        var state = Given.state().hand(0, card(CRUSHING_TRAP), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5)).ranged(1, unit(5, 5)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 6, Row.RANGED);
        assertTrue(state.faceDown(0));
        play(state, 1, Row.MELEE);
        assertTrue(state.faceDown(0), "the Spring keeps the turn open");
        apply(state, new EndTurn());
        assertFalse(state.faceDown(0), "Timer 2");
        assertEquals(List.of(3, 3), List.of(state.power(3), state.power(4)), "the melee row: two units");
        assertEquals(5, state.power(5));
        assertEquals(1, state.power(6), "the ranged row has two units too: melee on a tie");
    }

    @Test
    void crushingTrapsSpringDamagesARowByOne() {
        // p0: 0 crushing, 1 | p1: 2 (5) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(CRUSHING_TRAP), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 4, Row.RANGED);
        order(state, 0);
        choose(state, ENEMY_MELEE);
        assertEquals(List.of(4, 4), List.of(state.power(2), state.power(3)));
    }

    @Test
    void mahakamHornBoostsItsNeighboursWhenTheOpponentPasses() {
        // p0: 0 (3) melee, 1 horn, 2 | p1: 3, 4
        var state = Given.state().melee(0, unit(0, 3)).hand(0, card(MAHAKAM_HORN), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        apply(state, new Pass());
        assertFalse(state.faceDown(1));
        assertEquals(7, state.power(0));
    }

    @Test
    void mahakamHornsSpringBoostsItsNeighboursByThree() {
        // p0: 0 (3) melee, 1 horn, 2 | p1: 3, 4
        var state = Given.state().melee(0, unit(0, 3)).hand(0, card(MAHAKAM_HORN), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        play(state, 3, Row.MELEE);
        order(state, 1);
        assertEquals(6, state.power(0));
    }

    @Test
    void incineratingTrapBurnsAUnitTheOpponentPlaysOnTheirSide() {
        // p0: 0 incinerating, 1 | p1: 2 (8), 3
        var state = Given.state().hand(0, card(INCINERATING_TRAP), unit(1, 1)).hand(1, unit(2, 8), unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        play(state, 2, Row.MELEE);
        assertFalse(state.faceDown(0));
        assertEquals(3, state.power(2));
    }

    @Test
    void incineratingTrapsSpringDamagesAUnitByThree() {
        // p0: 0 incinerating, 1 | p1: 2 (8) melee, 3 (a unit played would spring it: p1 passes)
        var state = Given.state().hand(0, card(INCINERATING_TRAP), unit(1, 1)).melee(1, unit(2, 8))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        apply(state, new Pass());
        order(state, 0);
        choose(state, 2);
        assertEquals(5, state.power(2));
    }

    @Test
    void aTrapPlayedNextToAnArtifactSpringsAtOnce() {
        // p0: 0 horn melee (face up), 1 incinerating, 2 | p1: 3 (8) melee, 4
        var state = Given.state().melee(0, card(MAHAKAM_HORN)).hand(0, card(INCINERATING_TRAP), unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertFalse(state.faceDown(1));
        assertEquals(List.of(3), options(state), "the Spring asks its target");
        choose(state, 3);
        assertEquals(5, state.power(3));
    }

    @Test
    void elvenScoutGrowsWhenAnAlliedTrapIsTriggered() {
        // p0: 0 scout melee, 1 incinerating, 2 | p1: 3 (8), 4
        var state = Given.state().melee(0, card(ELVEN_SCOUT)).hand(0, card(INCINERATING_TRAP), unit(2, 1))
                .hand(1, unit(3, 8), unit(4, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(4, state.power(0), "a face-down play triggers nothing");
        play(state, 3, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void iorvethTakesATrapBackThenPlaysATrapFaceDown() {
        // p0: 0 serpent, 1 iorveth, 2 incinerating, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(SERPENT_TRAP), card(IORVETH), card(INCINERATING_TRAP), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 4, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(List.of(0), options(state), "an allied Trap");
        choose(state, 0);
        assertEquals(Zone.HAND, state.zoneOf(0));
        assertEquals(List.of(2, 0), options(state), "a Trap in the hand, the returned one too");
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertTrue(state.faceDown(2));
    }

    @Test
    void iorvethsGambitPlaysTwoRandomTrapsFromTheDeckWithFourInTheStartingDeck() {
        // p0: 0 gambit, 1; deck 2 serpent, 3 pitfall, 4 crushing, 5 incinerating | p1: 6, 7
        var state = Given.state().hand(0, card(IORVETHS_GAMBIT), unit(1, 1))
                .deck(0, card(SERPENT_TRAP), card(PITFALL_TRAP), card(CRUSHING_TRAP), card(INCINERATING_TRAP))
                .hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, Row.MELEE.ordinal());
        choose(state, Row.RANGED.ordinal());
        var played = IntStream.rangeClosed(2, 5).filter(id -> state.zoneOf(id).isRow()).boxed().toList();
        assertEquals(2, played.size(), played.toString());
        played.forEach(id -> assertTrue(state.faceDown(id)));
    }

    @Test
    void iorvethsGambitLetsYouChooseWithSixTrapsAndDoesNothingWithFewerThanFour() {
        // p0: 0 gambit, 1; deck 2-7 traps | p1: 8, 9
        var six = Given.state().hand(0, card(IORVETHS_GAMBIT), unit(1, 1))
                .deck(0, card(SERPENT_TRAP), card(PITFALL_TRAP), card(CRUSHING_TRAP), card(INCINERATING_TRAP),
                        card(MAHAKAM_HORN), card(INCINERATING_TRAP))
                .hand(1, unit(8, 1), unit(9, 1)).build();
        special(six, 0);
        assertEquals(List.of(2, 3, 4, 5, 6, 7), options(six));
        choose(six, 6);
        choose(six, Row.MELEE.ordinal());
        choose(six, 3);
        choose(six, Row.RANGED.ordinal());
        assertTrue(six.faceDown(6) && six.faceDown(3));

        // p0: 0 gambit, 1; deck 2-4 traps | p1: 5, 6
        var three = Given.state().hand(0, card(IORVETHS_GAMBIT), unit(1, 1))
                .deck(0, card(SERPENT_TRAP), card(PITFALL_TRAP), card(CRUSHING_TRAP))
                .hand(1, unit(5, 1), unit(6, 1)).build();
        special(three, 0);
        assertTrue(three.pendingChoice().isEmpty());
        assertEquals(3, three.zoneSize(0, Zone.DECK));
    }

    @Test
    void eldainTransformsTheFaceUpTrapsAndWithDevotionEveryArtifact() {
        // p0: 0 serpent melee (face up), 1 pitfall melee (face down), 2 eldain, 3 wolf pack | p1: 4, 5
        var state = Given.state().home(0, Faction.SCOIATAEL).melee(0, card(SERPENT_TRAP), card(PITFALL_TRAP)).hand(0, card(ELDAIN), card(WOLF_PACK))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setFaceDown(1, true);
        play(state, 2, Row.RANGED);
        assertEquals(ELVEN_DEADEYE, state.def(0).id());
        assertEquals(PITFALL_TRAP, state.def(1).id(), "face down");
        assertTrue(state.faceDown(1));

        // p0 without Neutral cards: 0 serpent, 1 pitfall (face down), 2 eldain, 3 | p1: 4, 5
        var devoted = Given.state().home(0, Faction.SCOIATAEL).melee(0, card(SERPENT_TRAP), card(PITFALL_TRAP)).hand(0, card(ELDAIN), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        devoted.setFaceDown(1, true);
        play(devoted, 2, Row.RANGED);
        assertEquals(ELVEN_DEADEYE, devoted.def(0).id());
        assertEquals(ELVEN_DEADEYE, devoted.def(1).id(), "Devotion: every artifact");
        assertFalse(devoted.faceDown(1));
    }
}
