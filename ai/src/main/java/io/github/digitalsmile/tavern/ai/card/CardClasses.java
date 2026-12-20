package io.github.digitalsmile.tavern.ai.card;

import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/// The classes of every card a Character may meet, by card id (ADR 0105). `:roster` works them out
/// from the cards' ability texts; a card it does not know has none.
public final class CardClasses {

    /// Knows no card: every rule that needs a class lets everything through.
    public static final CardClasses NONE = new CardClasses(Map.of());

    private final Map<Integer, Set<CardClass>> byCard;

    private CardClasses(Map<Integer, Set<CardClass>> byCard) {
        var copy = new HashMap<Integer, Set<CardClass>>();
        byCard.forEach((id, classes) -> copy.put(id, classes.isEmpty() ? Set.of()
                : Set.copyOf(EnumSet.copyOf(classes))));
        this.byCard = Map.copyOf(copy);
    }

    /// The classes of `byCard`'s cards.
    public static CardClasses of(Map<Integer, Set<CardClass>> byCard) {
        return new CardClasses(byCard);
    }

    /// The classes of `card`.
    public Set<CardClass> of(CardDef card) {
        return byCard.getOrDefault(card.id(), Set.of());
    }

    /// Whether `card` is of `type`.
    public boolean is(CardDef card, CardClass type) {
        return of(card).contains(type);
    }

    /// Cards with a class.
    public int size() {
        return byCard.size();
    }
}
