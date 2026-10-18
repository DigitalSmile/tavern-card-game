package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.ALZURS_THUNDER;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelMasterMirrorCards.CIRCLE_OF_LIFE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelPriceOfPowerCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SAOV_AINMHIDH_UNITY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.KAMBI;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Price of Power set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class ScoiataelPriceOfPowerCardsTest {

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    /// Answers every pending question of the player to act with its first option.
    private static void answerFirst(GameState state) {
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
    }

    @Test
    void francescaSpawnsAndPlaysACopyOfTheSecondSpecialCard() {
        // p0: 0 francesca melee, 1 (1) melee, 2 tempering, 3 tempering | p1: 4, 5
        var state = Given.state().melee(0, card(FRANCESCA_FINDABAIR), unit(1, 1)).hand(0, card(TEMPERING), card(TEMPERING))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 2);
        choose(state, 1);
        assertEquals(1 + 5, state.power(1));
        assertEquals(1, state.counter(0), "one Counter removed");
        play(state, 4, Row.MELEE);
        special(state, 3);
        choose(state, 1);
        choose(state, 1);
        assertEquals(1 + 5 + 5 + 5, state.power(1), "the copy and the card");
        int copy = state.instanceCount() - 1;
        assertEquals(TEMPERING, state.def(copy).id());
        assertFalse(state.doomedOffBoard(copy), "a Scoia'tael card is not Doomed");
        assertEquals(2, state.counter(0));
    }

    @Test
    void francescaDoomsACopyOfANeutralSpecialAndActsOnce() {
        // p0: 0 francesca melee, 1 (1) melee, 2-4 swallow | p1: 5, 6, 7
        var state = Given.state().melee(0, card(FRANCESCA_FINDABAIR), unit(1, 1))
                .hand(0, card(SWALLOW), card(SWALLOW), card(SWALLOW)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1))
                .build();
        state.setCounter(0, 1);
        special(state, 2);
        choose(state, 1);
        choose(state, 1);
        int copy = state.instanceCount() - 1;
        assertEquals(SWALLOW, state.def(copy).id());
        assertTrue(state.doomedOffBoard(copy), "Neutral: Doomed");
        play(state, 5, Row.MELEE);
        int before = state.instanceCount();
        special(state, 3);
        choose(state, 1);
        assertEquals(before, state.instanceCount(), "the Counter is spent");
    }

    @Test
    void vanadainSwapsHandCardsForWaylaysAndSpawnsADeadeyeWhenOneIsPlayed() {
        // p0: 0 vanadain, 1, 2, 3 | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(VANADAIN), unit(1, 1), unit(2, 1), unit(3, 1)).melee(1, unit(4, 9))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(options(state).containsAll(List.of(1, 2, 3)));
        choose(state, 1);
        choose(state, 2);
        assertEquals(List.of(2, 1), Arrays.stream(state.cards(0, Zone.DECK)).boxed().toList(),
                "both at the bottom of the deck");
        var hand = Arrays.stream(state.cards(0, Zone.HAND)).boxed().toList();
        assertEquals(3, hand.getFirst());
        assertEquals(List.of(WAYLAY, WAYLAY), cardIds(state, hand.subList(1, 3)), "a Waylay for each");
        assertEquals(0, state.counter(0));

        play(state, 5, Row.MELEE);
        special(state, hand.get(1));
        choose(state, 4);
        assertEquals(List.of(VANADAIN, ELVEN_DEADEYE), cardIds(state, row(state, 0, Row.MELEE)).subList(0, 2));
        long deadeyes = Arrays.stream(state.cards(0, Zone.MELEE)).boxed().filter(id -> state.def(id).id() == ELVEN_DEADEYE)
                .count() + Arrays.stream(state.cards(0, Zone.RANGED)).boxed()
                .filter(id -> state.def(id).id() == ELVEN_DEADEYE).count();
        assertEquals(2, deadeyes, "Vanadáin's and Waylay's own");
    }

    @Test
    void vanadainMayMoveNothing() {
        // p0: 0 vanadain, 1 | p1: 2
        var state = Given.state().hand(0, card(VANADAIN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, PendingChoice.DECLINE);
        assertEquals(List.of(1), Arrays.stream(state.cards(0, Zone.HAND)).boxed().toList());
    }

    @Test
    void sorceressCreatesABronzeScoiataelSpecialUpToItsPower() {
        // p0: 0 sorceress melee, 1 | p1: 2 (9) melee, 3
        var state = Given.state().melee(0, card(SORCERESS_OF_DOL_BLATHANNA)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        var offers = options(state);
        assertFalse(offers.isEmpty());
        for (int id : offers) {
            var def = card(id);
            assertEquals(List.of(CardType.SPECIAL, CardColor.BRONZE, Faction.SCOIATAEL), List.of(def.type(), def.color(),
                    def.faction()), "card " + id);
            assertTrue(def.provision() <= card(SORCERESS_OF_DOL_BLATHANNA).power(), "card " + id);
        }
        int picked = offers.getFirst();
        choose(state, picked);
        answerFirst(state);
        assertEquals(picked, state.def(state.instanceCount() - 1).id(), "created and played");
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void whispererSpawnsACopyOnTheFirstSpecialCardAndTheCopyOnTheNext() {
        // p0: 0 whisperer melee, 1 (1) melee, 2-3 tempering | p1: 4, 5
        var state = Given.state().melee(0, card(WHISPERER_OF_DOL_BLATHANNA), unit(1, 1))
                .hand(0, card(TEMPERING), card(TEMPERING)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 2);
        choose(state, 1);
        assertEquals(List.of(WHISPERER_OF_DOL_BLATHANNA, 1, WHISPERER_OF_DOL_BLATHANNA),
                cardIds(state, row(state, 0, Row.MELEE)));
        int copy = row(state, 0, Row.MELEE).get(2);
        assertTrue(state.hasStatus(copy, Status.VEIL));
        play(state, 4, Row.MELEE);
        special(state, 3);
        choose(state, 1);
        assertEquals(4, state.zoneSize(0, Zone.MELEE), "only the copy spawns another");
    }

    @Test
    void simlasPlaysEveryCopyOfABronzeSpecialFromTheDeck() {
        // p0: 0 simlas, 1, deck 2 swallow, 3 thunder, 4 swallow | p1: 5 (10) melee, 6
        var state = Given.state().hand(0, card(SIMLAS_FINN_AEP_DABAIRR), unit(1, 1))
                .deck(0, card(SWALLOW), card(ALZURS_THUNDER), card(SWALLOW)).melee(1, unit(5, 10)).hand(1, unit(6, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 4);
        choose(state, 0);
        choose(state, 0);
        assertEquals(1 + 6 + 6, state.power(0));
        assertEquals(List.of(Zone.GRAVEYARD, Zone.DECK, Zone.GRAVEYARD),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void saovBoostsThenBecomesUnityWhichReturnsAfterTwoSpecialCards() {
        // p0: 0 saov, 1-2 tempering, 3 (1) melee | p1: 4, 5, 6
        var state = Given.state().hand(0, card(SAOV_AINMHIDH), card(TEMPERING), card(TEMPERING)).melee(0, unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(1 + 5, state.power(3));
        assertEquals(SAOV_AINMHIDH_UNITY, state.def(0).id());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));

        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "one Counter left");
        play(state, 5, Row.MELEE);
        special(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(0), "Summoned before the special card resolves");
        assertEquals(card(SAOV_AINMHIDH_UNITY).power(), state.power(0));
        assertEquals(0, state.counter(0));
        choose(state, 0);
    }

    @Test
    void saovDiscardedBecomesUnityAtOnce() {
        // p0: 0 kambi, 1, 2 saov | p1: 3, 4
        var state = Given.state().hand(0, card(KAMBI), unit(1, 1), card(SAOV_AINMHIDH)).hand(1, unit(3, 1), unit(4, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(SAOV_AINMHIDH_UNITY, state.def(2).id());
    }

    @Test
    void orbOfInsightBoostsAndReturnsDoomedAfterThreeSpecialCards() {
        // p0: 0 orb, 1-3 tempering, 4 (1) melee | p1: 5, 6, 7, 8
        var state = Given.state().hand(0, card(ORB_OF_INSIGHT), card(TEMPERING), card(TEMPERING), card(TEMPERING))
                .melee(0, unit(4, 1)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1)).build();
        special(state, 0);
        choose(state, 4);
        assertEquals(1 + 2 + 1, state.power(4), "boost and a Vitality tick");
        assertEquals(1, state.vitality(4));
        for (int i = 1; i <= 2; i++) {
            play(state, 4 + i, Row.MELEE);
            special(state, i);
            choose(state, 4);
            assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        }
        play(state, 7, Row.MELEE);
        special(state, 3);
        assertEquals(Zone.BANISHED, state.zoneOf(0), "played and Doomed");
        assertEquals(List.of(4), options(state), "the Orb's target first");
    }

    @Test
    void elvenSeerCopiesTheFirstBronzeSpecialCardThatTargetsIt() {
        // p0: 0 seer melee, 1-2 swallow | p1: 3, 4
        var state = Given.state().melee(0, card(ELVEN_SEER)).hand(0, card(SWALLOW), card(SWALLOW))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(List.of(0), options(state), "the copy's target");
        choose(state, 0);
        assertEquals(card(ELVEN_SEER).power() + 6 + 6, state.power(0));
        assertEquals(1, state.counter(0));
        play(state, 3, Row.MELEE);
        special(state, 2);
        choose(state, 0);
        assertEquals(card(ELVEN_SEER).power() + 18, state.power(0), "the Counter is spent");
    }

    @Test
    void filavandrelCreatesAnExactCostFromMeleeAndUpToItFromRanged() {
        for (var row : Row.values()) {
            // p0: 0 filavandrel, 1 | p1: 2 (9) melee, 3
            var state = Given.state().hand(0, card(FILAVANDREL_AEN_FIDHAIL), unit(1, 1)).melee(1, unit(2, 9))
                    .hand(1, unit(3, 1)).build();
            play(state, 0, row);
            int power = card(FILAVANDREL_AEN_FIDHAIL).power();
            for (int id : options(state)) {
                var def = card(id);
                assertEquals(List.of(CardType.SPECIAL, Faction.SCOIATAEL), List.of(def.type(), def.faction()));
                assertTrue(row == Row.MELEE ? def.provision() == power : def.provision() <= power, "card " + id);
            }
        }
    }

    @Test
    void torqueStartsInTheHand() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 24; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.add(card(TORQUE));
        for (long seed = 1; seed <= 10; seed++) {
            var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
            var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck, deck)).state();
            InvariantChecker.requireValid(state);
            assertEquals(Zone.HAND, state.zoneOf(24), "seed " + seed);
        }
    }

    @Test
    void torquePassesItsBoostsInTheHandOnToAnotherUnit() {
        // p0: 0 circle, 1 torque, 2 | p1: 3 (3) melee, 4
        var state = Given.state().hand(0, card(CIRCLE_OF_LIFE), card(TORQUE), unit(2, 1)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(1, 2), options(state), "Circle of Life's Deathblow");
        choose(state, 1);
        assertEquals(card(TORQUE).power() + 2, state.power(1));
        assertEquals(1 + 2, state.power(2), "the same amount");
    }

    @Test
    void bountifulHarvestPlaysAnElfThenBoostsTheHandByTheOffersPosition() {
        for (boolean first : new boolean[]{true, false}) {
            // p0: 0 harvest, 1, 2 | p1: 3 (9) melee, 4
            var state = Given.state().hand(0, card(BOUNTIFUL_HARVEST), unit(1, 1), unit(2, 1)).melee(1, unit(3, 9))
                    .hand(1, unit(4, 1)).build();
            special(state, 0);
            var offers = options(state);
            assertEquals(3, offers.size());
            for (int id : offers) {
                var def = card(id);
                assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.SCOIATAEL),
                        List.of(def.type(), def.color(), def.faction()));
                assertTrue(def.categories().contains("Elf"), "card " + id);
            }
            int elf = first ? offers.getFirst() : offers.getLast();
            choose(state, elf);
            answerFirst(state);
            assertTrue(Arrays.stream(state.cards(0, Zone.MELEE)).anyMatch(id -> state.def(id).id() == elf)
                    || Arrays.stream(state.cards(0, Zone.RANGED)).anyMatch(id -> state.def(id).id() == elf));
            assertEquals(first ? List.of(3, 1) : List.of(1, 3), List.of(state.power(1), state.power(2)),
                    first ? "the leftmost" : "the rightmost");
        }
    }

    @Test
    void watcherOfTheValleyBleedsByItsBoostOrDamagesWhenBonded() {
        // p0: 0 watcher (boosted by 3), 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(WATCHER_OF_THE_VALLEY), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.setPower(0, card(WATCHER_OF_THE_VALLEY).power() + 3);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(-3, state.vitality(2));
        assertEquals(9, state.power(2));

        // p0: 0 watcher melee, 1 watcher (boosted by 3), 2 | p1: 3 (9) melee, 4
        var bonded = Given.state().melee(0, card(WATCHER_OF_THE_VALLEY)).hand(0, card(WATCHER_OF_THE_VALLEY), unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        bonded.setPower(1, card(WATCHER_OF_THE_VALLEY).power() + 3);
        play(bonded, 1, Row.MELEE);
        choose(bonded, 3);
        assertEquals(6, bonded.power(3));
        assertEquals(0, bonded.vitality(3));

        // p0: 0 watcher, 1 | p1: 2
        var unboosted = Given.state().hand(0, card(WATCHER_OF_THE_VALLEY), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(unboosted, 0, Row.MELEE);
        assertTrue(unboosted.pendingChoice().isEmpty(), "no boost, no target");
    }
}
