package io.github.digitalsmile.tavern.rules.deck;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.List;
import java.util.Objects;

/// A deck as brought to a match: leader ability, stratagem and the main cards.
///
/// The record only enforces structure (non-null slots). Whether the deck is legal under a
/// [RuleSet] is decided by [DeckValidator]; the engine
/// accepts any deck so that tests can use tiny decks.
///
/// @param leader     leader ability; its provision value is the deck's provision bonus
/// @param stratagem  the deck's stratagem
/// @param cards      main cards in list order
public record Deck(CardDef leader, CardDef stratagem, List<CardDef> cards) {

    public Deck {
        Objects.requireNonNull(leader, "leader");
        Objects.requireNonNull(stratagem, "stratagem");
        cards = List.copyOf(cards);
    }
}
