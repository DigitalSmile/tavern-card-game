package io.github.digitalsmile.tavern.cards.strings;

import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/// Card strings of one locale, read from the dump's per-locale texts (ADR 0017).
public final class StringTable {

    private final String locale;
    private final Map<Integer, CardStrings> strings;

    private StringTable(String locale, Map<Integer, CardStrings> strings) {
        this.locale = locale;
        this.strings = Map.copyOf(strings);
    }

    /// Strings of the cards in `pool` that the dump has in `locale` (`en`, `ru`, …).
    public static StringTable from(Dump dump, String locale, CardCatalog pool) {
        var strings = new HashMap<Integer, CardStrings>();
        for (var card : dump.cards()) {
            if (pool.find(card.cardId()).isEmpty()) {
                continue;
            }
            card.text(locale).ifPresent(t -> strings.put(card.cardId(), new CardStrings(
                    t.name(), t.category(), t.ability(), t.abilityHtml(), t.keywordHtml(), t.flavor())));
        }
        return new StringTable(locale, strings);
    }

    /// A table over given strings, e.g. in tests.
    public static StringTable of(String locale, Map<Integer, CardStrings> strings) {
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
