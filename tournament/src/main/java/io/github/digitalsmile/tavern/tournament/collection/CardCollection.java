package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/// The cards an entrant owns in a Modern Run (game-flow glossary "Collection", 4.3; ADR 0183): its Bound cards,
/// which cannot be staked, and its Unbound cards, which can. Bound are a Character's Predefined deck, and a
/// person's Conscripts and cards available as one.
///
/// @param bound   the cards that cannot be staked
/// @param unbound the cards that can
public record CardCollection(CardStock bound, CardStock unbound) {

    public CardCollection {
        Objects.requireNonNull(bound, "bound");
        Objects.requireNonNull(unbound, "unbound");
    }

    /// A person's Collection at the start of a Run (game-flow 4.3: "The cards of that deck are the person's
    /// Collection"): each card as many times as the starting deck that holds it most, so decks of a Lineup may
    /// share cards (7.3: "each deck is checked against the Collection on its own"). Cards available as Conscripts
    /// are Bound.
    public static CardCollection person(List<Deck> decks, StarterPool starter) {
        var bound = new TreeMap<Integer, Integer>();
        var unbound = new TreeMap<Integer, Integer>();
        for (var deck : decks) {
            var copies = new TreeMap<Integer, Integer>();
            deck.cards().forEach(card -> copies.merge(card.id(), 1, Integer::sum));
            copies.forEach((card, count) -> (starter.isConscript(card) ? bound : unbound).merge(card, count, Math::max));
        }
        return new CardCollection(new CardStock(bound), new CardStock(unbound));
    }

    /// A Character's Collection at the start of a Run (game-flow 4.3: "A Character starts with its Predefined
    /// deck (Bound) and its Unbound pool"): `deck`'s cards and one copy of each of `pool`.
    public static CardCollection character(DeckList deck, List<CardDef> pool) {
        return new CardCollection(CardStock.of(deck), CardStock.EMPTY.plus(pool.stream().map(CardDef::id).toList()));
    }

    /// Every card owned.
    public CardStock all() {
        return bound.plus(unbound);
    }

    /// The copies of `list`'s main cards the Collection lacks, by card id; empty when it holds them all.
    public Map<Integer, Integer> missing(DeckList list) {
        var wanted = CardStock.of(list);
        var all = all();
        var missing = new TreeMap<Integer, Integer>();
        wanted.copies().forEach((card, count) -> {
            if (count > all.of(card)) {
                missing.put(card, count - all.of(card));
            }
        });
        return missing;
    }
}
