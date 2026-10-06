package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.strings.CardStrings;

import java.util.Objects;
import java.util.function.IntFunction;

/// Display text of card ids: name and ability, from the dump's strings (ADR 0017).
///
/// @param name    the name of a card id
/// @param ability the plain ability text of a card id, empty without one
public record CardNames(IntFunction<String> name, IntFunction<String> ability) {

    public CardNames {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ability, "ability");
    }

    /// English names and abilities of `data`.
    public static CardNames english(CardData data) {
        var strings = data.strings("en");
        return new CardNames(data::name, id -> strings.find(id).map(CardStrings::ability).orElse(""));
    }
}
