package io.github.digitalsmile.gwent.cards.strings;

import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/// Card strings of one locale, loaded from `strings/{locale}.json` written by card-import.
public final class StringTable {

    private final String locale;
    private final Map<Integer, CardStrings> strings;

    private StringTable(String locale, Map<Integer, CardStrings> strings) {
        this.locale = locale;
        this.strings = Map.copyOf(strings);
    }

    /// @param cardData card-import output directory
    public static StringTable load(Path cardData, String locale) throws IOException {
        return parse(locale, JsonReader.read(cardData.resolve("strings").resolve(locale + ".json")).asObject());
    }

    public static StringTable parse(String locale, JsonObject document) {
        var strings = new HashMap<Integer, CardStrings>();
        document.members().forEach((id, value) -> {
            var s = value.asObject();
            strings.put(Integer.valueOf(id), new CardStrings(
                    s.string("name", ""),
                    s.string("category", ""),
                    s.string("ability", ""),
                    s.string("abilityHtml", ""),
                    s.string("keywordHtml", ""),
                    s.string("flavor", "")));
        });
        return new StringTable(locale, strings);
    }

    public String locale() {
        return locale;
    }

    public Optional<CardStrings> find(int cardId) {
        return Optional.ofNullable(strings.get(cardId));
    }

    /// Strings of `cardId`, falling back to `fallback` (normally English) per card.
    public CardStrings get(int cardId, StringTable fallback) {
        return find(cardId).or(() -> fallback.find(cardId)).orElse(CardStrings.EMPTY);
    }

    public int size() {
        return strings.size();
    }
}
