package io.github.digitalsmile.tavern.cards.dump;

import io.github.digitalsmile.tavern.json.JsonObject;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// One card record of the card database dump (`data.json`).
///
/// @param cardId     card id, the key of every per-card asset (page, premium video)
/// @param artId      picture id, shared by variants that use the same art
/// @param audioId    voice set id; the line file names themselves are only on the card page
/// @param attributes typed attributes
/// @param texts      localized texts keyed by the dump's locale code (`en`, `ru`, `cn`, …)
/// @param raw        the untouched source record, copied verbatim into grabber output
public record DumpCard(
        int cardId,
        int artId,
        int audioId,
        DumpAttributes attributes,
        Map<String, LocalizedText> texts,
        JsonObject raw) {

    public DumpCard {
        Objects.requireNonNull(attributes, "attributes");
        texts = Map.copyOf(texts);
        Objects.requireNonNull(raw, "raw");
    }

    public Optional<LocalizedText> text(String locale) {
        return Optional.ofNullable(texts.get(locale));
    }
}
