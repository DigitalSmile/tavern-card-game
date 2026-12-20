package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.MOON_DUST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.THAW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.UNDYING_THIRST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.PIERCING_MISSILE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.PACT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.WILL_O_THE_WISP;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.LEO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.WITCHER_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.STANDARD_BEARER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralBaseSetCards] (the base set, ADR 0021). Ids: player 0's cards in the order added, then player 1's.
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

    @Test
    void geraltDestroysAnEnemyWithNineOrMorePower() {
        // p0: 0 geralt, 1 | p1: 2 (9), 3 (8), 4
        var state = Given.state().hand(0, card(GERALT_OF_RIVIA), unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 8)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void yenneferDamagesEveryHighestEnemyEachTurn() {
        // p0: 0 yennefer, 1, 2 | p1: 3 (5), 4 (5), 5 (2), 6, 7
        var state = Given.state().hand(0, card(YENNEFER_CONJURER), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 2)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(4, 4, 2), List.of(state.power(3), state.power(4), state.power(5)));
        assertFalse(canUseOrder(state, 0), "cooldown 1");
    }

    @Test
    void cyprianBanishesAUnitWithFourOrLessPower() {
        var state = Given.state().hand(0, card(CYPRIAN_WILEY), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void gaunterDoomsThenDestroysTheDoomed() {
        // p0: 0 gaunter, 1, 2 | p1: 3, 4, 5
        var state = Given.state().hand(0, card(GAUNTER_ODIMM), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.DOOMED));
        play(state, 4, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.BANISHED, state.zoneOf(3), "Doomed units are banished when destroyed");
    }

    @Test
    void wolfPackCountsTheOtherAlliesOnItsRow() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).ranged(0, unit(3, 1))
                .hand(0, card(WOLF_PACK), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(3, state.power(3));
    }

    @Test
    void dorregarayLocksAUnit() {
        var state = Given.state().hand(0, card(DORREGARAY_OF_VOLE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void scoutMovesAUnitToItsOtherRow() {
        var state = Given.state().hand(0, card(SCOUT), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void tremorsAndTalismanHitEveryUnitOfOneSide() {
        // p0: 0 tremors, 1 talisman, 2 (2) | p1: 3 (2), 4 (1), 5
        var state = Given.state().hand(0, card(STAMMELFORDS_TREMORS), card(BONE_TALISMAN)).melee(0, unit(2, 2))
                .melee(1, unit(3, 2), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        assertEquals(1, state.power(3));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        play(state, 5, Row.MELEE);
        special(state, 1);
        assertEquals(3, state.power(2));
    }

    @Test
    void thunderRockslideAndMissileDamage() {
        // p0: 0 thunder, 1 rockslide, 2 missile, 3 | p1: 4 (20, armor 3), 5, 6, 7
        var state = Given.state().hand(0, card(ALZURS_THUNDER), card(BEKKERS_ROCKSLIDE), card(PIERCING_MISSILE),
                unit(3, 1)).melee(1, unit(4, 20)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        state.setArmor(4, 3);
        special(state, 0);
        choose(state, 4);
        assertEquals(List.of(0, 18), List.of(state.armor(4), state.power(4)));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(10, state.power(4));
        play(state, 6, Row.MELEE);
        state.setArmor(4, 5);
        special(state, 2);
        choose(state, 4);
        assertEquals(List.of(5, 6), List.of(state.armor(4), state.power(4)), "ignores armor");
    }

    @Test
    void swallowPactAndWillOTheWisp() {
        // p0: 0 swallow, 1 pact, 2 wisp, 3 (2) | p1: 4 (5), 5, 6, 7
        var state = Given.state().hand(0, card(SWALLOW), card(PACT), card(WILL_O_THE_WISP)).melee(0, unit(3, 2))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(8, state.power(3));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(11, state.power(4));
        assertTrue(state.hasStatus(4, Status.DOOMED));
        play(state, 6, Row.MELEE);
        special(state, 2);
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(Zone.BANISHED, state.zoneOf(4));
    }

    @Test
    void shacklesWolfsbaneAndSpores() {
        // p0: 0 shackles, 1 wolfsbane, 2 spores | p1: 3 (9), 4, 5, 6
        var state = Given.state().hand(0, card(DIMERITIUM_SHACKLES), card(WOLFSBANE), card(SPORES))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.LOCK));
        assertEquals(6, state.power(3));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(1, state.power(3));
        play(state, 5, Row.MELEE);
        special(state, 2);
        choose(state, 3);
        assertEquals(9, state.power(3), "reset to base power");
    }

    @Test
    void arachasVenomAlsoHitsTheNeighboursOfItsVictim() {
        var state = Given.state().hand(0, card(ARACHAS_VENOM), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 3), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(1, 3), List.of(state.power(2), state.power(4)));
    }

    @Test
    void arachasVenomDoesNothingMoreWithoutAKill() {
        var state = Given.state().hand(0, card(ARACHAS_VENOM), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 9), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(4, 6, 6), List.of(state.power(2), state.power(3), state.power(4)));
    }

    @Test
    void vigosMuzzleLocksAndSeizesAUnitWithSixOrLessPower() {
        // p0: 0 muzzle, 1 | p1: 2 (6), 3 (7), 4
        var state = Given.state().hand(0, card(VIGOS_MUZZLE), unit(1, 1)).melee(1, unit(2, 6), unit(3, 7))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertTrue(state.hasStatus(2, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void eskelSummonsVesemirAndLambertWithAdrenaline() {
        // p0: 0 eskel, 1, 2 hand; deck 3 vesemir, 4 lambert | p1: 5
        var state = Given.state().hand(0, card(ESKEL), unit(1, 1), unit(2, 1)).deck(0, card(VESEMIR), card(LAMBERT))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void lambertSummonsNobodyWithAFullerHand() {
        // p0: 0 lambert, 1-5 hand; deck 6 eskel | p1: 7
        var state = Given.state().hand(0, card(LAMBERT), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .deck(0, card(ESKEL)).hand(1, unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.DECK, state.zoneOf(6));
    }

    @Test
    void vesemirSummonsTheOthers() {
        var state = Given.state().hand(0, card(VESEMIR)).deck(0, card(ESKEL), card(LAMBERT)).hand(1, unit(5, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(3, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void clearSkiesBoostsAnAlliedRow() {
        // p0: 0 skies, 1 (1), 2 (2) melee | p1: 3 (1) melee, 4
        var state = Given.state().hand(0, card(CLEAR_SKIES)).melee(0, unit(1, 1), unit(2, 2)).melee(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(row(0, Row.MELEE), row(0, Row.RANGED)), options(state));
        choose(state, row(0, Row.MELEE));
        assertEquals(List.of(2, 3, 1), powers(state, 1, 2, 3));
    }

    @Test
    void adrenalineRushNeedsAnEmptyRow() {
        // p0: 0 rush, 1 rush, 2 (1) melee, 3 (1) ranged, 4 (1) ranged | p1: 5, 6
        var state = Given.state().hand(0, card(ADRENALINE_RUSH), card(ADRENALINE_RUSH)).melee(0, unit(2, 1))
                .ranged(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(9, state.power(2));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(1, state.power(3));
    }

    @Test
    void epidemicDestroysAFourProvisionUnit() {
        // TestCards units cost 4 provisions; Harness scripted units have their real cost
        var state = Given.state().hand(0, card(EPIDEMIC), unit(1, 1)).melee(1, unit(2, 9), card(LEO))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void lacerateDamagesEveryUnitOnARow() {
        var state = Given.state().hand(0, card(LACERATE), unit(1, 1)).melee(1, unit(2, 3), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(4, options(state).size());
        choose(state, row(1, Row.MELEE));
        assertEquals(1, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void rockBarrageDamagesAndMoves() {
        var state = Given.state().hand(0, card(ROCK_BARRAGE), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        assertEquals(5, state.power(2));
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void yenneferDamagesFromMeleeAndBoostsFromRanged() {
        var melee = Given.state().hand(0, card(YENNEFER_OF_VENGERBERG), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 3), powers(melee, 0, 2, 3));
        var ranged = Given.state().hand(0, card(YENNEFER_OF_VENGERBERG), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 7, 7), powers(ranged, 0, 2, 3));
    }

    @Test
    void zoltanPlaysDudaAgitatorFromMelee() {
        // p0: 0 zoltan, 1 | p1: 2 (3) melee, 3
        var state = Given.state().hand(0, card(ZOLTAN_SCOUNDREL), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        int duda = state.instanceCount() - 1;
        assertEquals(DUDA_AGITATOR, state.def(duda).id());
        choose(state, row(1, Row.MELEE));
        assertEquals(2, state.power(2));
        assertEquals(Zone.BANISHED, state.zoneOf(duda), "Doomed");
    }

    @Test
    void zoltanPlaysDudaCompanionFromRanged() {
        var state = Given.state().hand(0, card(ZOLTAN_SCOUNDREL), unit(1, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, row(0, Row.RANGED));
        assertEquals(5, state.power(0));
    }

    @Test
    void caretakerPurifiesWithItsCooldownOrder() {
        var state = Given.state().hand(0, card(CARETAKER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void korathiHeatwaveBanishesAUnit() {
        var state = Given.state().hand(0, card(KORATHI_HEATWAVE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void aguaraLocksFromMeleeAndUnlocksFromRanged() {
        var melee = Given.state().hand(0, card(AGUARA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertTrue(melee.hasStatus(2, Status.LOCK));
        var ranged = Given.state().hand(0, card(AGUARA), unit(1, 1)).melee(0, unit(2, 5)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertFalse(ranged.hasStatus(2, Status.LOCK));
    }

    @Test
    void nivellenMovesAWholeEnemyRow() {
        var state = Given.state().hand(0, card(NIVELLEN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, row(1, Row.MELEE));
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(2), state.zoneOf(3)));
    }

    @Test
    void lambertSwordmasterHitsEveryEnemyCopy() {
        // p1: 2 and 3 are copies (card id 7), 4 is not
        var state = Given.state().hand(0, card(LAMBERT_SWORDMASTER), unit(1, 1))
                .melee(1, unit(7, 5), unit(7, 5), unit(8, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(3, 3, 5), powers(state, 2, 3, 4));
    }

    @Test
    void germainPiquantSurroundsHimselfWithCows() {
        var state = Given.state().hand(0, card(GERMAIN_PIQUANT), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        var row = Arrays.stream(state.cards(0, Zone.MELEE)).map(id -> state.def(id).id()).boxed().toList();
        assertEquals(List.of(COW, COW, GERMAIN_PIQUANT, COW, COW), row);
        play(state, 2, Row.MELEE);
        order(state, 0);
        assertEquals(6, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void dandelionVaingloryDestroysABeast() {
        // p1: 2 aguara (Beast), 3 (no category)
        var state = Given.state().hand(0, card(DANDELION_VAINGLORY), unit(1, 1)).melee(1, card(AGUARA), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void tokensAreDoomed() {
        for (int token : List.of(COW, WITCHER_STUDENT)) {
            var state = Given.state().hand(0, card(token), unit(1, 1)).hand(1, unit(2, 1)).build();
            play(state, 0, Row.MELEE);
            assertTrue(state.hasStatus(0, Status.DOOMED));
        }
    }

    @Test
    void thunderboltBoostsOnDeployAndWithItsOrder() {
        // p0: 0 thunderbolt, 1 (1) melee, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(THUNDERBOLT)).melee(0, unit(1, 1)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(4, state.power(1));
        assertEquals(4, state.score(0), "an artifact has no power");
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void petrisPhilterBoostsThenGivesZeal() {
        var state = Given.state().hand(0, card(PETRIS_PHILTER)).melee(0, unit(1, 1)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertEquals(4, state.power(1));
        assertTrue(state.hasStatus(1, Status.ZEAL));
    }

    @Test
    void garrisonPlaysACopyOfAStartingDeckSoldier() {
        // p0: 0 garrison, 1 standard bearer (deck), 2 (hand) | p1: 3, 4
        var state = Given.state().hand(0, card(GARRISON)).deck(0, card(STANDARD_BEARER)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(STANDARD_BEARER), options(state));
        choose(state, STANDARD_BEARER);
        choose(state, Row.MELEE.ordinal());
        int copy = state.instanceCount() - 1;
        assertEquals(STANDARD_BEARER, state.def(copy).id());
        assertEquals(Zone.DECK, state.zoneOf(1), "a copy, not the deck card");
    }

    @Test
    void mandrakeResetsAUnit() {
        var state = Given.state().hand(0, card(MANDRAKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        state.setPower(2, 9);
        special(state, 0);
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void gloriousHuntDestroysTheHighestBasePower() {
        var state = Given.state().hand(0, card(GLORIOUS_HUNT), unit(1, 1)).melee(0, unit(2, 2))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1)).build();
        state.setPower(2, 20);
        special(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    @Test
    void scorchDestroysAllHighestWithInitiative() {
        var state = Given.state().hand(0, card(SCORCH), unit(1, 1)).melee(0, unit(2, 9)).melee(1, unit(3, 9), unit(4, 2))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.MELEE),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void blizzardDestroysOnlyOneLowestAfterAnOrder() {
        // p0: 0 blizzard, 1 thunderbolt (melee, artifact with order), 2 (5) melee | p1: 3 (1), 4 (1) melee, 5
        var state = Given.state().hand(0, card(BLIZZARD)).melee(0, card(THUNDERBOLT), unit(2, 5))
                .melee(1, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 2);
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.MELEE), List.of(state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void necromancyPlaysABronzeUnitFromTheGraveyardDoomed() {
        var state = Given.state().hand(0, card(NECROMANCY), unit(1, 1)).graveyard(0, unit(2, 4)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void renewAndBlueDreamPickTheirGraveyards() {
        var renew = Given.state().hand(0, card(RENEW), unit(1, 1)).graveyard(0, unit(2, 4)).graveyard(1, unit(3, 4))
                .hand(1, unit(4, 1)).build();
        special(renew, 0);
        assertEquals(List.of(2), options(renew));
        var dream = Given.state().hand(0, card(HANMARVYNS_BLUE_DREAM), unit(1, 1)).graveyard(0, unit(2, 4))
                .graveyard(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        special(dream, 0);
        assertEquals(List.of(3), options(dream));
        choose(dream, 3);
        choose(dream, Row.RANGED.ordinal());
        assertEquals(0, dream.sideOf(3));
    }

    @Test
    void avallachPlaysAnArtifactFromTheDeck() {
        var state = Given.state().hand(0, card(AVALLACH_SAGE)).deck(0, card(THUNDERBOLT)).melee(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
        choose(state, 2);
        assertEquals(4, state.power(2));
    }

    @Test
    void duduBecomesABaseCopyOfAnEnemy() {
        var state = Given.state().hand(0, card(DUDU), unit(1, 1)).melee(1, card(LEO)).hand(1, unit(3, 1)).build();
        state.setPower(2, 9);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(LEO, state.def(0).id());
        assertEquals(4, state.power(0));
    }

    @Test
    void prizeWinningCowBecomesChort() {
        var state = Given.state().melee(0, card(PRIZE_WINNING_COW)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(CHORT, state.def(0).id());
        assertEquals(10, state.power(0));
    }

    @Test
    void unicornPlaysChironexFromTheHandAndDraws() {
        // p0: 0 unicorn, 1 chironex (hand), 2 (1) melee; deck 3 | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(UNICORN), card(CHIRONEX)).melee(0, unit(2, 1)).deck(0, unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(4, state.power(2));
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertEquals(3, state.power(4), "Unicorn is on the board: Chironex damages by 6");
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void carloVareseCountsTheHand() {
        var state = Given.state().hand(0, card(CARLO_VARESE), unit(1, 1), unit(2, 1)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(7, state.power(3));
    }

    @Test
    void vesemirMentorBoostsWitchersEverywhereWithAdrenaline() {
        // p0: 0 vesemir, 1 leo (melee), 2 leo (hand), 3 leo (deck) | p1: 4
        var state = Given.state().hand(0, card(VESEMIR_MENTOR)).melee(0, card(LEO)).hand(0, card(LEO)).deck(0, card(LEO))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(4, 5, 5, 5), powers(state, 0, 1, 2, 3));
    }

    @Test
    void geraltYrdenResetsARow() {
        var state = Given.state().hand(0, card(GERALT_YRDEN), unit(1, 1), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 2), unit(5, 3)).hand(1, unit(6, 1)).build();
        state.setPower(4, 7);
        state.setPower(5, 1);
        play(state, 0, Row.MELEE);
        assertEquals(4, options(state).size());
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(List.of(2, 3), powers(state, 4, 5));
    }

    @Test
    void ciriNovaNeedsACheapDeck() {
        var cheap = Given.state().hand(0, card(CIRI_NOVA), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(cheap, 0, Row.MELEE);
        assertTrue(cheap.hasStatus(0, Status.RESILIENCE) && cheap.hasStatus(0, Status.SHIELD)
                && cheap.hasStatus(0, Status.VEIL));
        var expensive = Given.state().hand(0, card(CIRI_NOVA), card(GERALT_YRDEN)).hand(1, unit(2, 1)).build();
        play(expensive, 0, Row.MELEE);
        assertFalse(expensive.hasStatus(0, Status.SHIELD));
    }

    @Test
    void geraltProfessionalPingsThreeAndExecutesMultiplesOfThree() {
        // p0: 0 geralt, 1 leo (melee) | p1: 2 (9), 3 (5), 4 (5) melee, 5
        var state = Given.state().hand(0, card(GERALT_PROFESSIONAL)).melee(0, card(LEO))
                .melee(1, unit(2, 9), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(8, 4, 4), powers(state, 2, 3, 4));
        assertTrue(state.hasStatus(0, Status.ZEAL), "another Witcher is on the board");
        state.setPower(3, 6);
        order(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "6 is a multiple of 3: destroyed");
    }

    @Test
    void dandelionPoetDrawsThenPlaysACard() {
        // p0: 0 dandelion; deck 1 leo | p1: 2
        var state = Given.state().hand(0, card(DANDELION_POET)).deck(0, card(LEO)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
    }

    @Test
    void raghNarRoogFloodsTheEnemyRowsAndProgressesWithGoldUnits() {
        // p0: 0 ragh nar roog, 1 geralt, 2 geralt | p1: 3 (12) melee, 4, 5
        var state = Given.state().hand(0, card(RAGH_NAR_ROOG), card(GERALT_OF_RIVIA), card(GERALT_OF_RIVIA))
                .melee(1, unit(3, 12)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.MELEE));
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.RANGED));
        play(state, 4, Row.MELEE);
        int before = state.power(3);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.counter(0));
        assertTrue(state.power(3) <= before - 5, "Chapter 1: damage by 5 (then Cataclysm may tick)");
    }

    @Test
    void trialOfTheGrassesMakesAWitcherOrSparesOne() {
        // p0: 0 trial, 1 trial, 2 | p1: 3 (9) melee, 4 geralt (melee), 5, 6
        var state = Given.state().hand(0, card(TRIAL_OF_THE_GRASSES), card(TRIAL_OF_THE_GRASSES), unit(2, 1))
                .melee(1, unit(3, 9), card(GERALT_OF_RIVIA)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(13, state.power(3));
        assertTrue(state.hasCategory(3, "Witcher"));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(13, state.power(4), "a Witcher takes no damage");
        assertFalse(state.infused(4));

        // p0: 0 trial | p1: 1 (4) melee
        var weak = Given.state().hand(0, card(TRIAL_OF_THE_GRASSES), unit(2, 1)).melee(1, unit(3, 4)).hand(1, unit(4, 1))
                .build();
        special(weak, 0);
        choose(weak, 2);
        assertFalse(weak.zoneOf(2).isRow(), "6 damage destroyed it before the power was set");
    }

    @Test
    void taintedAleHurtsWhoeverBoostsTheTarget() {
        // p0: 0 ale (melee), 1 swallow, 2 | p1: 3 (8) melee, 4, 5
        var state = Given.state().melee(0, card(TAINTED_ALE)).hand(0, card(SWALLOW), unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 3);
        assertEquals(6, state.power(3));
        assertTrue((state.infusions(3) & 1 << Infusions.BOOST_PAIN) != 0);
        special(state, 1);
        choose(state, 3);
        assertEquals(11, state.power(3), "boost 6, then the infusion's 1 damage");
    }

    @Test
    void johnnyAndSarahReactToOwnSpecials() {
        // p0: 0 johnny, 1 sarah (board), 2 swallow, 3 | p1: 4 (5) board, 5
        var state = Given.state().melee(0, card(JOHNNY), card(SARAH)).hand(0, card(SWALLOW), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 2);
        choose(state, 4);
        assertEquals(9, state.power(4), "Swallow +6, Johnny -2 (the only enemy)");
        assertEquals(12, state.power(0) + state.power(1), "Sarah boosted one of the two by 2");
    }

    @Test
    void peasantMilitiaCountsOnlyUnitsWithDeploy() {
        // p0: 0 militia (board), 1 ballista (deploy), 2 vanilla, 3 | p1: 4 (5), 5, 6
        var state = Given.state().melee(0, card(PEASANT_MILITIA)).hand(0, card(BALLISTA), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 4);
        assertEquals(5, state.power(0));
        play(state, 5, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0), "no Deploy keyword");
    }

    @Test
    void doubleCrossAndMarchingOrdersPlayTheExtremeUnitsFromTheDeck() {
        // p0: 0 double-cross, 1 marching orders, 2 | deck 3 (2), 4 (9), 5 (1) | p1: 6, 7
        var state = Given.state().hand(0, card(ALZURS_DOUBLE_CROSS), card(MARCHING_ORDERS), unit(2, 1))
                .deck(0, unit(3, 2), unit(4, 9), unit(5, 1)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(4));
        play(state, 6, Row.MELEE);
        special(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(5));
    }

    @Test
    void royalDecreeLetsThePlayerPickAnyDeckUnit() {
        var state = Given.state().hand(0, card(ROYAL_DECREE), unit(1, 1)).deck(0, unit(2, 2), card(SWALLOW), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state), "units only");
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    @Test
    void ciriDrawsWhenHerTimerRunsOut() {
        // p0: 0 ciri, 1..4 hand, deck 5 | p1: 6..9
        var state = Given.state().hand(0, card(CIRI_DASH), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
                .deck(0, unit(5, 1)).hand(1, unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1)).build();
        play(state, 0, Row.MELEE);
        for (int turn = 0; turn < 3; turn++) {
            play(state, 6 + turn, Row.MELEE);
            assertEquals(Zone.DECK, state.zoneOf(5));
            play(state, 1 + turn, Row.MELEE);
        }
        assertEquals(Zone.HAND, state.zoneOf(5), "Timer 4: the 4th own turn end draws");
    }

    @Test
    void geraltAardDamagesThreeAndPushesThemToRanged() {
        // p0: 0 aard, 1 | p1: 2, 3 (5), 4 (1), 5 (5) melee, 6
        var state = Given.state().hand(0, card(GERALT_AARD), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 1), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        assertEquals(List.of(4, 5), options(state));
        choose(state, 4);
        assertEquals(List.of(Zone.RANGED, Zone.GRAVEYARD, Zone.RANGED, Zone.MELEE),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        assertEquals(3, state.power(2));
    }

    @Test
    void geraltAardDoesNothingFromTheRangedRow() {
        var state = Given.state().hand(0, card(GERALT_AARD), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void olgierdHealsHimself() {
        var state = Given.state().melee(0, card(OLGIERD_VON_EVEREC)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, -1);
        state.setPower(0, 3);
        order(state, 0);
        assertEquals(8, state.power(0));
        assertFalse(canUseOrder(state, 0), "cooldown 1");
    }

    @Test
    void francisBoostsTheWeakestUnitInHand() {
        // p0: 0 francis (board), 1 (3), 2 (1), 3 (1) | p1: 4
        var state = Given.state().melee(0, card(FRANCIS_BEDLAM)).hand(0, unit(1, 3), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(2, 1), List.of(state.power(2), state.power(3)), "first of the tied lowest");
    }

    @Test
    void hailstormAndVenomHitSeveralEnemies() {
        // p0: 0 hailstorm, 1 venom, 2 | p1: 3, 4 (4 each), 5, 6
        var state = Given.state().hand(0, card(MERIGOLDS_HAILSTORM), card(MANTICORE_VENOM), unit(2, 1))
                .melee(1, unit(3, 4), unit(4, 4)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(2, 2), List.of(state.power(3), state.power(4)));
        assertTrue(state.pendingChoice().isEmpty(), "only two enemies for five picks");
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        choose(state, 4);
        choose(state, 5);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.GRAVEYARD),
                List.of(state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
    }

    @Test
    void bombThawAndAleUseVeilAndLock() {
        // p0: 0 bomb, 1 thaw, 2 ale, 3 (2) board | p1: 4 (9), 5, 6, 7
        var state = Given.state().hand(0, card(DIMERITIUM_BOMB), card(THAW), card(MAHAKAM_ALE)).melee(0, unit(3, 2))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, 4);
        assertEquals(5, state.power(4));
        assertTrue(state.hasStatus(4, Status.VEIL));
        play(state, 5, Row.MELEE);
        state.addStatus(3, Status.LOCK);
        special(state, 2);
        choose(state, 3);
        assertEquals(7, state.power(3));
        assertFalse(state.hasStatus(3, Status.LOCK));
        play(state, 6, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(12, state.power(3));
        assertTrue(state.hasStatus(3, Status.VEIL));
    }

    @Test
    void compressionCrowsEyeFrothMoonDustAndThirst() {
        // p0: 0 compression, 1 crow's eye, 2 froth, 3 moon dust, 4 thirst, 5 6 7 (2) board
        // p1: 8 (9) board, 9..13
        var state = Given.state().hand(0, card(ARTEFACT_COMPRESSION), card(CROWS_EYE), card(GOLDEN_FROTH),
                        card(MOON_DUST), card(UNDYING_THIRST)).melee(0, unit(5, 2), unit(6, 2), unit(7, 2))
                .melee(1, unit(8, 9)).hand(1, unit(9, 1), unit(10, 1), unit(11, 1), unit(12, 1), unit(13, 1)).build();
        state.setPower(8, 15);
        special(state, 0);
        choose(state, 8);
        assertEquals(9, state.power(8));
        assertTrue(state.hasStatus(8, Status.LOCK));
        play(state, 9, Row.MELEE);

        state.addStatus(5, Status.DOOMED);
        special(state, 1);
        choose(state, 5);
        assertEquals(6, state.power(5));
        assertFalse(state.hasStatus(5, Status.DOOMED));
        play(state, 10, Row.MELEE);

        special(state, 2);
        choose(state, 6);
        assertEquals(List.of(8, 4, 4), List.of(state.power(5), state.power(6), state.power(7)));
        play(state, 11, Row.MELEE);

        special(state, 3);
        choose(state, 8);
        assertFalse(state.hasStatus(8, Status.LOCK));
        assertEquals(5, state.power(8));
        play(state, 12, Row.MELEE);

        special(state, 4);
        choose(state, 8);
        assertEquals(-6, state.vitality(8));
    }

    @Test
    void summoningCircleChoosesAUnitAndCountsDownByItsNeighbours() {
        // p0: 0 (1) melee, 1 circle, deck 2 (cost 4), 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1)).hand(0, card(SUMMONING_CIRCLE)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(3, 2), options(state), "top first");
        choose(state, 2);
        assertEquals(List.of(2), state.remembered(1));
        assertEquals(4 - 1, state.counter(1), "one adjacent unit at the end of the turn");
    }

    @Test
    void summoningCircleSummonsTheChosenUnitAtZero() {
        // p0: 0 (1), 1 circle melee, 2, deck 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1), card(SUMMONING_CIRCLE)).hand(0, unit(2, 1)).deck(0, unit(3, 2))
                .hand(1, unit(4, 1)).build();
        state.remember(1, 3);
        state.setCounter(1, 1);
        play(state, 2, Row.RANGED);
        assertEquals(List.of(Zone.MELEE, Zone.GRAVEYARD), List.of(state.zoneOf(3), state.zoneOf(1)));
    }

    @Test
    void aleOfTheAncestorsMakesMahakamAleTasteBetter() {
        // p0: 0 ale, 1 (3) melee, 2 mahakam ale, 3 | p1: 4
        var state = Given.state().melee(0, card(ALE_OF_THE_ANCESTORS), unit(1, 3)).hand(0, card(MAHAKAM_ALE), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 1);
        assertEquals(3 + 3, state.power(1));
        assertEquals(1 << Infusions.ANCESTRAL_ALE, state.infusions(1));
        special(state, 2);
        choose(state, 1);
        assertEquals(6 + 2 + 5, state.power(1));
    }

    private static int row(int side, Row row) {
        return new RowRef(side, row).code();
    }
}
