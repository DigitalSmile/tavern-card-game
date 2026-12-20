package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.GameState;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeliefTest {

    private static final CardDef A1 = TestCards.unit(301, 3);
    private static final CardDef A2 = TestCards.unit(302, 4);
    private static final CardDef A_GOLD = TestCards.unit(303, 9, Faction.NORTHERN_REALMS, CardColor.GOLD, 10);
    private static final CardDef B1 = TestCards.unit(311, 5);
    private static final CardDef B_GOLD = TestCards.unit(313, 8, Faction.NORTHERN_REALMS, CardColor.GOLD, 10);
    private static final CardDef OTHER_LEADER = TestCards.leader(160, Faction.NORTHERN_REALMS, 15);
    /// Deck A plays [TestCards#LEADER] (100), deck B the leader 150.
    private static final Archetype DECK_A = new Archetype(Faction.NORTHERN_REALMS, TestCards.LEADER.id(),
            List.of(A1, A2, A2, A_GOLD));
    private static final Archetype DECK_B = new Archetype(Faction.NORTHERN_REALMS, 150, List.of(B1, B_GOLD));
    private static final Knowledge KNOWLEDGE = Knowledge.of(Map.of(Faction.NORTHERN_REALMS, List.of(DECK_A, DECK_B)));

    private static Belief belief(Source source, boolean counting, BeliefFlaw... flaws) {
        return new Belief(source, KNOWLEDGE, Optional.empty(), counting, Set.of(flaws));
    }

    /// Player 1 plays `leader` with `seen` on its melee row and a card in hand; player 0 searches.
    private static GameState state(CardDef leader, CardDef... seen) {
        return Given.state().leader(1, leader).melee(1, seen).hand(1, TestCards.unit(399, 1)).hand(0, A1).build();
    }

    private static List<List<Integer>> pools(Dealer dealer) {
        return dealer.pools().stream()
                .map(pool -> pool.stream().map(CardDef::id).sorted(Comparator.naturalOrder()).toList()).toList();
    }

    @Test
    void theExactBeliefDealsWhatIsReallyLeft() {
        assertSame(Dealer.EXACT, Belief.EXACT.prepare(state(TestCards.LEADER), 0));
    }

    @Test
    void theHomeFactionIsEveryDeckOfItCountingTheCardsSeen() {
        var state = state(TestCards.LEADER, A1);
        assertEquals(List.of(List.of(302, 302, 303, 311, 313)), pools(belief(Source.FACTION, true).prepare(state, 0)));
        assertEquals(List.of(List.of(301, 302, 302, 303, 311, 313)),
                pools(belief(Source.FACTION, false).prepare(state, 0)));
        assertEquals(List.of(List.of(301, 302, 302, 303, 311, 313)),
                pools(belief(Source.FACTION, true, BeliefFlaw.NO_COUNTING).prepare(state, 0)), "Stjepan");
    }

    @Test
    void aFrozenBeliefStopsCountingAfterRoundOne() {
        var first = state(TestCards.LEADER, A2);
        var second = Given.state().leader(1, TestCards.LEADER).melee(1, A2).hand(1, TestCards.unit(399, 1))
                .hand(0, A1).round(2, 0).build();
        var cedric = belief(Source.ARCHETYPE, true, BeliefFlaw.FROZEN);
        assertEquals(List.of(List.of(301, 302, 303)), pools(cedric.prepare(first, 0)), "Round 1 counts");
        assertEquals(List.of(List.of(301, 302, 302, 303)), pools(cedric.prepare(second, 0)), "frozen after it");
        assertEquals(BeliefFlaw.FROZEN, BeliefFlaw.parse("frozen"));
    }

    @Test
    void theArchetypeIsTheDeckOfTheLeader() {
        assertEquals(List.of(List.of(301, 302, 302, 303)),
                pools(belief(Source.ARCHETYPE, false).prepare(state(TestCards.LEADER, A2), 0)), "T2 does not count");
        assertEquals(List.of(List.of(301, 302, 303)),
                pools(belief(Source.ARCHETYPE, true).prepare(state(TestCards.LEADER, A2), 0)), "T3 counts");
    }

    @Test
    void withoutAKnownLeaderTheCardsSeenTellTheDecksApart() {
        assertEquals(2, belief(Source.ARCHETYPE, false).prepare(state(OTHER_LEADER), 0).pools().size(),
                "nothing seen: either deck");
        assertEquals(List.of(List.of(311, 313)),
                pools(belief(Source.ARCHETYPE, false).prepare(state(OTHER_LEADER, B1), 0)));
    }

    @Test
    void aCardOffTheListMakesRoomForTheFactionsOthers() {
        var dealer = belief(Source.ARCHETYPE, true).prepare(state(TestCards.LEADER, A1, B1), 0);
        assertEquals(0.5, dealer.share(), "one of two cards seen is off the list");
        assertEquals(KNOWLEDGE.pool(Faction.NORTHERN_REALMS), dealer.extra());
        var consistent = belief(Source.ARCHETYPE, true, BeliefFlaw.CONSISTENT).prepare(state(TestCards.LEADER, A1, B1), 0);
        assertEquals(0, consistent.share(), "Raymond");
        assertEquals(0, belief(Source.ARCHETYPE, true).prepare(state(TestCards.LEADER, A1), 0).share());
    }

    @Test
    void aParanoidBeliefFearsTheGoldsTheListDoesNotHold() {
        var dealer = belief(Source.ARCHETYPE, true, BeliefFlaw.PARANOID).prepare(state(TestCards.LEADER), 0);
        assertEquals(List.of(B_GOLD), dealer.extra());
        assertEquals(Belief.PARANOIA, dealer.share());
    }

    @Test
    void theRememberedListHoldsWhileTheFactionMatches() {
        var list = new Archetype(Faction.NORTHERN_REALMS, 999, List.of(A1, B1));
        var remembered = new Belief(Source.REMEMBERED, KNOWLEDGE, Optional.of(list), true, Set.of());
        assertEquals(List.of(List.of(311)), pools(remembered.prepare(state(TestCards.LEADER, A1), 0)));
        var elsewhere = new Belief(Source.REMEMBERED, KNOWLEDGE,
                Optional.of(new Archetype(Faction.NILFGAARD, 200, List.of(A1))), true, Set.of());
        assertEquals(List.of(List.of(301, 302, 302, 303)), pools(elsewhere.prepare(state(TestCards.LEADER), 0)),
                "another faction's list: the archetype");
    }

    @Test
    void aFactionItKnowsNothingOfIsDealtAsItIs() {
        assertTrue(belief(Source.FACTION, true).prepare(state(TestCards.LEADER_NG), 0).exact());
    }
}
