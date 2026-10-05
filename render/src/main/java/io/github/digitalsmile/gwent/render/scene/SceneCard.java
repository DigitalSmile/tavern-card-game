package io.github.digitalsmile.gwent.render.scene;

import io.github.digitalsmile.gwent.render.card.CardLook;

import java.util.Objects;

/// A card in the scene.
///
/// @param key the caller's id for it, unique in the scene: what hover and selection report
public record SceneCard(int key, Placement placement, CardLook look) {

    public SceneCard {
        Objects.requireNonNull(placement, "placement");
        Objects.requireNonNull(look, "look");
    }
}
