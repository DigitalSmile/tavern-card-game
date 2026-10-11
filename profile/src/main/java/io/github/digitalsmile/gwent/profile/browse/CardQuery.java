package io.github.digitalsmile.gwent.profile.browse;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/// The deck builder's and the collection's filters (plan section 9: "deck builder (filters, …)",
/// ADR 0075). An empty set lets every value through.
///
/// @param factions     factions shown
/// @param types        card types shown
/// @param colors       colors shown
/// @param minProvision cheapest provision cost shown
/// @param maxProvision dearest provision cost shown
/// @param minPower     weakest printed power shown; with [#maxPower], a range other than every power shows units
///                     alone, as only they have power (ADR 0193)
/// @param maxPower     strongest printed power shown
/// @param text         words the card's name or one of its categories must contain, any case; blank for all
/// @param ownedOnly    only cards the player owns
public record CardQuery(Set<Faction> factions, Set<CardType> types, Set<CardColor> colors, int minProvision,
                        int maxProvision, int minPower, int maxPower, String text, boolean ownedOnly) {

    /// Every card.
    public static final CardQuery ALL = new CardQuery(Set.of(), Set.of(), Set.of(), 0, Integer.MAX_VALUE, 0,
            Integer.MAX_VALUE, "", false);

    public CardQuery {
        factions = factions.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(factions));
        types = types.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(types));
        colors = colors.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(colors));
        if (minProvision < 0 || maxProvision < minProvision) {
            throw new IllegalArgumentException("provisions " + minProvision + " to " + maxProvision);
        }
        if (minPower < 0 || maxPower < minPower) {
            throw new IllegalArgumentException("power " + minPower + " to " + maxPower);
        }
        text = Objects.requireNonNull(text, "text").strip();
    }

    public CardQuery withFactions(Set<Faction> value) {
        return new CardQuery(value, types, colors, minProvision, maxProvision, minPower, maxPower, text, ownedOnly);
    }

    public CardQuery withTypes(Set<CardType> value) {
        return new CardQuery(factions, value, colors, minProvision, maxProvision, minPower, maxPower, text, ownedOnly);
    }

    public CardQuery withColors(Set<CardColor> value) {
        return new CardQuery(factions, types, value, minProvision, maxProvision, minPower, maxPower, text, ownedOnly);
    }

    public CardQuery withProvisions(int min, int max) {
        return new CardQuery(factions, types, colors, min, max, minPower, maxPower, text, ownedOnly);
    }

    /// Units of printed power `min` to `max`; 0 to `Integer.MAX_VALUE` lets every card through again.
    public CardQuery withPower(int min, int max) {
        return new CardQuery(factions, types, colors, minProvision, maxProvision, min, max, text, ownedOnly);
    }

    /// Whether the power is filtered: then units alone pass.
    public boolean powerFiltered() {
        return minPower != 0 || maxPower != Integer.MAX_VALUE;
    }

    public CardQuery withText(String value) {
        return new CardQuery(factions, types, colors, minProvision, maxProvision, minPower, maxPower, value, ownedOnly);
    }

    public CardQuery withOwnedOnly(boolean value) {
        return new CardQuery(factions, types, colors, minProvision, maxProvision, minPower, maxPower, text, value);
    }

    /// Whether `card`, called `name` in the player's language, passes every filter but ownership,
    /// which only the collection can answer.
    public boolean matches(CardDef card, String name) {
        return (factions.isEmpty() || factions.contains(card.faction()))
                && (types.isEmpty() || types.contains(card.type()))
                && (colors.isEmpty() || colors.contains(card.color()))
                && card.provision() >= minProvision && card.provision() <= maxProvision
                && (!powerFiltered() || card.type() == CardType.UNIT && card.power() >= minPower && card.power() <= maxPower)
                && matchesText(card, name);
    }

    /// Every word of the text is in the name or in a category.
    private boolean matchesText(CardDef card, String name) {
        if (text.isEmpty()) {
            return true;
        }
        var haystack = new StringBuilder(name.toLowerCase(Locale.ROOT));
        card.categories().forEach(category -> haystack.append('\n').append(category.toLowerCase(Locale.ROOT)));
        for (var word : text.toLowerCase(Locale.ROOT).split("\\s+")) {
            if (haystack.indexOf(word) < 0) {
                return false;
            }
        }
        return true;
    }
}
