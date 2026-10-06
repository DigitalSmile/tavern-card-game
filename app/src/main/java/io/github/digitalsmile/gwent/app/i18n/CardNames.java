package io.github.digitalsmile.gwent.app.i18n;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.strings.CardStrings;

import java.util.Objects;
import java.util.function.IntFunction;

/// Display text of card ids: name and ability, from the dump's strings (ADR 0017) in one language
/// (ADR 0048).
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
        return of(data, Language.ENGLISH);
    }

    /// Names and abilities of `data` in `language`; a card the language lacks speaks English, and a
    /// card without a name is `#id`.
    public static CardNames of(CardData data, Language language) {
        var strings = data.strings(language.code());
        var english = data.strings(Language.ENGLISH.code());
        return new CardNames(
                id -> strings.find(id).map(CardStrings::name).filter(name -> !name.isBlank()).orElseGet(() -> data.name(id)),
                id -> strings.get(id, english).ability());
    }
}
