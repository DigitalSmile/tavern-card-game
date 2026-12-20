package io.github.digitalsmile.tavern.profile.browse;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.Comparator;
import java.util.function.IntFunction;

/// The orders cards are listed in (ADR 0075). The deck builder lists both its grid and its deck
/// the way the original does: dearest first, gold before bronze.
public final class CardOrder {

    /// Leader abilities, then gold, then bronze.
    private static final Comparator<CardDef> COLOR = Comparator.comparingInt(card -> switch (card.color()) {
        case CardColor.LEADER -> 0;
        case CardColor.GOLD -> 1;
        case CardColor.BRONZE -> 2;
    });

    /// Provision descending, gold before bronze, then id: the order a deck's cards are kept in,
    /// independent of the language.
    public static final Comparator<CardDef> CANONICAL = Comparator.comparingInt(CardDef::provision).reversed()
            .thenComparing(COLOR)
            .thenComparingInt(CardDef::id);

    private CardOrder() {
    }

    /// Provision descending, gold before bronze, then by `names` (the player's language), then id.
    public static Comparator<CardDef> byCost(IntFunction<String> names) {
        return Comparator.comparingInt(CardDef::provision).reversed()
                .thenComparing(COLOR)
                .thenComparing(card -> names.apply(card.id()), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(CardDef::id);
    }

    /// By `names`, then id: the collection browser's alphabetical order.
    public static Comparator<CardDef> byName(IntFunction<String> names) {
        return Comparator.<CardDef, String>comparing(card -> names.apply(card.id()), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(CardDef::id);
    }
}
