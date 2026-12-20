package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GERALT_YRDEN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRISS_BUTTERFLIES;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.SIEGFRIED_OF_DENESLE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.LEO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralCrimsonCurseCards] (the Crimson Curse set and Ring of Favor, ADR 0024). Ids: player 0's cards in
/// the order added, then player 1's; created cards follow.
@Tag("data")
class NeutralCrimsonCurseCardsTest {

    @Test
    void springEquinoxCountsTheOtherNatureCardsOfTheStartingDeck() {
        // p0: 0 equinox, 1 frost, 2 equinox, 3 (1) melee | p1: 4
        var state = Given.state().hand(0, card(SPRING_EQUINOX), card(BITING_FROST), card(SPRING_EQUINOX))
                .melee(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(2, state.power(3), "Biting Frost only");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "Doomed");
    }

    @Test
    void henGaidthSwordStoresASoulAndSpawnsItNextTime() {
        // p0: 0 sword, 1 | p1: 2 commando (5) melee, 3
        var state = Given.state().hand(0, card(HEN_GAIDTH_SWORD), unit(1, 1)).melee(1, card(BLUE_STRIPES_COMMANDO))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2), "the soul is taken");
        assertEquals(BLUE_STRIPES_COMMANDO, state.counter(0));

        // p0: 0 sword (a stored commando), 1 | p1: 2 (9) melee, 3
        var next = Given.state().hand(0, card(HEN_GAIDTH_SWORD), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        next.setCounter(0, BLUE_STRIPES_COMMANDO);
        special(next, 0);
        choose(next, 2);
        assertEquals(4, next.power(2));
        choose(next, Row.MELEE.ordinal());
        int copy = next.cardAt(0, Zone.MELEE, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, next.def(copy).id());
        assertTrue(next.hasStatus(copy, Status.DOOMED));
    }

    @Test
    void ladyOfTheLakePlaysAnEchoCardFromTheDeck() {
        // p0: 0 lady, 1, deck 2 sword, 3 | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(LADY_OF_THE_LAKE), unit(1, 1))
                .deck(0, card(HEN_GAIDTH_SWORD), unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 4);
        assertEquals(4, state.power(4));
    }

    @Test
    void landOfAThousandFablesPlaysASpecialAndTurnsOneIntoAUnit() {
        // p0: 0 land, 1 swallow, deck 2 swallow, 3 (1) melee | p1: 4
        var state = Given.state().hand(0, card(LAND_OF_A_THOUSAND_FABLES), card(SWALLOW)).deck(0, card(SWALLOW))
                .melee(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 3);
        assertEquals(7, state.power(3));
        apply(state, new Pass());
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        var def = state.def(1);
        assertEquals(CardType.UNIT, def.type());
        assertEquals(4, def.provision());
        assertEquals(Faction.NEUTRAL, def.faction());
    }

    @Test
    void musiciansStartOnTheRangedRowWithoutOtherFourCostCards() {
        for (boolean alone : new boolean[]{true, false}) {
            var cards = new ArrayList<CardDef>();
            for (int i = 0; i < 24; i++) {
                cards.add(unit(800 + i, 2, Faction.NORTHERN_REALMS, CardColor.BRONZE, alone || i > 0 ? 5 : 4));
            }
            cards.add(card(MUSICIANS_OF_BLAVIKEN));
            var state = newMatch(cards, 5);
            int musicians = 24;
            assertEquals(alone, state.zoneOf(musicians) == Zone.RANGED, "alone: " + alone);
        }
    }

    @Test
    void regisBloodlustBanishesTheDeckTopFromTheGraveyardOrHimselfFromTheHand() {
        // p0: 0 regis melee, 1, deck 2..5 (2 at the bottom, drawn for round 2) | p1: 6 (30) melee, 7
        var board = Given.state().melee(0, card(REGIS_BLOODLUST)).hand(0, unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1)).melee(1, unit(6, 30)).hand(1, unit(7, 1)).build();
        apply(board, new Pass());
        apply(board, new Pass());
        assertEquals(Zone.GRAVEYARD, board.zoneOf(0));
        assertEquals(List.of(Zone.HAND, Zone.BANISHED, Zone.BANISHED, Zone.BANISHED),
                List.of(board.zoneOf(2), board.zoneOf(3), board.zoneOf(4), board.zoneOf(5)));

        // p0: 0 regis, 1 | p1: 2 (30) melee, 3
        var hand = Given.state().hand(0, card(REGIS_BLOODLUST), unit(1, 1)).melee(1, unit(2, 30)).hand(1, unit(3, 1))
                .build();
        apply(hand, new Pass());
        apply(hand, new Pass());
        assertEquals(Zone.BANISHED, hand.zoneOf(0));
    }

    @Test
    void syannaRepeatsTheNextDeployOfTheTurn() {
        // p0: 0 syanna melee, 1 vivienne, 2 | p1: 3
        var state = Given.state().melee(0, card(SYANNA)).hand(0, card(VIVIENNE_ORIOLE), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(1 + 10 + 10, state.power(1), "Syanna's provision cost, twice");
    }

    @Test
    void teshamMutnaSwordHitsOnceMorePerStatus() {
        // p0: 0 sword, 1 | p1: 2 (30) Locked and Poisoned melee, 3
        var state = Given.state().hand(0, card(TESHAM_MUTNA_SWORD), unit(1, 1)).melee(1, unit(2, 30))
                .hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.addStatus(2, Status.POISON);
        special(state, 0);
        choose(state, 2);
        assertEquals(15, state.power(2));
    }

    @Test
    void vivienneTakesTheCostOfTheCardToHerRight() {
        // p0: 0 vivienne, 1 commando melee, 2 | p1: 3
        var state = Given.state().hand(0, card(VIVIENNE_ORIOLE)).melee(0, card(BLUE_STRIPES_COMMANDO))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1 + 6, state.power(0));
    }

    @Test
    void ringOfFavorStartsInTheHand() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 24; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.add(card(RING_OF_FAVOR));
        for (long seed = 1; seed <= 10; seed++) {
            assertEquals(Zone.HAND, newMatch(cards, seed).zoneOf(24), "seed " + seed);
        }
    }

    @Test
    void ringOfFavorGrowsInTheHandAndLeavesWhenTheOpponentPasses() {
        // p0: 0 ring, 1, 2, deck 3 | p1: 4, 5
        var state = Given.state().hand(0, card(RING_OF_FAVOR), unit(1, 1), unit(2, 1)).deck(0, unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(2, state.counter(0), "+2 at the end of the turn");
        apply(state, new Pass());
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        assertEquals(Zone.HAND, state.zoneOf(3), "drew a card");

        // p0: 0 ring (counter 2), 1 (1) melee | p1: 2
        var boost = Given.state().hand(0, card(RING_OF_FAVOR)).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        boost.setCounter(0, 2);
        special(boost, 0);
        choose(boost, 1);
        assertEquals(1 + 3 + 2, boost.power(1));
    }

    @Test
    void ringOfFavorBanishesItselfWhenMovedToTheDeck() {
        // p0: 0 triss, 1 ring, deck 2 (3) | p1: 3
        var state = Given.state().hand(0, card(TRISS_BUTTERFLIES), card(RING_OF_FAVOR)).deck(0, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(Zone.BANISHED, state.zoneOf(1));
        assertEquals(List.of(2), options(state), "Triss goes on: draw a unit");
    }

    private static GameState newMatch(List<CardDef> cards, long seed) {
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck, deck)).state();
        InvariantChecker.requireValid(state);
        return state;
    }

    @Test
    void watchmanHasAShieldAndGivesOneOnce() {
        // p0: 0 (3) on board, 1 watchman, 2, 3 | p1: 4, 5
        var state = Given.state().melee(0, unit(1, 3)).hand(0, card(WATCHMAN), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.hasStatus(1, Status.SHIELD));
        play(state, 4, Row.MELEE);
        order(state, 1);
        choose(state, 0);
        assertTrue(state.hasStatus(0, Status.SHIELD));
        assertFalse(canUseOrder(state, 1));
    }

    @Test
    void devilsPuffballPoisonsTheVictimsNeighbours() {
        // p0: 0 puffball, 1 | p1: 2 (5), 3 (3), 4 (5) melee, 5
        var state = Given.state().hand(0, card(DEVILS_PUFFBALL), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertTrue(state.hasStatus(2, Status.POISON));
        assertTrue(state.hasStatus(4, Status.POISON));
    }

    @Test
    void dancingStarHitsTheUnitToTheRightForOneLess() {
        var state = Given.state().hand(0, card(DANCING_STAR), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(5, 4), List.of(state.power(2), state.power(4)));
    }

    @Test
    void northernWindBanishesItsVictim() {
        var state = Given.state().hand(0, card(NORTHERN_WIND), unit(1, 1)).melee(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void samumMovesTheNeighboursToTheOtherRow() {
        var state = Given.state().hand(0, card(SAMUM), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(2), state.zoneOf(4)));
    }

    @Test
    void gregoireGrowsAndShieldsWhenHisMeleeDeployKills() {
        // p0: 0 gregoire, 1 | p1: 2 (1), 3
        var state = Given.state().hand(0, card(GREGOIRE_DE_GORGON), unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(12, state.power(0));
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void cutthroatDestroysAWeakerUnitWhenBonded() {
        // p0: 0 cutthroat (hand), 1 | p1: 2 (4), 3 (2), 4 (5), 5
        var lone = Given.state().hand(0, card(CUTTHROAT), unit(1, 1)).melee(1, unit(2, 4), unit(3, 2), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        play(lone, 0, Row.MELEE);
        assertEquals(List.of(3), options(lone));
        // p0: 0 cutthroat (hand), 1 cutthroat (board) | p1: 2 (4), 3 (2), 4 (5), 5
        var bonded = Given.state().hand(0, card(CUTTHROAT)).melee(0, card(CUTTHROAT))
                .melee(1, unit(2, 4), unit(3, 2), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(bonded, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(bonded));
        choose(bonded, 2);
        assertEquals(Zone.GRAVEYARD, bonded.zoneOf(2));
    }

    @Test
    void sandstormHitsBothEndsOfAnEnemyRow() {
        var state = Given.state().hand(0, card(SANDSTORM), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(row(1, Row.MELEE), row(1, Row.RANGED)), options(state));
        choose(state, row(1, Row.MELEE));
        assertEquals(List.of(2, 5, 2), powers(state, 2, 3, 4));
    }

    @Test
    void inspirationalBalladGivesVitalityPerCategory() {
        // p0: 0 ballad, 1 leo (Witcher) melee | p1: 2
        var state = Given.state().hand(0, card(INSPIRATIONAL_BALLAD)).melee(0, card(LEO)).hand(1, unit(2, 1)).build();
        special(state, 0);
        // Vitality (6), one tick at the end of the turn
        assertEquals(5, state.vitality(1));
    }

    @Test
    void curseOfCorruptionDestroysTheHighestUnit() {
        var state = Given.state().hand(0, card(CURSE_OF_CORRUPTION), unit(1, 1)).melee(0, unit(2, 9))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "either side");
    }

    @Test
    void portalSummonsAFourProvisionUnitFromTheDeck() {
        // p0: 0 portal, 1 (provision 4, deck), 2 (provision 5, deck), 3 | p1: 4
        var state = Given.state().hand(0, card(PORTAL)).deck(0, unit(1, 3),
                TestCards.unit(2, 3, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(Zone.DECK, state.zoneOf(2));
    }

    @Test
    void oxenfurtScholarCountsExpensiveCards() {
        var state = Given.state().hand(0, card(OXENFURT_SCHOLAR), card(GERALT_YRDEN)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(4, state.power(0));
    }

    @Test
    void sangrealBoostsUntilBothPlayersPass() {
        // p0: 0 sangreal, 1 (3) melee | p1: 2 (20) melee, 3; player 1 passed
        var state = Given.state().hand(0, card(SANGREAL)).melee(0, unit(1, 3)).melee(1, unit(2, 20))
                .hand(1, unit(3, 1)).passed(1).build();
        state.addStatus(1, Status.LOCK);
        special(state, 0);
        choose(state, 1);
        assertFalse(state.hasStatus(1, Status.LOCK), "Purified first");
        assertEquals(3, state.roundScore(1, 0), "boosted to 15; the empty hand passed, both passed: 12 damage");
    }

    @Test
    void pellarAndSiegfriedPurify() {
        // p0: 0 pellar, 1 siegfried, 2 (board) | p1: 3 (board), 4, 5
        var state = Given.state().hand(0, card(PELLAR), card(SIEGFRIED_OF_DENESLE)).melee(0, unit(2, 2))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.addStatus(3, Status.LOCK);
        state.addStatus(2, Status.DOOMED);
        state.setVitality(3, -2);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(List.of(0, 0), List.of(state.statuses(3), state.vitality(3)));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(0, state.statuses(2), "Siegfried purifies every other unit");
    }

    private static int row(int side, Row row) {
        return new RowRef(side, row).code();
    }
}
