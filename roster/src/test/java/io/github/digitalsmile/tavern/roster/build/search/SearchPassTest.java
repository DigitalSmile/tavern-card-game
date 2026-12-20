package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.MODERN;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.PROPOSALS;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.VALUE;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.greedy;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.holds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The search pass's choices on a scorer that knows what wins (game-flow 3.3, ADR 0187).
class SearchPassTest {

    private static final SearchSettings SETTINGS = new SearchSettings(30, 0.10, 20, 6, 12);
    private static final Function<Deck, AgentFactory> PLAYER = _ -> (_, seed) -> new RandomAgent(seed);
    private static final List<Opponent> GAUNTLET = List.of(new Opponent("x",
            new Deck(TestCards.LEADER, TestCards.STRATAGEM, List.of()), (_, seed) -> new RandomAgent(seed)));

    /// Scores each deck by `rate`, and remembers the seeds it was asked with.
    private record Rated(ToDoubleFunction<Deck> rate, List<Long> seeds) implements Scorer {

        Rated(ToDoubleFunction<Deck> rate) {
            this(rate, new ArrayList<>());
        }

        @Override
        public List<Double> scores(List<Deck> decks, Function<Deck, AgentFactory> player, List<Opponent> gauntlet,
                                   int matches, long seed) {
            seeds.add(seed);
            return decks.stream().map(rate::applyAsDouble).toList();
        }
    }

    /// The greedy deck's cards and two copies each of 1015 to 1019, which it left out.
    private static CardStock stock() {
        var extra = new ArrayList<Integer>();
        for (int id = 1015; id < 1020; id++) {
            extra.add(id);
            extra.add(id);
        }
        return CardStock.EMPTY.plus(greedy().cards().stream().map(CardDef::id).toList()).plus(extra);
    }

    private static SearchPass.Searched improve(Scorer scorer, boolean pairs, int rounds) {
        return new SearchPass(scorer, PROPOSALS, SETTINGS).improve(greedy(), PLAYER, stock(), MODERN, VALUE, GAUNTLET,
                20, pairs, rounds, 42);
    }

    @Test
    void aSwapThatWinsByTheMarginIsKept() {
        // given: the deck wins half its Matches, and 15% more with card 1019, which the ratings left out
        assertFalse(holds(greedy(), 1019));
        var scorer = new Rated(deck -> holds(deck, 1019) ? 0.65 : 0.5);
        // when
        var searched = improve(scorer, false, 1);
        // then
        assertTrue(holds(searched.deck(), 1019));
        assertEquals(1, searched.kept().size());
        assertEquals(0.5, searched.before());
        assertEquals(0.65, searched.after());
        assertEquals(greedy().cards().size(), searched.deck().cards().size());
    }

    @Test
    void aSwapBelowTheMarginLeavesTheDeckAsItIs() {
        var searched = improve(new Rated(deck -> holds(deck, 1019) ? 0.55 : 0.5), true, 1);
        assertEquals(greedy(), searched.deck());
        assertEquals(List.of(), searched.kept());
    }

    @Test
    void roundsGoOnFromTheDeckKeptAndNeverUndoASwap() {
        // given: every card of 1015 and up is worth 15% more, whatever leaves
        var scorer = new Rated(deck -> 0.2 + 0.15 * deck.cards().stream().filter(card -> card.id() >= 1015
                && card.id() < 2000).count());
        // when: three rounds of one-card swaps
        var searched = improve(scorer, false, 3);
        // then: three swaps, each from its own seed, and no card both in and out
        assertEquals(3, searched.kept().size());
        assertEquals(3, scorer.seeds().stream().distinct().count());
        var in = searched.kept().stream().flatMap(swap -> swap.in().stream()).map(card -> card.id()).toList();
        var out = searched.kept().stream().flatMap(swap -> swap.out().stream()).map(card -> card.id()).toList();
        assertTrue(in.stream().noneMatch(out::contains), in + " / " + out);
    }
}
