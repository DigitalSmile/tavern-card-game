package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.profile.browse.CardOrder;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/// A deck being built (ADR 0075): resolved cards, kept in [CardOrder#CANONICAL] so that the same
/// cards always make the same list (the engine shuffles from the list's order). Immutable; the
/// [DeckBuilder] decides which edits are allowed and makes the next draft.
///
/// @param name      the deck's name
/// @param leader    leader ability; its faction is the deck's
/// @param stratagem the stratagem
/// @param cards     main cards, in canonical order
public record DeckDraft(String name, CardDef leader, CardDef stratagem, List<CardDef> cards) {

    public DeckDraft {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(leader, "leader");
        Objects.requireNonNull(stratagem, "stratagem");
        var sorted = new ArrayList<>(cards);
        sorted.sort(CardOrder.CANONICAL);
        cards = List.copyOf(sorted);
    }

    public Faction faction() {
        return leader.faction();
    }

    /// Copies of `cardId` among the main cards.
    public int copies(int cardId) {
        return (int) cards.stream().filter(card -> card.id() == cardId).count();
    }

    /// The main cards grouped by card, in canonical order.
    public List<DeckEntry> entries() {
        var grouped = new LinkedHashMap<Integer, DeckEntry>();
        for (var card : cards) {
            grouped.merge(card.id(), new DeckEntry(card, 1), (held, _) -> new DeckEntry(held.card(), held.copies() + 1));
        }
        return List.copyOf(grouped.values());
    }

    public DeckDraft withName(String value) {
        return new DeckDraft(value, leader, stratagem, cards);
    }

    DeckDraft withLeader(CardDef value) {
        return new DeckDraft(name, value, stratagem, cards);
    }

    DeckDraft withStratagem(CardDef value) {
        return new DeckDraft(name, leader, value, cards);
    }

    DeckDraft plus(CardDef card) {
        var more = new ArrayList<>(cards);
        more.add(card);
        return new DeckDraft(name, leader, stratagem, more);
    }

    /// This draft with one copy of `cardId` fewer; the same draft when it holds none.
    public DeckDraft minus(int cardId) {
        var fewer = new ArrayList<>(cards);
        for (int i = fewer.size() - 1; i >= 0; i--) {
            if (fewer.get(i).id() == cardId) {
                fewer.remove(i);
                return new DeckDraft(name, leader, stratagem, fewer);
            }
        }
        return this;
    }

    /// The deck as the rules take it.
    public Deck deck() {
        return new Deck(leader, stratagem, cards);
    }

    /// The deck to keep in the profile.
    ///
    /// @throws IllegalArgumentException when the name is blank or too long ([SavedDeck])
    public SavedDeck save() {
        return new SavedDeck(name, DeckList.of(deck()));
    }
}
