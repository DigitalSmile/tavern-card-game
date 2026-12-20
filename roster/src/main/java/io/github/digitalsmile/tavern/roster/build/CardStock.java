package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/// The cards a Deck builder may build from (game-flow 3.3, ADR 0181): card id to the copies held. A
/// Character's Collection in a Run, its Predefined deck and Unbound pool outside one, or the whole card pool.
///
/// @param copies each card's copies, all positive
public record CardStock(Map<Integer, Integer> copies) {

    /// No cards.
    public static final CardStock EMPTY = new CardStock(Map.of());

    public CardStock {
        copies.forEach((card, count) -> {
            if (count <= 0) {
                throw new IllegalArgumentException(count + " copies of card " + card);
            }
        });
        copies = Map.copyOf(new TreeMap<>(copies));
    }

    /// The main cards of `list`.
    public static CardStock of(DeckList list) {
        return EMPTY.plus(list.cardIds());
    }

    /// One copy of each of `cards`, as many as each holds `copies`.
    public static CardStock each(Collection<CardDef> cards, int copies) {
        var next = new TreeMap<Integer, Integer>();
        cards.forEach(card -> next.put(card.id(), copies));
        return new CardStock(next);
    }

    /// This stock and one copy of each of `cards` more.
    public CardStock plus(Collection<Integer> cards) {
        var next = new TreeMap<>(copies);
        cards.forEach(card -> next.merge(card, 1, Integer::sum));
        return new CardStock(next);
    }

    /// This stock and `other`'s copies more.
    public CardStock plus(CardStock other) {
        var next = new TreeMap<>(copies);
        other.copies.forEach((card, count) -> next.merge(card, count, Integer::sum));
        return new CardStock(next);
    }

    /// The copies of `card` held.
    public int of(int card) {
        return copies.getOrDefault(card, 0);
    }

    /// The copies held in all.
    public int size() {
        return copies.values().stream().mapToInt(Integer::intValue).sum();
    }
}
