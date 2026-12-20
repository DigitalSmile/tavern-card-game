package io.github.digitalsmile.tavern.json;

import java.util.Locale;
import java.util.Optional;

/// An enum constant's word in the game's files, on the wire and on the command line: its name in
/// lower case with `-` for `_` (`WINNER_TAKES_ALL` ↔ `winner-takes-all`, `NILFGAARD` ↔ `nilfgaard`).
///
/// A word matches exactly: `Winner-Takes-All` and `winner_takes_all` are no words.
public final class Words {

    private Words() {
    }

    /// The word of `value`: `NORTHERN_REALMS` → `northern-realms`.
    public static String of(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The word of a type: its simple name in lower case with `-` between its words (`HandPicked` →
    /// `hand-picked`, `Held` → `held`).
    public static String ofType(Class<?> type) {
        var name = type.getSimpleName();
        var word = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                word.append('-');
            }
            word.append(Character.toLowerCase(c));
        }
        return word.toString();
    }

    /// The constant of `type` whose word is `word`; empty for another word.
    public static <E extends Enum<E>> Optional<E> find(Class<E> type, String word) {
        for (var constant : type.getEnumConstants()) {
            if (of(constant).equals(word)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /// The constant of `type` whose word is `word`, for a file being read.
    ///
    /// @throws JsonException for another word: `unknown faction 'redania'`, `unknown cup preset 'x'`
    public static <E extends Enum<E>> E parse(Class<E> type, String word) {
        return find(type, word).orElseThrow(() -> new JsonException("unknown " + noun(type) + " '" + word + "'"));
    }

    /// `CupPreset` → `cup preset`.
    private static String noun(Class<?> type) {
        return ofType(type).replace('-', ' ');
    }
}
