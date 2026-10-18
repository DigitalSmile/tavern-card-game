package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.effect.Effect.Boost;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.gwent.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.ROCK_BARRAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 11 (the base set, ADR 0021). Ids: player 0's cards in the order added,
/// then player 1's.
@Tag("data")
class NeutralBaseSetCardsTest {

    private static final int ROW_MELEE_1 = new RowRef(1, Row.MELEE).code();
    private static final int ROW_RANGED_1 = new RowRef(1, Row.RANGED).code();

    // ---------------------------------------------------------------- Witchers and Vampires

    @Test
    void ciriDamagesThreeEnemiesByOne() {
        // p0: 0 ciri | p1: 1 (2), 2 (2), 3 (2) melee, 4
        var state = Given.state().hand(0, card(CIRI)).melee(1, unit(1, 2), unit(2, 2), unit(3, 2)).hand(1, unit(4, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        choose(state, 2);
        choose(state, 3);
        assertEquals(List.of(1, 1, 1), List.of(state.power(1), state.power(2), state.power(3)));
    }

    @Test
    void ciriReturnsToTheHandFromTheBoardAfterALostRoundOnly() {
        for (boolean lose : new boolean[]{true, false}) {
            // p0: 0 ciri melee, 1 | p1: 2 (power) melee, 3
            var state = Given.state().melee(0, card(CIRI)).hand(0, unit(1, 1))
                    .melee(1, unit(2, lose ? 50 : 1)).hand(1, unit(3, 1)).build();
            apply(state, new Pass());
            apply(state, new Pass());
            assertEquals(2, state.round());
            assertEquals(lose ? Zone.HAND : Zone.GRAVEYARD, state.zoneOf(0), "lost: " + lose);
        }
    }

    @Test
    void ciriInTheGraveyardStaysThereAfterALostRound() {
        // p0: 0 ciri graveyard, 1 | p1: 2 (50) melee, 3
        var state = Given.state().graveyard(0, card(CIRI)).hand(0, unit(1, 1))
                .melee(1, unit(2, 50)).hand(1, unit(3, 1)).build();
        apply(state, new Pass());
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }

    @Test
    void geraltIgniBurnsTheStrongestOnARowOfFortyOrTwentyFiveWithInitiative() {
        // p0: 0 geralt, 1 | p1: 2 (14), 3 (13) melee, 4 (30), 5 (10) ranged, 6
        var given = Given.state().hand(0, card(GERALT_IGNI), unit(1, 1)).melee(1, unit(2, 14), unit(3, 13))
                .ranged(1, unit(4, 30), unit(5, 10)).hand(1, unit(6, 1));
        var state = given.build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(ROW_MELEE_1, ROW_RANGED_1), options(state), "Initiative: 25 or more");
        choose(state, ROW_MELEE_1);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.MELEE), List.of(state.zoneOf(2), state.zoneOf(3)));

        var used = given.build();
        used.setOrderUsed(true);
        play(used, 0, Row.MELEE);
        assertEquals(List.of(ROW_RANGED_1), options(used), "40 or more");
    }

    @ParameterizedTest
    @CsvSource({"false, 1, two passes: the second destroyed nothing", "true, 2, no Initiative: one pass"})
    void regisRepeatsWithInitiativeWhileItDestroys(boolean orderUsed, int power, String why) {
        // p0: 0 regis, 1 | p1: 2 (1), 3 (1), 4 (3) melee, 5
        var state = Given.state().hand(0, card(REGIS), unit(1, 1)).melee(1, unit(2, 1), unit(3, 1), unit(4, 3))
                .hand(1, unit(5, 1)).build();
        state.setOrderUsed(orderUsed);
        play(state, 0, Row.MELEE);
        choose(state, ROW_MELEE_1);
        assertEquals(power, state.power(4), why);
    }

    @Test
    void regisHigherVampireDrainsTheBoostIgnoringArmor() {
        // p0: 0 regis (4) melee, 1 | p1: 2 (base 1, now 4, 2 armor) melee, 3
        var state = Given.state().melee(0, card(REGIS_HIGHER_VAMPIRE)).hand(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(2, 4);
        state.setArmor(2, 2);
        order(state, 0);
        choose(state, 2);
        assertEquals(List.of(1, 2, 7), List.of(state.power(2), state.armor(2), state.power(0)));
    }

    @Test
    void eskelDestroysAnEnemyWhosePrimaryCategoryIsNotInTheStartingDeck() {
        // p0: 0 eskel, 1 | p1: 2 regis (Vampire), 3 ciri (Witcher) melee, 4
        var state = Given.state().hand(0, card(ESKEL_PATHFINDER), unit(1, 1)).melee(1, card(REGIS), card(CIRI))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "Eskel brings the Witcher category");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    // ---------------------------------------------------------------- Mages

    @Test
    void trissAndYenneferUseTheRevealedUnitsPowerFromTheRangedRow() {
        // p0: 0 triss, 1 yennefer, 2 (2) melee, deck 3 (5), 4 | p1: 5 (9) melee, 6
        var state = Given.state().hand(0, card(TRISS_MERIGOLD), card(YENNEFER_DIVINATION)).melee(0, unit(2, 2))
                .deck(0, unit(3, 5)).hand(0, unit(4, 1)).melee(1, unit(5, 9)).hand(1, unit(6, 1)).build();
        var melee = state.copy();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
        play(state, 0, Row.RANGED);
        choose(state, 5);
        assertEquals(4, state.power(5));
        apply(state, new Pass());
        play(state, 1, Row.RANGED);
        choose(state, 2);
        assertEquals(7, state.power(2));
    }

    @Test
    void trissButterfliesSwapsAHandCardForAChosenUnitBoostedByThree() {
        // p0: 0 triss, 1, deck 2 (4), 3 (6) | p1: 4
        var state = Given.state().hand(0, card(TRISS_BUTTERFLIES), unit(1, 1)).deck(0, unit(2, 4), unit(3, 6))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(Zone.DECK, state.zoneOf(1));
        assertTrue(options(state).containsAll(List.of(1, 2, 3)));
        choose(state, 2);
        assertEquals(List.of(Zone.HAND, 7), List.of(state.zoneOf(2), state.power(2)));
    }

    @Test
    void stregoborMakesEachPlayerDrawAOnePowerUnitFromTheRangedRow() {
        // p0: 0 stregobor (ranged), 1, deck 2 (8) | p1: 3, deck 4 (7)
        var state = Given.state().ranged(0, card(STREGOBOR)).hand(0, unit(1, 1)).deck(0, unit(2, 8))
                .hand(1, unit(3, 1)).deck(1, unit(4, 7)).build();
        state.setTimer(0, 1);
        play(state, 1, Row.MELEE);
        assertEquals(List.of(Zone.HAND, 1, Zone.HAND, 1),
                List.of(state.zoneOf(2), state.power(2), state.zoneOf(4), state.power(4)));
    }

    @Test
    void vaedermakarChangesEveryRowEffectByOneOrThreeWithTheScepter() {
        // p0: 0 vaedermakar, 1 vaedermakar, 2 | p1: 3
        // (effects on player 0's rows: they don't tick at the opponent's turn start)
        var state = Given.state().hand(0, card(VAEDERMAKAR), card(VAEDERMAKAR), unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        state.setRowEffect(0, Row.RANGED, Optional.of(RowEffect.FOG), 1);
        var ranged = state.copy();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3, 2), List.of(state.rowEffectTurns(0, Row.MELEE), state.rowEffectTurns(0, Row.RANGED)));
        play(ranged, 0, Row.RANGED);
        assertEquals(1, ranged.rowEffectTurns(0, Row.MELEE));
        assertEquals(Optional.empty(), ranged.rowEffect(0, Row.RANGED), "1 turn less: ended");

        // p0: 0 vaedermakar, 1 scepter (melee), 2 | p1: 3
        var scepter = Given.state().hand(0, card(VAEDERMAKAR)).melee(0, card(SCEPTER_OF_STORMS)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        scepter.setRowEffect(0, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(scepter, 0, Row.MELEE);
        assertEquals(5, scepter.rowEffectTurns(0, Row.RANGED));
    }

    @Test
    void sunsetWanderersWalkRightAndJoinTheBoardFromTheEndOfTheHand() {
        // p0: 0 wanderers, 1, 2 | p1: 3, 4
        var walking = Given.state().turnOf(1).hand(0, card(SUNSET_WANDERERS), unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(walking, 3, Row.MELEE);
        assertEquals(List.of(1, 0, 2), Arrays.stream(walking.cards(0, Zone.HAND)).boxed().toList());
        assertEquals(2, walking.power(0));

        // p0: 0, 1 wanderers, deck 2 | p1: 3
        var arriving = Given.state().hand(0, unit(0, 1), card(SUNSET_WANDERERS)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(arriving, 0, Row.MELEE);
        assertTrue(arriving.zoneOf(1).isRow(), "no card to its right at the end of the turn");
        assertEquals(Zone.HAND, arriving.zoneOf(2), "then draw");
    }

    @Test
    void sunsetWanderersStartLeftmostInTheHand() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 24; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.add(card(SUNSET_WANDERERS));
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        for (long seed = 1; seed <= 5; seed++) {
            var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck, deck)).state();
            assertEquals(24, state.cardAt(0, Zone.HAND, 0), "seed " + seed);
        }
    }

    @Test
    void scepterOfStormsPlaysAWeatherAndLengthensAnEnemyRowEffect() {
        // p0: 0 scepter, 1 | p1: 2
        var state = Given.state().hand(0, card(SCEPTER_OF_STORMS), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(3, options(state).size());
        choose(state, BITING_FROST);
        choose(state, ROW_MELEE_1);
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.MELEE));

        // p0: 0 scepter (ranged), 1 | p1: 2
        var board = Given.state().ranged(0, card(SCEPTER_OF_STORMS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        board.setCharges(0, 1);
        board.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.RAIN), 2);
        order(board, 0);
        assertEquals(List.of(ROW_RANGED_1), options(board), "rows with an effect");
        choose(board, ROW_RANGED_1);
        assertEquals(3, board.rowEffectTurns(1, Row.RANGED));
    }

    @Test
    void operatorSpawnsABronzeHandUnitOnBothSides() {
        // p0: 0 operator, 1 (3) bronze, 2 gold | p1: 3
        var state = Given.state().hand(0, card(OPERATOR), unit(1, 3),
                unit(2, 5, Faction.NORTHERN_REALMS, CardColor.GOLD, 9)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(1, state.def(state.cardAt(0, Zone.RANGED, 1)).id());
        assertEquals(1, state.def(state.cardAt(1, Zone.RANGED, 0)).id());
        assertEquals(Zone.HAND, state.zoneOf(1), "the hand card stays");
    }

    // ---------------------------------------------------------------- Dragons

    /// The game-start Boost the card's script queues for `self`.
    private static List<Effect> gameStart(GameState state, int cardId, int self) {
        var out = new ArrayList<Effect>();
        REGISTRY.find(cardId).orElseThrow().ability(Trigger.GAME_START).orElseThrow()
                .run(new EffectContext(state, self, 0, Zone.DECK, out));
        return out;
    }

    @Test
    void lineageBoostsByTheDragonsInTheStartingDeck() {
        // p0: deck 0 villentretenmerth, 1 ocvist, 2 saesenthessis, 3 | p1: 4
        var state = Given.state().deck(0, card(VILLENTRETENMERTH), card(OCVIST), card(SAESENTHESSIS_BLAZE), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        assertEquals(List.of(new Boost(0, 0, 3)), gameStart(state, VILLENTRETENMERTH, 0));
        assertEquals(List.of(new Boost(2, 2, 3)), gameStart(state, SAESENTHESSIS_BLAZE, 2));
    }

    @Test
    void villentretenmerthBurnsTheStrongestExceptAlliedDragons() {
        // p0: 0 villentretenmerth (melee), 1 ocvist (melee, 12), 2 | p1: 3 (8), 4 (8) melee, 5
        var state = Given.state().melee(0, card(VILLENTRETENMERTH), card(OCVIST)).hand(0, unit(2, 1))
                .melee(1, unit(3, 8), unit(4, 8)).hand(1, unit(5, 1)).build();
        state.setPower(1, 12);
        state.setTimer(0, 1);
        play(state, 2, Row.RANGED);
        assertEquals(List.of(Zone.MELEE, Zone.GRAVEYARD, Zone.GRAVEYARD),
                List.of(state.zoneOf(1), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void myrgtabrakkeTakesItsLineageAsChargesAndDrawsADragon() {
        // p0: 0 myrgtabrakke, 1, deck 2 ocvist, 3 | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(MYRGTABRAKKE), unit(1, 1)).deck(0, card(OCVIST), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCounter(0, 2);
        play(state, 0, Row.MELEE);
        assertEquals(2, state.charges(0));
        assertEquals(Zone.HAND, state.zoneOf(2), "the Dragon, not the top card");
        choose(state, 1);
        assertEquals(1, state.cardAt(0, Zone.DECK, 0), "to the bottom");
    }

    @Test
    void ocvistBringsCataclysmAndHitsEveryEnemyOnItsTimer() {
        // p0: 0 ocvist, 1, 2 | p1: 3 (5), 4 (5) melee, 5, 6
        var state = Given.state().hand(0, card(OCVIST), unit(1, 1), unit(2, 1)).melee(1, unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.RANGED));
        assertEquals(1, state.rowEffectTurns(1, Row.RANGED), "2 turns, one gone at the opponent's turn start");
        state.setTimer(0, 1);
        play(state, 5, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(List.of(4, 4), List.of(state.power(3), state.power(4)));
    }

    @Test
    void saesenthessisGrowsInTheHandWhenEnemiesAreDestroyedDuringTheTurn() {
        // p0: 0 saesenthessis, 1 enraged ifrit | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(SAESENTHESSIS_BLAZE), card(ENRAGED_IFRIT)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(2, state.power(0));
    }

    // ---------------------------------------------------------------- Constructs

    @Test
    void constructsCountTheConstructsPlayedBefore() {
        // p0: 0 enraged, 1 primordial, graveyard 2 colossal, 3 frenzied | p1: 4 (20) melee, 5
        var state = Given.state().hand(0, card(ENRAGED_IFRIT), card(PRIMORDIAL_DAO))
                .graveyard(0, card(COLOSSAL_IFRIT), card(FRENZIED_DAO)).melee(1, unit(4, 20)).hand(1, unit(5, 1)).build();
        var primordial = state.copy();
        play(state, 0, Row.MELEE);
        choose(state, 4);
        assertEquals(20 - 7, state.power(4));
        play(primordial, 1, Row.MELEE);
        assertEquals(11, primordial.power(1));
        assertTrue(primordial.hasStatus(1, Status.SHIELD));
    }

    @Test
    void colossalIfritDamagesThreeAdjacentEnemies() {
        // p0: 0 ifrit (melee), graveyard 1 enraged, 2 | p1: 3, 4, 5, 6 (5) melee, 7
        var state = Given.state().melee(0, card(COLOSSAL_IFRIT)).graveyard(0, card(ENRAGED_IFRIT)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5), unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 4);
        assertEquals(List.of(4, 4, 4, 5), List.of(state.power(3), state.power(4), state.power(5), state.power(6)));
        assertEquals(3, state.cooldown(0));
    }

    @Test
    void frenziedDaoPlaysRockBarragesOrMovesAnEnemy() {
        // p0: 0 frenzied, deck 1 barrage, 2 barrage, graveyard 3 enraged | p1: 4 (9), 5 (9) melee, 6
        var state = Given.state().hand(0, card(FRENZIED_DAO)).deck(0, card(ROCK_BARRAGE), card(ROCK_BARRAGE))
                .graveyard(0, card(ENRAGED_IFRIT)).melee(1, unit(4, 9), unit(5, 9)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 4);
        choose(state, 5);
        assertEquals(List.of(5, 5), List.of(state.power(4), state.power(5)), "two Rock Barrages");

        // p0: 0 frenzied, 1 | p1: 2 (9) melee, 3
        var none = Given.state().hand(0, card(FRENZIED_DAO), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(none, 0, Row.MELEE);
        choose(none, 2);
        assertEquals(Zone.RANGED, none.zoneOf(2));
    }

    // ---------------------------------------------------------------- other units

    @Test
    void roachFollowsAGoldCard() {
        // p0: 0 ciri, 1, deck 2 roach | p1: 3
        var state = Given.state().hand(0, card(CIRI), unit(1, 1)).deck(0, card(ROACH)).hand(1, unit(3, 1)).build();
        var bronze = state.copy();
        play(state, 0, Row.MELEE);
        assertTrue(state.zoneOf(2).isRow());
        play(bronze, 1, Row.MELEE);
        assertEquals(Zone.DECK, bronze.zoneOf(2));
    }

    @Test
    void irisVonEverecBoostsTheDeckFromTheGraveyardAndLeaves() {
        // p0: graveyard 0 iris, 1, deck 2 (3) | p1: 3
        var state = Given.state().graveyard(0, card(IRIS_VON_EVEREC)).hand(0, unit(1, 1)).deck(0, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(2));
        assertEquals(Zone.BANISHED, state.zoneOf(0));
    }

    @Test
    void irisCompanionsDrawsAChoiceAndDiscardsRandomlyOrByChoiceWithIris() {
        // p0: 0 companions, 1, 2 iris, deck 3 | p1: 4
        var state = Given.state().hand(0, card(IRIS_COMPANIONS), unit(1, 1), card(IRIS_VON_EVEREC)).deck(0, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        var random = state.copy();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(List.of(1, 2, 3), options(state), "Iris in hand: a choice");
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));

        random.moveCard(2, 0, Zone.GRAVEYARD);
        play(random, 0, Row.MELEE);
        choose(random, 3);
        assertEquals(1, random.zoneSize(0, Zone.HAND), "one card discarded at random");
    }

    @Test
    void ihuarraquaxMakesEachPlayerSummonTheirHighestOrLowestProvisionUnit() {
        // p0: 0 ihuarraquax, 1, deck 2 (4), 3 (gold 9) | p1: 4, deck 5 (gold 10), 6 (4)
        var given = Given.state().hand(0, card(IHUARRAQUAX), unit(1, 1))
                .deck(0, unit(2, 2), unit(3, 3, Faction.NEUTRAL, CardColor.GOLD, 9))
                .hand(1, unit(4, 1)).deck(1, unit(5, 5, Faction.NEUTRAL, CardColor.GOLD, 10), unit(6, 6));
        var state = given.build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(state.zoneOf(3), state.zoneOf(5)));
        assertEquals(1, state.sideOf(5));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(ranged.zoneOf(2), ranged.zoneOf(6)));
    }

    @Test
    void angoulemeCopiesAnArtifactOfTheOpponentsDeckOrGrows() {
        // p0: 0 angouleme | p1: deck 1 black blood, 2
        var state = Given.state().hand(0, card(ANGOULEME)).deck(1, card(BLACK_BLOOD)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(BLACK_BLOOD), options(state));
        choose(state, BLACK_BLOOD);
        choose(state, Row.RANGED.ordinal());
        assertEquals(BLACK_BLOOD, state.def(state.cardAt(0, Zone.RANGED, 0)).id());

        var none = Given.state().hand(0, card(ANGOULEME)).hand(1, unit(1, 1)).build();
        play(none, 0, Row.MELEE);
        assertEquals(9, none.power(0));
    }

    @Test
    void dopplerCountsPrimaryCategoriesInTheHand() {
        // p0: 0 doppler, 1 regis, 2 regis vampire, 3 ciri | p1: 4
        var given = Given.state().hand(0, card(DOPPLER), card(REGIS), card(REGIS_HIGHER_VAMPIRE), card(CIRI))
                .hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        choose(melee, 1);
        assertEquals(4, melee.power(0), "two Vampires");
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(4, ranged.power(0), "Vampire and Witcher");
    }

    // ---------------------------------------------------------------- specials and artifacts

    @Test
    void decoyShufflesAnAllyBackAndPlaysTheTopUnit() {
        // p0: 0 decoy, 1, 2 (4) melee, deck 3 (6) | p1: 4
        var state = Given.state().hand(0, card(DECOY), unit(1, 1)).melee(0, unit(2, 4)).deck(0, unit(3, 6))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.DECK, state.zoneOf(2));
        assertTrue(state.pendingChoice().isPresent(), "the top unit asks for a row");
    }

    @Test
    void commandersHornBoostsFiveAdjacentUnitsAndBronzeOnesNextToGolds() {
        // p0: 0 horn, 1, 2 ciri, 3, 4, 5, 6 melee | p1: 7
        var state = Given.state().hand(0, card(COMMANDERS_HORN))
                .melee(0, unit(1, 1), card(CIRI), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1)).hand(1, unit(7, 1))
                .build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(4, 8, 4, 3, 3, 1), List.of(state.power(1), state.power(2), state.power(3), state.power(4),
                state.power(5), state.power(6)));
    }

    @Test
    void bekkersDarkMirrorPunishesBoostsAndHealsDamageTwice() {
        // p0: 0 mirror, 1 mirror, 2 | p1: 3 (base 4, now 7), 4 (base 5, now 2) melee, 5
        var state = Given.state().hand(0, card(BEKKERS_DARK_MIRROR), card(BEKKERS_DARK_MIRROR), unit(2, 1))
                .melee(1, unit(3, 4), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setPower(3, 7);
        state.setPower(4, 2);
        special(state, 0);
        choose(state, 3);
        assertEquals(1, state.power(3));
        apply(state, new Pass());
        special(state, 1);
        choose(state, 4);
        assertEquals(8, state.power(4));
    }

    @Test
    void wyvernScaleShieldShieldsAnAllyThenTheNextUnitFromTheGraveyard() {
        // p0: 0 shield, 1 (2) melee, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(WYVERN_SCALE_SHIELD)).melee(0, unit(1, 2)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        special(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertTrue(state.hasStatus(1, Status.SHIELD));
        play(state, 3, Row.MELEE);
        assertFalse(state.hasStatus(3, Status.SHIELD), "the opponent's unit");
        play(state, 2, Row.MELEE);
        assertTrue(state.hasStatus(2, Status.SHIELD));
        assertEquals(Zone.BANISHED, state.zoneOf(0));
    }

    @Test
    void sihilKillsPlaysABronzeCardReturnsAndGrowsWithInitiative() {
        // p0: 0 sihil, 1 (3) bronze | p1: 2 (1) melee, 3
        var state = Given.state().hand(0, card(SIHIL), unit(1, 3)).melee(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.HAND, state.zoneOf(0));
        assertEquals(1, state.counter(0), "Initiative: +1 damage");
    }

    @Test
    void sihilBecomesMasterfulAtThreeDamage() {
        // p0: 0 sihil, 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(SIHIL), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        state.setCounter(0, 2);
        special(state, 0);
        choose(state, 2);
        assertEquals(6, state.power(2));
        assertEquals(MASTERFUL_SIHIL, state.def(0).id());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "no kill: it stays in the graveyard");
    }

    @Test
    void masterfulSihilDamagesPlaysABronzeCardAndReturns() {
        // p0: 0 masterful, 1 (2) bronze | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(MASTERFUL_SIHIL), unit(1, 2)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(6, Zone.MELEE, Zone.HAND), List.of(state.power(2), state.zoneOf(1), state.zoneOf(0)));
    }

    @Test
    void masterfulSihilStaysInTheGraveyardWithoutABronzeCardToPlay() {
        // p0: 0 masterful, 1 (gold) | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(MASTERFUL_SIHIL), unit(1, 2, Faction.NORTHERN_REALMS, CardColor.GOLD, 9))
                .melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(List.of(6, Zone.GRAVEYARD), List.of(state.power(2), state.zoneOf(0)));
    }

    @Test
    void blackBloodDestroysTheNextBoostedEnemyAndItself() {
        // p0: 0 black blood (ranged), 1 nilfgaardian knight | p1: 2 (3) melee, 3
        var state = Given.state().ranged(0, card(BLACK_BLOOD)).hand(0, card(NILFGAARDIAN_KNIGHT)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(0)));
    }
}
