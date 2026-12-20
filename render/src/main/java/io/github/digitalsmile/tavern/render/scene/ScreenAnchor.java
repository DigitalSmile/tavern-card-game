package io.github.digitalsmile.tavern.render.scene;

/// Where a point of a scene card lands on the screen, as fractions of the view (0..1, top left
/// origin): what the overlay places a card's label at.
///
/// @param key the card's key
/// @param fx  across the view
/// @param fy  down the view
public record ScreenAnchor(int key, float fx, float fy) {
}
