package io.github.digitalsmile.tavern.cards.data;

import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.strings.CardStrings;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary;
import io.github.digitalsmile.tavern.cards.strings.StringTable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/// Everything the game knows about cards, read from the card database dump at runtime (ADR 0017):
/// the card pool (stats, types, categories, keywords, tokens) and the string tables. Scripts add
/// behaviour by card id only; no card value is written in code.
///
/// @param pool       cards of the five factions and Neutral, implemented where a script covers them
/// @param strings    string tables by locale
/// @param glossaries the keywords' explanations by locale (ADR 0050)
public record CardData(CardPool pool, Map<String, StringTable> strings, Map<String, KeywordGlossary> glossaries) {

    /// Locales the game ships (plan section 5: English and Russian).
    public static final List<String> LOCALES = List.of("en", "ru");

    private static final String ENGLISH = "en";

    public CardData {
        Objects.requireNonNull(pool, "pool");
        strings = Map.copyOf(strings);
        glossaries = Map.copyOf(glossaries);
    }

    /// Reads `data.json` and builds the pool and the string tables of `locales`.
    public static CardData load(Path dataJson, AbilityScripts scripts, Collection<String> locales) throws IOException {
        return from(DumpReader.read(dataJson), scripts, locales);
    }

    public static CardData from(Dump dump, AbilityScripts scripts, Collection<String> locales) {
        var pool = CardPool.from(dump, scripts);
        var strings = new LinkedHashMap<String, StringTable>();
        var glossaries = new LinkedHashMap<String, KeywordGlossary>();
        locales.forEach(locale -> {
            strings.put(locale, StringTable.from(dump, locale, pool));
            glossaries.put(locale, KeywordGlossary.from(dump, locale));
        });
        return new CardData(pool, strings, glossaries);
    }

    /// The game's card data: the dump [DataFile] locates, with the standard scripts. Loaded once
    /// per process, on first use.
    ///
    /// @throws MissingCardDataException if there is no dump
    public static CardData standard() {
        // Fails with the explanation before the holder is initialised, so a later call can retry.
        DataFile.locate();
        return Standard.DATA;
    }

    /// Strings of `locale`; an empty table for a locale that wasn't loaded.
    public StringTable strings(String locale) {
        return strings.getOrDefault(locale, StringTable.of(locale, Map.of()));
    }

    /// The keyword glossary of `locale`; an empty one for a locale that wasn't loaded.
    public KeywordGlossary glossary(String locale) {
        return glossaries.getOrDefault(locale, new KeywordGlossary(locale, Map.of()));
    }

    /// English name of a card, or `#id` when the dump has none.
    public String name(int cardId) {
        return strings(ENGLISH).find(cardId).map(CardStrings::name).filter(n -> !n.isBlank()).orElse("#" + cardId);
    }

    /// Lazy holder: the first [#standard()] call reads the dump.
    private static final class Standard {

        static final CardData DATA = load();

        private static CardData load() {
            try {
                return CardData.load(DataFile.locate(), ScriptRegistry.standard(), LOCALES);
            } catch (IOException e) {
                throw new UncheckedIOException("cannot read the card data", e);
            }
        }
    }
}
