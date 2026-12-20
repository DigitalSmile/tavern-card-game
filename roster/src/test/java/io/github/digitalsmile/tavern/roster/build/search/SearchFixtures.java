package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.GreedyBuilder;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/// Synthetic cards for the search's tests: 20 Northern Realms bronze units (ids 1000…) costing 5 and 10
/// Northern Realms golds (2000…) costing 10, valued by id, the lower the better.
final class SearchFixtures {

    static final DeckRules MODERN = DeckRules.modern(RuleSet.STANDARD);
    static final List<CardDef> CARDS = cards();
    static final CardCatalog CATALOG = CardCatalog.of(withCommand(CARDS));
    static final SwapProposals PROPOSALS = new SwapProposals(CATALOG, RuleSet.STANDARD);
    /// The lower the id within its kind, the better; golds above bronzes.
    static final ToDoubleFunction<CardDef> VALUE = card -> card.id() >= 2000 ? 30 - (card.id() - 2000)
            : 20 - (card.id() - 1000) * 0.5;

    private SearchFixtures() {
    }

    private static List<CardDef> cards() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 20; i++) {
            cards.add(TestCards.unit(1000 + i, 4, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5));
        }
        for (int i = 0; i < 10; i++) {
            cards.add(TestCards.unit(2000 + i, 9, Faction.NORTHERN_REALMS, CardColor.GOLD, 10));
        }
        return List.copyOf(cards);
    }

    private static List<CardDef> withCommand(List<CardDef> cards) {
        var all = new ArrayList<>(cards);
        all.add(TestCards.LEADER);
        all.add(TestCards.STRATAGEM);
        return all;
    }

    /// Two copies of everything.
    static CardStock stock() {
        return CardStock.each(CARDS, 2);
    }

    /// The greedy deck of [#stock] by [#VALUE].
    static Deck greedy() {
        return new GreedyBuilder(CATALOG, RuleSet.STANDARD).build(TestCards.LEADER, TestCards.STRATAGEM, stock(), MODERN,
                VALUE).orElseThrow();
    }

    static CardDef card(int id) {
        return CATALOG.find(id).orElseThrow();
    }

    static boolean holds(Deck deck, int id) {
        return deck.cards().stream().anyMatch(card -> card.id() == id);
    }
}
