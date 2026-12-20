package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.DWARVEN_MERCENARY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_DEFENDER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelLeaderCards.INVIGORATE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelLeaderCards.MAHAKAM_FORGE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelLeaderCards.NATURES_GIFT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelLeaderCards.PRECISION_STRIKE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.BROKILON_SENTINEL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael leader abilities of the base set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow. A leader gets its charges on the built state.
@Tag("data")
class ScoiataelLeaderCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();
    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();
    private static final int DECK_SIZE = 25;

    private static GameState withLeader(Given given, int charges) {
        var state = given.build();
        state.setCharges(state.leaderInstance(0), charges);
        return state;
    }

    @Test
    void precisionStrikeDamagesByOneAndSpawnsASentinelWhenItsChargesRunOut() {
        // p0: 0 | p1: 1 (6) melee, 2; 3 the Sentinel
        var state = withLeader(Given.state().leader(0, card(PRECISION_STRIKE)).hand(0, unit(0, 1))
                .melee(1, unit(1, 6)).hand(1, unit(2, 1)), 3);
        for (int use = 1; use <= 2; use++) {
            leader(state);
            assertEquals(List.of(1), options(state), "a unit");
            choose(state, 1);
            assertEquals(6 - use, state.power(1));
            assertTrue(state.pendingChoice().isEmpty(), "no Sentinel yet");
        }
        leader(state);
        choose(state, 1);
        assertEquals(3, state.power(1));
        assertEquals(List.of(OWN_MELEE, new RowRef(0, Row.RANGED).code()), options(state), "the Sentinel's row");
        choose(state, OWN_MELEE);
        assertEquals(BROKILON_SENTINEL, state.def(state.instanceCount() - 1).id());
        assertEquals(List.of(1), options(state), "its Deploy");
        choose(state, 1);
        assertEquals(1, state.power(1));
        assertEquals(0, state.charges(state.leaderInstance(0)));
    }

    @Test
    void naturesGiftGivesVitalityAndSpawnsATreantPerSymbiosis() {
        // p0: 0 (3) melee, 1 dryad melee, 2 frost, 3 | p1: 4 (5) melee, 5; 6, 7 the Treants
        var state = withLeader(Given.state().leader(0, card(NATURES_GIFT)).melee(0, unit(0, 3), card(YOUNG_DRYAD))
                .hand(0, card(BITING_FROST), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)), 3);
        leader(state);
        assertEquals(List.of(0, 1), options(state), "an allied unit");
        choose(state, 0);
        assertEquals(2, state.vitality(0));
        assertEquals(2, state.charges(state.leaderInstance(0)));
        special(state, 2);
        choose(state, ENEMY_MELEE);
        var treants = IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == WANDERING_TREANT).boxed().toList();
        assertEquals(2, treants.size(), "a Treant for the leader's Symbiosis and one for the Dryad's");
        for (int treant : treants) {
            assertEquals(2, state.power(treant), "two Symbioses");
            assertEquals(0, state.sideOf(treant));
        }
        apply(state, new EndTurn());
        assertEquals(4, state.power(0), "Vitality ticked");
    }

    @Test
    void invigorateBoostsUpToFourHandUnits() {
        // p0: 0 (1), 1 (1), 2 (1), 3 (1), 4 (1), 5 frost | p1: 6
        var full = withLeader(Given.state().leader(0, card(INVIGORATE))
                .hand(0, unit(0, 1), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), card(BITING_FROST))
                .hand(1, unit(6, 1)), 3);
        leader(full);
        assertEquals(List.of(0, 1, 2, 3, 4), options(full), "units in hand");
        for (int id : List.of(0, 1, 2, 3)) {
            choose(full, id);
        }
        assertTrue(full.pendingChoice().isEmpty(), "four picks");
        assertEquals(List.of(2, 2, 2, 2, 1), List.of(full.power(0), full.power(1), full.power(2), full.power(3), full.power(4)));
        assertEquals(2, full.charges(full.leaderInstance(0)));

        // p0: 0 (1), 1 (1) | p1: 2
        var two = withLeader(Given.state().leader(0, card(INVIGORATE)).hand(0, unit(0, 1), unit(1, 1)).hand(1, unit(2, 1)), 3);
        leader(two);
        choose(two, 0);
        choose(two, 1);
        assertTrue(two.pendingChoice().isEmpty(), "no unit left to pick");
        assertEquals(List.of(2, 2), List.of(two.power(0), two.power(1)));
    }

    @Test
    void mahakamForgeSpawnsAndPlaysTempering() {
        // p0: 0 defender melee, 1 | p1: 2; 3 Tempering
        var state = withLeader(Given.state().leader(0, card(MAHAKAM_FORGE)).melee(0, card(MAHAKAM_DEFENDER))
                .hand(0, unit(1, 1)).hand(1, unit(2, 1)), 1);
        leader(state);
        assertEquals(TEMPERING, state.def(state.instanceCount() - 1).id());
        assertEquals(List.of(0), options(state));
        choose(state, 0);
        assertEquals(List.of(9, 2), List.of(state.power(0), state.armor(0)));
        assertEquals(0, state.charges(state.leaderInstance(0)));
    }

    @Test
    void mahakamForgeArmorsTheDwarvesOfTheStartingDeckAtTheGamesStart() {
        var cards = new ArrayList<CardDef>();
        cards.addAll(List.of(card(MAHAKAM_DEFENDER), card(MAHAKAM_DEFENDER), card(MAHAKAM_GUARD), card(MAHAKAM_GUARD),
                card(DWARVEN_MERCENARY)));
        while (cards.size() < DECK_SIZE) {
            cards.add(unit(600 + cards.size(), 1 + cards.size() % 8));
        }
        var forge = new Deck(card(MAHAKAM_FORGE), card(TACTICAL_ADVANTAGE), cards);
        var plain = new Deck(TestCards.LEADER, card(TACTICAL_ADVANTAGE), cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 3, forge, plain)).state();
        for (int id = 0; id < DECK_SIZE; id++) {
            boolean dwarf = state.hasCategory(id, "Dwarf");
            assertEquals(dwarf ? 1 : 0, state.armor(id), id + " in " + state.zoneOf(id));
        }
        for (int id = DECK_SIZE; id < 2 * DECK_SIZE; id++) {
            assertEquals(0, state.armor(id), "the opponent's Dwarves stay bare");
        }
        assertTrue(state.zoneOf(0) == Zone.DECK || state.zoneOf(0) == Zone.HAND);
    }
}
