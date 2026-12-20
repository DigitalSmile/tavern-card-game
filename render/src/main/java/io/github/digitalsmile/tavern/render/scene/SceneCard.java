package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.card.CardLook;

import java.util.Objects;

/// A card in the scene.
///
/// @param key  the caller's id for it, unique in the scene: what hover and selection report
/// @param card the card it is (the dump's card id), whose effect entries it plays (ADR 0070);
///             [#NO_CARD] when it is not known (a hidden card)
public record SceneCard(int key, Placement placement, CardLook look, int card) {

    /// The card is not known.
    public static final int NO_CARD = -1;

    public SceneCard {
        Objects.requireNonNull(placement, "placement");
        Objects.requireNonNull(look, "look");
    }

    /// A card whose identity is not known.
    public SceneCard(int key, Placement placement, CardLook look) {
        this(key, placement, look, NO_CARD);
    }

    /// This card drawn with `value`.
    public SceneCard withLook(CardLook value) {
        return new SceneCard(key, placement, value, card);
    }
}
