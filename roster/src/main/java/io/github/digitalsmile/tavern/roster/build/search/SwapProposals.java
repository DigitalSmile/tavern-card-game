package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/// The swaps a search pass tries (game-flow 3.3: "Propose one-card and two-card swaps", ADR 0187).
///
/// The cards that may leave are the deck's least valued, the cards that may come in the stock's most valued
/// copies the deck does not use. Every swap that keeps the deck legal is ranked by what it changes in value,
/// the least loss first: the greedy pass already took the best value, so the swaps nearest to it are the
/// choices its ratings were least sure of, and those are what the Matches are for.
///
/// @param catalog the cards' definitions
/// @param rules   the deck size, units and copy limits
public record SwapProposals(CardCatalog catalog, RuleSet rules) {

    /// The least valued cards of a deck a one-card swap may take out, and the best spare cards it may put in.
    static final int SINGLE_OUT = 8;
    static final int SINGLE_IN = 8;
    /// The same for two-card swaps, whose pairs grow quickly.
    static final int PAIR_OUT = 5;
    static final int PAIR_IN = 6;

    public SwapProposals {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(rules, "rules");
    }

    private record Ranked(Swap swap, double gain) {
    }

    /// At most `limit` legal swaps for `deck` out of `stock` under `deckRules`, ranked by `value`; with `pairs`
    /// two-card swaps too.
    public List<Swap> propose(Deck deck, CardStock stock, DeckRules deckRules, ToDoubleFunction<CardDef> value,
                              int limit, boolean pairs) {
        if (limit <= 0) {
            return List.of();
        }
        var counts = new HashMap<Integer, Integer>();
        deck.cards().forEach(card -> counts.merge(card.id(), 1, Integer::sum));
        var byValue = Comparator.comparingDouble(value::applyAsDouble).thenComparingInt(CardDef::id);
        var outs = deck.cards().stream().filter(distinct()).sorted(byValue).toList();
        var spares = spares(stock, counts).stream().sorted(byValue.reversed()).toList();
        var validator = new DeckValidator(rules);
        var ranked = new ArrayList<Ranked>();
        for (var out : outs.subList(0, Math.min(SINGLE_OUT, outs.size()))) {
            for (var in : spares.subList(0, Math.min(SINGLE_IN, spares.size()))) {
                if (in.id() != out.id()) {
                    add(ranked, new Swap(List.of(out), List.of(in)), deck, deckRules, validator, value);
                }
            }
        }
        if (pairs) {
            var twoOut = pairsOf(outs.subList(0, Math.min(PAIR_OUT, outs.size())), counts);
            var twoIn = pairsOf(spares.subList(0, Math.min(PAIR_IN, spares.size())), spareCounts(stock, counts));
            for (var out : twoOut) {
                for (var in : twoIn) {
                    if (out.stream().noneMatch(card -> in.stream().anyMatch(other -> other.id() == card.id()))) {
                        add(ranked, new Swap(out, in), deck, deckRules, validator, value);
                    }
                }
            }
        }
        return ranked.stream()
                .sorted(Comparator.comparingDouble((Ranked found) -> -found.gain())
                        .thenComparingInt(found -> found.swap().out().size())
                        .thenComparing(found -> found.swap().toString()))
                .limit(limit).map(Ranked::swap).toList();
    }

    private static void add(List<Ranked> ranked, Swap swap, Deck deck, DeckRules deckRules, DeckValidator validator,
                            ToDoubleFunction<CardDef> value) {
        if (validator.validate(swap.apply(deck), deckRules).isEmpty()) {
            double gain = swap.in().stream().mapToDouble(value).sum() - swap.out().stream().mapToDouble(value).sum();
            ranked.add(new Ranked(swap, gain));
        }
    }

    /// The cards `stock` holds more copies of than the deck uses (`counts`), within the copy limits.
    private List<CardDef> spares(CardStock stock, Map<Integer, Integer> counts) {
        var spare = spareCounts(stock, counts);
        return spare.keySet().stream().map(id -> catalog.find(id).orElseThrow()).toList();
    }

    private Map<Integer, Integer> spareCounts(CardStock stock, Map<Integer, Integer> counts) {
        var spare = new HashMap<Integer, Integer>();
        stock.copies().forEach((id, held) -> catalog.find(id)
                .filter(card -> card.implemented() && card.type() != CardType.LEADER_ABILITY
                        && card.type() != CardType.STRATAGEM)
                .ifPresent(card -> {
                    int free = Math.min(held, rules.maxCopies(card.color())) - counts.getOrDefault(id, 0);
                    if (free > 0) {
                        spare.put(id, free);
                    }
                }));
        return spare;
    }

    /// Every two of `cards`, a card twice when `copies` has two of it.
    private static List<List<CardDef>> pairsOf(List<CardDef> cards, Map<Integer, Integer> copies) {
        var pairs = new ArrayList<List<CardDef>>();
        for (int i = 0; i < cards.size(); i++) {
            if (copies.getOrDefault(cards.get(i).id(), 0) >= 2) {
                pairs.add(List.of(cards.get(i), cards.get(i)));
            }
            for (int j = i + 1; j < cards.size(); j++) {
                pairs.add(List.of(cards.get(i), cards.get(j)));
            }
        }
        return pairs;
    }

    private static Predicate<CardDef> distinct() {
        var seen = new HashSet<Integer>();
        return card -> seen.add(card.id());
    }
}
