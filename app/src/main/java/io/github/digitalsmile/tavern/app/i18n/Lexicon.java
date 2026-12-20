package io.github.digitalsmile.tavern.app.i18n;

import java.util.Objects;

/// Everything the match says, in one language (ADR 0048): the HUD's texts and the cards' names.
public record Lexicon(Texts texts, CardNames cards) {

    public Lexicon {
        Objects.requireNonNull(texts, "texts");
        Objects.requireNonNull(cards, "cards");
    }

    public Language language() {
        return texts.language();
    }

    /// The text of `key` with `args`.
    public String get(Msg key, Object... args) {
        return texts.get(key, args);
    }

    /// `phrase` said now, card names in this language.
    public String say(Phrase phrase) {
        return texts.say(phrase, cards.name());
    }

    /// The name of the card with `cardId`.
    public String name(int cardId) {
        return cards.name().apply(cardId);
    }
}
