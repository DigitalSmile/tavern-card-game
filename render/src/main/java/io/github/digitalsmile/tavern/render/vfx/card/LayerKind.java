package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.render.vfx.Layer;

import java.util.Locale;

/// The kinds of an effect's layers, as an entry names them to drop them from its class effect, or
/// to add one (ADR 0070).
public enum LayerKind {
    BURST,
    TRACK,
    SHAKE,
    LIGHT,
    RIBBON,
    DECAL,
    RIPPLE,
    IMPULSE;

    /// The kind of `layer`.
    public static LayerKind of(Layer layer) {
        return switch (layer) {
            case Layer.Burst _ -> BURST;
            case Layer.Track _ -> TRACK;
            case Layer.Shake _ -> SHAKE;
            case Layer.Light _ -> LIGHT;
            case Layer.Ribbon _ -> RIBBON;
            case Layer.Decal _ -> DECAL;
            case Layer.Ripple _ -> RIPPLE;
            case Layer.Impulse _ -> IMPULSE;
        };
    }

    /// `burst`, `track`, …: the word in an entry's file.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// The kind of word `text`.
    ///
    /// @throws IllegalArgumentException for another word
    public static LayerKind parse(String text) {
        for (var kind : values()) {
            if (kind.key().equals(text)) {
                return kind;
            }
        }
        throw new IllegalArgumentException("no layer kind '" + text + "'");
    }
}
