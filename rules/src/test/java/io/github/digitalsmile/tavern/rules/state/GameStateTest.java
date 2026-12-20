package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.MatchScripts;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStateTest {

    @Test
    void createPutsEveryCardIntoItsOwnersDeckInListOrder() {
        // given
        var deck0 = TestCards.units(10, 3);
        var deck1 = TestCards.units(20, 2);
        // when
        var state = GameState.create(RuleSet.STANDARD, 1, deck0, deck1);
        // then
        assertEquals(9, state.instanceCount(), "5 deck cards, then each player's leader and stratagem");
        assertArrayEquals(new int[]{0, 1, 2}, state.cards(0, Zone.DECK));
        assertArrayEquals(new int[]{5, 6}, state.cards(0, Zone.COMMAND));
        assertEquals(List.of(5, 6, 7, 8), List.of(state.leaderInstance(0), state.stratagemInstance(0),
                state.leaderInstance(1), state.stratagemInstance(1)));
        assertEquals(TestCards.LEADER, state.def(state.leaderInstance(0)));
        assertArrayEquals(new int[]{3, 4}, state.cards(1, Zone.DECK));
        assertEquals(new CardInstance(3, deck1.cards().getFirst(), 1, 1, 0), state.card(3));
        assertEquals(Phase.SETUP, state.phase());
        assertEquals(TestCards.LEADER, state.leader(0));
        assertEquals(TestCards.STRATAGEM, state.stratagem(1));
        assertTrue(state.queue().isEmpty());
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void moveCardUpdatesZonesAndLocation() {
        // given
        var state = Given.state().hand(0, unit(1, 3), unit(2, 4)).melee(0, unit(3, 5)).build();
        // when
        state.moveCard(1, 0, Zone.MELEE, 0);
        // then
        assertArrayEquals(new int[]{0}, state.cards(0, Zone.HAND));
        assertArrayEquals(new int[]{1, 2}, state.cards(0, Zone.MELEE));
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(0, state.indexOf(1));
        assertEquals(1, state.indexOf(2));
        assertEquals(0, state.sideOf(1));
    }

    @Test
    void scoreSumsUnitPowerOnBothRows() {
        // given
        var state = Given.state()
                .melee(0, unit(1, 3), unit(2, 4))
                .ranged(0, unit(3, 5))
                .melee(1, unit(4, 7))
                .build();
        // when
        state.setPower(2, 10);
        // then
        assertEquals(7, state.rowScore(0, Row.MELEE));
        assertEquals(10, state.rowScore(0, Row.RANGED));
        assertEquals(17, state.score(0));
        assertEquals(7, state.score(1));
    }

    @Test
    void nonUnitsOnTheBoardDoNotScore() {
        var state = Given.state().melee(0, unit(1, 3), special(2)).build();
        assertEquals(3, state.score(0));
    }

    @Test
    void copyIsDeep() {
        // given
        var state = Given.state().hand(0, unit(1, 3)).hand(1, unit(2, 4)).build();
        long before = state.hash();
        var copy = state.copy();
        // when
        copy.moveCard(0, 0, Zone.MELEE);
        copy.setPower(1, 9);
        copy.setPassed(1, true);
        copy.blacklistForMulligan(0, 1);
        copy.addDamageThisTurn(0, 3);
        copy.addBoostThisTurn(1, 2);
        copy.setCreateOffers(1, 5);
        copy.rng().nextInt();
        // then
        assertEquals(before, state.hash());
        assertEquals(Zone.HAND, state.zoneOf(0));
        assertEquals(4, state.power(1));
        assertEquals(List.of(0, 0, GameState.DEFAULT_CREATE_OFFERS),
                List.of(state.damageThisTurn(0), state.boostThisTurn(1), state.createOffers(1)));
        assertNotEquals(before, copy.hash());
    }

    @Test
    void startingDeckCardsAreTheFirstInstances() {
        var state = Given.state().hand(0, unit(1, 3)).deck(1, unit(2, 3)).build();
        int spawned = state.addInstance(unit(3, 1), 0, Zone.MELEE);
        assertTrue(state.fromStartingDeck(0));
        assertTrue(state.fromStartingDeck(1));
        assertFalse(state.fromStartingDeck(state.leaderInstance(0)));
        assertFalse(state.fromStartingDeck(spawned));
        assertTrue(state.copy().fromStartingDeck(1));
    }

    @Test
    void marksAreBoardData() {
        var state = Given.state().melee(0, unit(1, 3)).build();
        long before = state.hash();
        state.setMarks(0, 1);
        assertTrue(state.hasBoardData(0));
        assertNotEquals(before, state.hash());
        assertEquals(1, state.copy().marks(0));
        state.clearBoardData(0);
        assertEquals(0, state.marks(0));
    }

    @Test
    void setRngReplacesTheMatchGeneratorWithACopy() {
        // given
        var state = Given.state().hand(0, unit(1, 3)).build();
        var copy = state.copy();
        var replacement = Pcg32.seeded(77);
        // when
        copy.setRng(replacement);
        // then
        assertNotEquals(state.hash(), copy.hash());
        assertEquals(Pcg32.seeded(77).nextInt(), copy.rng().nextInt());
        assertEquals(Pcg32.seeded(77).nextInt(), replacement.nextInt(), "the caller's generator is not shared");
        assertNotEquals(state.rng().state(), copy.rng().state());
    }

    @Test
    void hashIsStableAndEqualForCopies() {
        var a = Given.state().hand(0, unit(1, 3)).melee(1, unit(2, 4)).build();
        var b = Given.state().hand(0, unit(1, 3)).melee(1, unit(2, 4)).build();
        assertEquals(a.hash(), b.hash());
        assertEquals(a.hash(), a.copy().hash());
        assertEquals(a.searchKey(), b.searchKey());
        assertEquals(a.searchKey(), a.copy().searchKey());
    }

    @Test
    void searchKeyIsNotTheStableHash() {
        var state = Given.state().hand(0, unit(1, 3)).melee(1, unit(2, 4)).build();
        assertNotEquals(state.hash(), state.searchKey());
    }

    @Test
    void hashAndSearchKeySeeEveryKindOfChange() {
        var base = Given.state().hand(0, unit(1, 3), unit(2, 3)).hand(1, unit(3, 4)).build();
        List<Consumer<GameState>> changes = List.of(
                s -> s.setPower(0, 4),
                s -> s.setArmor(0, 1),
                s -> s.setStatuses(1, 1),
                s -> s.setCharges(2, 1),
                s -> s.setCooldown(0, 2),
                s -> s.setEnteredTurn(1, 3),
                s -> s.setTimer(2, 1),
                s -> s.setVitality(0, -2),
                s -> s.setMarks(1, 1),
                s -> s.setDoomedOffBoard(2, true),
                s -> s.setDef(0, unit(9, 3)),
                s -> s.setTurn(4),
                s -> s.setOrderUsed(true),
                s -> s.moveCard(1, 0, Zone.HAND, 0),
                s -> s.moveCard(0, 0, Zone.GRAVEYARD),
                s -> s.setPassed(0, true),
                s -> s.setRoundWins(1, 1),
                s -> s.setMulligansLeft(0, 2),
                s -> s.setMulliganDone(1, true),
                s -> s.blacklistForMulligan(0, 1),
                s -> s.setRoundScore(1, 0, 5),
                s -> s.setActivePlayer(1),
                s -> s.setRound(2),
                s -> s.setPhase(Phase.MULLIGAN),
                s -> s.setResult(Outcome.DRAW),
                s -> s.addDamageThisTurn(1, 2),
                s -> s.addBoostThisTurn(0, 1),
                s -> s.setCreateOffers(0, 5),
                s -> s.recordPlay(1, 7),
                s -> s.noteHandPlay(0, 1),
                s -> s.setBankedCharges(0, 2),
                s -> s.setPendingStatuses(1, 1),
                s -> s.remember(0, 1),
                s -> s.recordSpying(1, 2),
                s -> s.recordOrder(0),
                s -> s.rng().nextInt());
        for (var change : changes) {
            var copy = base.copy();
            change.accept(copy);
            assertNotEquals(base.hash(), copy.hash());
            assertNotEquals(base.searchKey(), copy.searchKey());
        }
    }

    @Test
    void hashAndSearchKeySeeWhichCardsCameFromTheStartingDecks() throws ReflectiveOperationException {
        var base = GameState.create(RuleSet.STANDARD, 1, TestCards.units(1, 2), TestCards.units(2, 2));
        var copy = base.copy();
        // no rule changes it once the match is set up, so only reflection can
        var field = GameState.class.getDeclaredField("instances");
        field.setAccessible(true);
        ((InstanceColumns) field.get(copy)).startingCards--;

        assertNotEquals(base.fromStartingDeck(3), copy.fromStartingDeck(3));
        assertNotEquals(base.hash(), copy.hash());
        assertNotEquals(base.searchKey(), copy.searchKey());
    }

    @Test
    void addInstanceGrowsTheArrays() {
        var state = GameState.create(RuleSet.STANDARD, 1, TestCards.units(1, 1), TestCards.units(2, 0));
        for (int i = 0; i < 20; i++) {
            assertEquals(i + 5, state.addInstance(unit(50 + i, 2), 1, Zone.BANISHED), "after 1 deck card and 4 command cards");
        }
        assertEquals(25, state.instanceCount());
        assertEquals(20, state.zoneSize(1, Zone.BANISHED));
        assertEquals(1, state.owner(20));
    }

    @Test
    void rejectsUnknownIdsAndPlayers() {
        var state = Given.state().hand(0, unit(1, 3)).build();
        assertThrows(IllegalArgumentException.class, () -> state.def(state.instanceCount()));
        assertThrows(IllegalArgumentException.class, () -> state.def(-1));
        assertThrows(IllegalArgumentException.class, () -> state.moveCard(0, 2, Zone.HAND));
        assertThrows(IndexOutOfBoundsException.class, () -> state.moveCard(0, 0, Zone.MELEE, 3));
    }

    @Test
    void outcomeComparesHigherWins() {
        assertEquals(Outcome.PLAYER_0_WINS, Outcome.compare(3, 2));
        assertEquals(Outcome.PLAYER_1_WINS, Outcome.compare(2, 3));
        assertEquals(Outcome.DRAW, Outcome.compare(2, 2));
        assertEquals(-1, Outcome.DRAW.winner());
        assertEquals(1, Outcome.PLAYER_1_WINS.winner());
    }

    @Test
    void theDefinitionsMemoIsSharedByACopyUntilADefinitionChanges() {
        var state = Given.state().hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        var memo = MatchScripts.of(ScriptTable.of(CardScripts.of(Map.of())), state);
        state.setDefinitionsMemo(memo);
        var copy = state.copy();
        assertSame(memo, copy.definitionsMemo(), "copies share it");

        state.addInstance(unit(3, 1), 0, Zone.DECK);
        assertNull(state.definitionsMemo(), "a new instance");
        assertSame(memo, copy.definitionsMemo(), "the copy keeps its own");

        copy.setDef(0, unit(4, 2));
        assertNull(copy.definitionsMemo(), "a replaced definition");
    }
}
