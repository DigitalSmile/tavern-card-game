package io.github.digitalsmile.tavern.ai.habit;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// What a card must be for a [Lean] to hold (game-flow 2.2: Habits are written against categories and
/// keywords, not card names, so they survive the Deck builder's swaps). Every given part must hold;
/// within `keywords` or `categories` one of them is enough.
///
/// @param keywords   ability keywords of the dump (`cooldown`, `zeal`); empty for any
/// @param categories categories (`Soldier`, `Mage`); empty for any
/// @param color      bronze or gold; empty for either
/// @param type       unit, special or artifact; empty for any
public record CardTest(Set<String> keywords, Set<String> categories, Optional<CardColor> color,
                       Optional<CardType> type) {

    /// Every card passes.
    public static final CardTest ANY = new CardTest(Set.of(), Set.of(), Optional.empty(), Optional.empty());

    public CardTest {
        keywords = Set.copyOf(keywords);
        categories = Set.copyOf(categories);
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(type, "type");
    }

    /// Whether `card` passes.
    public boolean matches(CardDef card) {
        return (keywords.isEmpty() || card.keywords().stream().anyMatch(keywords::contains))
                && (categories.isEmpty() || card.categories().stream().anyMatch(categories::contains))
                && color.map(wanted -> wanted == card.color()).orElse(true)
                && type.map(wanted -> wanted == card.type()).orElse(true);
    }
}
