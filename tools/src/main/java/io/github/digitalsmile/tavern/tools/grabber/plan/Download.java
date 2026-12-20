package io.github.digitalsmile.tavern.tools.grabber.plan;

import io.github.digitalsmile.tavern.tools.grabber.AssetKind;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// One planned file transfer, optionally with a fallback tried when the server answers 404
/// (the next smaller size of the same picture).
///
/// @param cardId   owning card, or 0 for shared assets (UI)
/// @param fallback what to fetch instead if this one is missing
public record Download(AssetKind kind, int cardId, URI url, Path target, Optional<Download> fallback) {

    public Download {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(fallback, "fallback");
    }

    public Download(AssetKind kind, int cardId, URI url, Path target) {
        this(kind, cardId, url, target, Optional.empty());
    }

    /// Links `largestFirst` into one download whose fallbacks are the following entries.
    public static Download chain(List<Download> largestFirst) {
        if (largestFirst.isEmpty()) {
            throw new IllegalArgumentException("empty download chain");
        }
        Optional<Download> next = Optional.empty();
        for (var d : largestFirst.reversed()) {
            next = Optional.of(new Download(d.kind(), d.cardId(), d.url(), d.target(), next));
        }
        return next.orElseThrow();
    }
}
