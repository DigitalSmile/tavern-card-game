package io.github.digitalsmile.tavern.app.i18n;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/// A text kept to be said later, in whatever language is current then (ADR 0048): a key and its
/// arguments. Card names are kept as card ids and other texts as phrases, so a log written in
/// English reads in Russian after a switch.
///
/// @param args numbers, plain strings, [CardName]s and nested phrases
public record Phrase(Msg key, List<Object> args) {

    /// A card's name, looked up when the phrase is said.
    public record CardName(int cardId) {
    }

    public Phrase {
        Objects.requireNonNull(key, "key");
        args = List.copyOf(args);
        for (var arg : args) {
            if (!(arg instanceof Integer || arg instanceof String || arg instanceof CardName || arg instanceof Phrase)) {
                throw new IllegalArgumentException(key + ": an argument is a number, a string, a card or a phrase, not "
                        + arg.getClass().getSimpleName());
            }
        }
    }

    public static Phrase of(Msg key, Object... args) {
        return new Phrase(key, Arrays.asList(args));
    }

    /// The name of the card with `cardId`, as an argument.
    public static CardName card(int cardId) {
        return new CardName(cardId);
    }
}
