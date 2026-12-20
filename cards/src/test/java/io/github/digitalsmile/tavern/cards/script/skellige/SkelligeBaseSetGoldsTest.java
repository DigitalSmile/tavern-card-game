package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetFixtures.neutral;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARCRIER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.HARALDS_PAL;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige base set's gold units.
/// Ids: player 0's cards in the order added, then player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeBaseSetGoldsTest {

    /// Player 1's score: the power of the units on their rows.
    private static int enemyPower(GameState state) {
        return Board.units(state, 1).stream().mapToInt(state::power).sum();
    }

    @Test
    void gremistPurifiesFromTheRangedRowAndAlchemyRefreshesHim() {
        // p0: 0 gremist ranged, 1 mardroeme | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, card(GREMIST)).hand(0, card(MARDROEME)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.LOCK));
        assertFalse(canUseOrder(state, 0), "used");
        special(state, 1);
        choose(state, 2);
        assertTrue(canUseOrder(state, 0), "an Alchemy card played: refreshed");
    }

    @Test
    void udalrykSetsAnEnemysPowerToHisOwnWhileAtBerserkSeven() {
        // p0: 0 udalryk melee, 1 | p1: 2 (10) melee, 3
        var state = Given.state().melee(0, card(UDALRYK_AN_BROKVAR)).hand(0, unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 8);
        assertFalse(canUseOrder(state, 0), "8 is above Berserk 7");
        state.setPower(0, 6);
        order(state, 0);
        choose(state, 2);
        assertEquals(6, state.power(2));
    }

    @Test
    void hymSwapsPowerWithADamagedUnit() {
        // p0: 0 hym, 1, 2 (8) melee | p1: 3 (10), 4 (6) melee, 5
        var state = Given.state().hand(0, card(HYM), unit(1, 1)).melee(0, unit(2, 8)).melee(1, unit(3, 10), unit(4, 6))
                .hand(1, unit(5, 1)).build();
        state.setPower(2, 3);
        state.setPower(3, 7);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "damaged units");
        choose(state, 3);
        assertEquals(7, state.power(0));
        assertEquals(1, state.power(3));
    }

    @Test
    void heymaeyFlaminicaHealsHerRowAtTurnEnd() {
        // p0: 0 flaminica melee, 1 (8) melee, 2 (8) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(HEYMAEY_FLAMINICA), unit(1, 8)).ranged(0, unit(2, 8)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(0, 3);
        state.setPower(1, 5);
        state.setPower(2, 5);
        apply(state, new Pass());
        assertEquals(6, state.power(1));
        assertEquals(5, state.power(2), "another row");
        assertEquals(3, state.power(0), "other units only");
    }

    @Test
    void skjallDestroysHimselfAtBerserkFive() {
        // p0: 0 skjall melee, 1 slash | p1: 2
        var given = Given.state().melee(0, card(SKJALL)).hand(0, card(GUTTING_SLASH)).hand(1, unit(2, 1));
        var alive = given.build();
        special(alive, 1);
        choose(alive, 0);
        assertEquals(6, alive.power(0));

        var dead = given.build();
        dead.setPower(0, 8);
        special(dead, 1);
        choose(dead, 0);
        assertEquals(Zone.GRAVEYARD, dead.zoneOf(0), "damaged to 4");
    }

    @Test
    void giantBoarGrowsByTheWoundedOnMeleeOrByOneWoundOnRanged() {
        // p0: 0 boar, 1, 2 (8) melee | p1: 3 (8), 4 (8) melee, 5
        var given = Given.state().hand(0, card(GIANT_BOAR), unit(1, 1)).melee(0, unit(2, 8)).melee(1, unit(3, 8), unit(4, 8))
                .hand(1, unit(5, 1));
        var melee = given.build();
        melee.setPower(2, 5);
        melee.setPower(3, 6);
        play(melee, 0, Row.MELEE);
        assertEquals(6, melee.power(0), "two damaged units");

        var ranged = given.build();
        ranged.setPower(2, 5);
        ranged.setPower(3, 6);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 3), options(ranged));
        choose(ranged, 2);
        assertEquals(7, ranged.power(0), "damaged by 3");
    }

    @Test
    void yoanaHealsWithChargesEarnedByHerNeighboursWounds() {
        // p0: 0 (8) melee, 1 yoana melee, 2 slash | p1: 3
        var state = Given.state().melee(0, unit(0, 8), card(YOANA)).hand(0, card(GUTTING_SLASH)).hand(1, unit(3, 1)).build();
        state.setPower(0, 4);
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 0);
        assertEquals(6, state.power(0));
        assertEquals(0, state.charges(1));
        special(state, 2);
        choose(state, 0);
        assertEquals(2, state.power(0));
        assertEquals(1, state.charges(1), "an adjacent unit took damage");
    }

    @Test
    void derranWoundsHimselfAndMillsAChosenCardOnTheRangedRow() {
        // p0: 0 derran, 1, deck 2, 3 | p1: 4
        var given = Given.state().hand(0, card(DERRAN), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1)).hand(1, unit(4, 1));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(5, ranged.power(0));
        assertEquals(List.of(2, 3), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(8, melee.power(0), "Deploy (Ranged) only");
        assertTrue(melee.pendingChoice().isEmpty());
    }

    @Test
    void ermionPlaysAnAlchemyCardFromTheDeckOnTheRangedRow() {
        // p0: 0 ermion, 1, deck 2 mardroeme, 3 | p1: 4 (5) melee, 5
        var given = Given.state().hand(0, card(ERMION), unit(1, 1)).deck(0, card(MARDROEME), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 4);
        assertEquals(11, state.power(4), "Mardroeme played from the deck");

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void morkvargRisesFromTheGraveyardHoweverHeGotThere() {
        // destroyed: p0: 0 morkvarg melee, 1 slash | p1: 2
        var destroyed = Given.state().melee(0, card(MORKVARG)).hand(0, card(GUTTING_SLASH)).hand(1, unit(2, 1)).build();
        destroyed.setPower(0, 3);
        special(destroyed, 1);
        choose(destroyed, 0);
        assertEquals(Zone.MELEE, destroyed.zoneOf(0));
        assertEquals(5, destroyed.power(0));
        assertTrue(destroyed.hasStatus(0, Status.DOOMED));

        // discarded: p0: 0 morkvarg, 1 kambi | p1: 2, 3
        var discarded = Given.state().hand(0, card(MORKVARG), card(KAMBI)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(discarded, 1, Row.RANGED);
        assertEquals(Zone.MELEE, discarded.zoneOf(0));
        assertTrue(discarded.hasStatus(0, Status.DOOMED));

        // milled: p0: 0 pirate, 1, deck 2 morkvarg | p1: 3
        var milled = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).deck(0, card(MORKVARG)).hand(1, unit(3, 1)).build();
        play(milled, 0, Row.RANGED);
        assertEquals(Zone.MELEE, milled.zoneOf(2));
        assertTrue(milled.hasStatus(2, Status.DOOMED));
    }

    @Test
    void vabjornPlaysARaidFromTheDeckOnTheMeleeRow() {
        // p0: 0 vabjorn, 1, deck 2 slash, 3 mardroeme | p1: 4 (10) melee, 5
        var given = Given.state().hand(0, card(VABJORN), unit(1, 1)).deck(0, card(GUTTING_SLASH), card(MARDROEME))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "Raids only");
        choose(state, 2);
        choose(state, 4);
        assertEquals(6, state.power(4));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void haraldHoundsnoutBringsThreePalsAndWoundsAnAllyOnCooldown() {
        // p0: 0 harald, 1 | p1: 2 (10) melee, 3; the Pals follow the leaders
        var state = Given.state().hand(0, card(HARALD_HOUNDSNOUT), unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
        int before = state.instanceCount();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(before, before + 1, before + 2), Board.row(state, 0, Row.RANGED), "the other row");
        for (int pal = before; pal < before + 3; pal++) {
            assertEquals(HARALDS_PAL, state.def(pal).id());
            assertTrue(state.hasStatus(pal, Status.DOOMED));
        }

        // p0: 0 harald melee, 1 pal ranged, 2 | p1: 3 (10) melee, 4
        var order = Given.state().melee(0, card(HARALD_HOUNDSNOUT)).ranged(0, card(HARALDS_PAL)).hand(0, unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).build();
        order.setCharges(0, -1);
        order(order, 0);
        choose(order, 1);
        assertEquals(Zone.GRAVEYARD, order.zoneOf(1), "the 1-power Pal dies");
        assertEquals(8, order.power(3), "its Deathwish");
        assertEquals(1, order.cooldown(0));
    }

    @Test
    void birnaBranDrawsUpToTwoAndDiscardsAsMany() {
        // p0: 0 birna, 1, deck 2, 3, 4 (top) | p1: 5
        var given = Given.state().hand(0, card(BIRNA_BRAN), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1));
        var two = given.build();
        play(two, 0, Row.MELEE);
        assertEquals(EffectContext.YES_NO, options(two), "draw a card?");
        choose(two, 1);
        assertEquals(Zone.HAND, two.zoneOf(4));
        choose(two, 1);
        assertEquals(Zone.HAND, two.zoneOf(3));
        assertEquals(List.of(1, 4, 3), options(two), "then Discard as many");
        choose(two, 4);
        choose(two, 3);
        assertTrue(two.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, two.zoneOf(3));
        assertEquals(Zone.GRAVEYARD, two.zoneOf(4));
        assertEquals(0, two.counter(0));

        var none = given.build();
        play(none, 0, Row.MELEE);
        choose(none, 0);
        assertTrue(none.pendingChoice().isEmpty(), "nothing drawn, nothing discarded");
        assertEquals(Zone.DECK, none.zoneOf(4));

        var one = given.build();
        play(one, 0, Row.MELEE);
        choose(one, 1);
        choose(one, 0);
        assertEquals(List.of(1, 4), options(one));
        choose(one, 1);
        assertTrue(one.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, one.zoneOf(1));

        // p0: 0 birna, 1 | p1: 2
        var empty = Given.state().hand(0, card(BIRNA_BRAN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(empty, 0, Row.MELEE);
        assertTrue(empty.pendingChoice().isEmpty(), "an empty deck: no question");
    }

    @Test
    void coralDrawsAndDiscardsAndEveryOwnDiscardStrikesARandomEnemy() {
        // p0: 0 coral melee, 1, deck 2 | p1: 3 (10) melee, 4 kambi, 5, 6
        var state = Given.state().melee(0, card(CORAL)).hand(0, unit(1, 1)).deck(0, unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, card(KAMBI), unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1, 2), options(state), "the drawn card is in the hand");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(8, state.power(3), "a random enemy unit takes 2");
        apply(state, new Pass());
        play(state, 4, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(6), "Kambi: the opponent's rightmost card");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1), "then ours");
        assertEquals(8 + 5 - 2, state.power(3) + state.power(4), "only our discard counts: 2 once");
    }

    @Test
    void holgerBlackhandBoostsShipsAndShootsForPirates() {
        // p0: 0 holger, 1 harpooner, 2 pirate | p1: 3 (10) melee, 4, 5, 6
        var state = Given.state().hand(0, card(HOLGER_BLACKHAND), card(WHALE_HARPOONER), card(DIMUN_PIRATE))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(8, state.power(3));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(3, state.power(1), "a Ship played: boosted by 1");
        assertEquals(7, state.power(3), "harpooned to the ranged row, alone there");
        play(state, 5, Row.RANGED);
        int enemies = enemyPower(state);
        play(state, 2, Row.MELEE);
        assertEquals(enemies - 1, enemyPower(state), "a Pirate played: a random enemy takes 1");
    }

    @Test
    void svanrigeGrowsByTheLastNonNeutralUnitBuriedThisRound() {
        // p0: 0 svanrige, 1 slash, 2 warcrier melee | p1: 3 (10) melee, 4, 5
        var state = Given.state().hand(0, card(SVANRIGE_TUIRSEACH), card(GUTTING_SLASH)).melee(0, card(AN_CRAITE_WARCRIER))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 1);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(3, state.counter(0), "remembered from the hand");
        play(state, 4, Row.MELEE);
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0), "An Craite Warcrier's base power 4");

        // p0: 0 svanrige, 1 slash, 2 neutral (5) melee | p1: 3
        var neutral = Given.state().hand(0, card(SVANRIGE_TUIRSEACH), card(GUTTING_SLASH)).melee(0, neutral(2, 5))
                .hand(1, unit(3, 1)).build();
        special(neutral, 1);
        choose(neutral, 2);
        assertEquals(0, neutral.counter(0), "a Neutral unit does not count");

        // p0: 0 svanrige | p1: 1; a new round forgets
        var reset = Given.state().hand(0, card(SVANRIGE_TUIRSEACH)).hand(1, unit(1, 1)).build();
        reset.setCounter(0, 3);
        apply(reset, new Pass());
        apply(reset, new Pass());
        assertEquals(2, reset.round());
        assertEquals(0, reset.counter(0));
    }

    @ParameterizedTest
    @CsvSource({"7, 13", "10, 10"})
    void olafGrowsByTwiceHisWounds(int power, int grown) {
        // p0: 0 olaf (10) melee, 1 | p1: 2
        var state = Given.state().melee(0, card(OLAF)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, power);
        order(state, 0);
        assertEquals(grown, state.power(0));
    }

    @Test
    void ulfhedinnHalvesAnEnemyOrItsNeighboursTooAtBloodthirstThree() {
        // p0: 0 ulfhedinn, 1 | p1: 2 (9), 3 (8), 4 (7), 5 (5) melee, 6
        var given = Given.state().hand(0, card(ULFHEDINN), unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 8), unit(4, 7), unit(5, 5)).hand(1, unit(6, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 3);
        assertEquals(4, plain.power(3), "half of 8");

        var bloodthirst = given.build();
        bloodthirst.setPower(2, 8);
        bloodthirst.setPower(4, 6);
        bloodthirst.setPower(5, 4);
        play(bloodthirst, 0, Row.MELEE);
        choose(bloodthirst, 4);
        assertEquals(List.of(8, 4, 3, 2), List.of(bloodthirst.power(2), bloodthirst.power(3), bloodthirst.power(4),
                bloodthirst.power(5)), "the target and its neighbours, each by half its power");
    }

    @Test
    void cerysFearlessComesAfterNineWoundsToAlliesAndMovesHealthBetweenThem() {
        // p0: deck 0 cerys, 1 (20) melee, 2 (10) melee, 3 slash, 4 slash | p1: 5 slash, 6, 7
        var state = Given.state().deck(0, card(CERYS_FEARLESS)).melee(0, unit(1, 20), unit(2, 10))
                .hand(0, card(GUTTING_SLASH), card(GUTTING_SLASH)).hand(1, card(GUTTING_SLASH), unit(6, 1), unit(7, 1)).build();
        state.setCounter(0, 7);
        special(state, 3);
        choose(state, 1);
        assertEquals(8, state.counter(0));
        special(state, 5);
        choose(state, 1);
        assertEquals(8, state.counter(0), "the opponent's damage does not count");
        special(state, 4);
        choose(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(0), "the ninth wound: Summoned to the Ranged row");
        assertEquals(8, state.power(1));
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(1), options(state), "damaged allies");
        choose(state, 1);
        assertEquals(20, state.power(1), "Healed");
        assertEquals(List.of(2), options(state), "another allied unit");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "damaged by the 12 Healed: destroyed");
    }

    @Test
    void kambiDiscardsTheRightmostCardOfBothHands() {
        // p0: 0 kambi, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(KAMBI), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(Zone.HAND, state.zoneOf(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    /// The row Cerys an Craite is played on and the card she spawns there.
    private static Stream<Arguments> cerysSpawns() {
        return Stream.of(Arguments.of(Row.MELEE, DRUMMOND_SHIELDMAIDEN), Arguments.of(Row.RANGED, DRUMMOND_QUEENSGUARD));
    }

    @ParameterizedTest
    @MethodSource("cerysSpawns")
    void cerysAnCraiteSpawnsAShieldmaidenOnMeleeAndAQueensguardOnRanged(Row row, int spawn) {
        // p0: 0 cerys, 1 | p1: 2; the spawn follows the leaders
        var state = Given.state().hand(0, card(CERYS_AN_CRAITE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, row);
        int spawned = state.instanceCount() - 1;
        assertEquals(spawn, state.def(spawned).id());
        assertEquals(row.zone(), state.zoneOf(spawned));
    }

    @Test
    void crachArmorsHisCrewAndTheyClashWithTheWeakestEnemyWhenPlayedBesideHim() {
        // p0: 0 crach, 1 pirate, 2 harpooner, 3 | p1: 4 (5), 5 (3) melee, 6, 7
        var state = Given.state().hand(0, card(CRACH_AN_CRAITE), card(DIMUN_PIRATE), card(WHALE_HARPOONER), unit(3, 1))
                .melee(1, unit(4, 5), unit(5, 3)).hand(1, unit(6, 9), unit(7, 9)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(state), "Pirates and Ships in hand");
        choose(state, 1);
        choose(state, 2);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(2, state.armor(1));
        assertEquals(2, state.armor(2));
        assertEquals(0, state.armor(3));
        play(state, 6, Row.RANGED);
        play(state, 1, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5), "the 3-power enemy took the Pirate's 8");
        assertEquals(7, state.power(1), "the Pirate took 3: 2 on the armor");
        assertEquals(0, state.armor(1));
        assertTrue(canUseOrder(state, 0), "two turns later the Cooldown is over, and the turn stays open");
        order(state, 0);
        choose(state, 4);
        assertEquals(4, state.power(4));
        assertEquals(2, state.cooldown(0));
    }
}
