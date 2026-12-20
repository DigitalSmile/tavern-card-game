package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.Words;

/// How a [WireCodec] names an enum's constants and a sealed interface's records.
public enum Naming {
    /// As declared: `NORTHERN_REALMS`, `HandPicked`. The wire's.
    DECLARED,
    /// As [Words] has them: `northern-realms`, `hand-picked`. The game's files'.
    WORDS;

    /// The name of `constant`.
    String of(Enum<?> constant) {
        return this == DECLARED ? constant.name() : Words.of(constant);
    }

    /// The name of the record `variant`.
    String of(Class<?> variant) {
        return this == DECLARED ? variant.getSimpleName() : Words.ofType(variant);
    }
}
