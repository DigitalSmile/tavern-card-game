package io.github.digitalsmile.tavern.roster.character;

import java.util.Map;

/// A text of the roster by language code (`en`, `ru`), English as the fallback.
///
/// @param texts the text in each language it has
public record Localized(Map<String, String> texts) {

    /// The language every text has.
    public static final String ENGLISH = "en";

    public Localized {
        texts = Map.copyOf(texts);
        if (!texts.containsKey(ENGLISH)) {
            throw new IllegalArgumentException("no English text in " + texts);
        }
    }

    /// The text in the language `code`, English when it has none in it.
    public String in(String code) {
        return texts.getOrDefault(code, texts.get(ENGLISH));
    }

    /// Whether it has its own text in the language `code`.
    public boolean has(String code) {
        return texts.containsKey(code);
    }
}
