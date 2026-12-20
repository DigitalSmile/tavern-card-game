package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;

/// One or two cards out of a deck and as many in (game-flow 3.3: "Propose one-card and two-card swaps",
/// ADR 0187).
///
/// @param out the cards that leave, one copy each
/// @param in  the cards that come in
public record Swap(List<CardDef> out, List<CardDef> in) {

    public Swap {
        out = List.copyOf(out);
        in = List.copyOf(in);
        if (out.isEmpty() || out.size() != in.size() || out.size() > 2) {
            throw new IllegalArgumentException("a swap trades one or two cards: " + out.size() + " for " + in.size());
        }
    }

    /// `deck` with this swap made.
    ///
    /// @throws IllegalArgumentException when the deck lacks a card that leaves
    public Deck apply(Deck deck) {
        var cards = new ArrayList<>(deck.cards());
        for (var card : out) {
            int at = -1;
            for (int i = 0; i < cards.size() && at < 0; i++) {
                at = cards.get(i).id() == card.id() ? i : -1;
            }
            if (at < 0) {
                throw new IllegalArgumentException("the deck holds no " + card.id() + " to swap out");
            }
            cards.remove(at);
        }
        cards.addAll(in);
        return new Deck(deck.leader(), deck.stratagem(), cards);
    }

    /// The swap read in card ids, `out → in`.
    @Override
    public String toString() {
        return out.stream().map(CardDef::id).toList() + " -> " + in.stream().map(CardDef::id).toList();
    }
}
