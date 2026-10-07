package io.github.digitalsmile.gwent.profile.collection;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/// The cards a player owns (plan section 6, ADR 0075): copies by card id.
///
/// Only main cards (units, specials, artifacts) are counted; leader abilities and stratagems are
/// never collected, every implemented one is there to choose. Free play builds from
/// [#EVERYTHING], which owns as many copies of every card as a deck may hold.
///
/// @param copies     owned copies by card id, every count above 0
/// @param everything whether every card is owned without limit (free play); `copies` is empty then
public record CardCollection(SortedMap<Integer, Integer> copies, boolean everything) {

    /// Nothing owned.
    public static final CardCollection EMPTY = new CardCollection(new TreeMap<>(), false);
    /// Every card, as many copies as wanted: free play's collection.
    public static final CardCollection EVERYTHING = new CardCollection(new TreeMap<>(), true);

    public CardCollection {
        for (var entry : copies.entrySet()) {
            if (entry.getValue() <= 0) {
                throw new IllegalArgumentException(entry.getValue() + " copies of card " + entry.getKey());
            }
        }
        if (everything && !copies.isEmpty()) {
            throw new IllegalArgumentException("a collection of everything lists no copies");
        }
        copies = Collections.unmodifiableSortedMap(new TreeMap<>(copies));
    }

    /// The collection of `copies` by card id.
    public static CardCollection of(Map<Integer, Integer> copies) {
        return new CardCollection(new TreeMap<>(copies), false);
    }

    /// A collection counting each id of `cards` once per occurrence.
    public static CardCollection counting(Collection<Integer> cards) {
        var copies = new TreeMap<Integer, Integer>();
        cards.forEach(id -> copies.merge(id, 1, Integer::sum));
        return new CardCollection(copies, false);
    }

    /// Owned copies of `cardId`: [Integer#MAX_VALUE] for [#EVERYTHING].
    public int copies(int cardId) {
        return everything ? Integer.MAX_VALUE : copies.getOrDefault(cardId, 0);
    }

    public boolean owns(int cardId) {
        return copies(cardId) > 0;
    }

    /// This collection with one more copy of `cardId` (a reward, M8).
    public CardCollection add(int cardId) {
        if (everything) {
            return this;
        }
        var more = new TreeMap<>(copies);
        more.merge(cardId, 1, Integer::sum);
        return new CardCollection(more, false);
    }

    /// Distinct cards owned; 0 for [#EVERYTHING].
    public int distinct() {
        return copies.size();
    }
}
