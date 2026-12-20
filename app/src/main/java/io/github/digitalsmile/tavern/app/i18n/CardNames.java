package io.github.digitalsmile.tavern.app.i18n;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.strings.CardStrings;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary;

import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;

/// Display text of card ids in one language (ADR 0048): name and ability, from the dump's strings
/// (ADR 0017), and for the inspect view (ADR 0050) the rest of the card's strings and the keyword
/// glossary.
///
/// @param name     the name of a card id
/// @param ability  the plain ability text of a card id, empty without one
/// @param strings  every string of a card id: category, keyword explanations, flavour
/// @param glossary the language's keyword explanations, by key
public record CardNames(IntFunction<String> name, IntFunction<String> ability, IntFunction<CardStrings> strings,
                        KeywordGlossary glossary) {

    public CardNames {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(strings, "strings");
        Objects.requireNonNull(glossary, "glossary");
    }

    /// Names and abilities alone: no other strings, an empty glossary.
    public CardNames(IntFunction<String> name, IntFunction<String> ability) {
        this(name, ability, _ -> CardStrings.EMPTY, new KeywordGlossary("", Map.of()));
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
                id -> strings.get(id, english).ability(),
                id -> strings.get(id, english),
                data.glossary(language.code()));
    }
}
