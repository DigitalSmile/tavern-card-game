package io.github.digitalsmile.tavern.faces.atlas;

import java.util.Locale;

/// The atlases the frame set is baked into (design system, asset manifest).
public enum AtlasKind {
    /// Face layers drawn in card space: borders, banners, provision plates, trinkets, rarity gems,
    /// leader ability icons.
    FRAME,
    /// the card database's pre-drawn power, armor and provision numbers, 0–20, also in card space.
    NUMBERS,
    /// The faction card backs, each stretched over the whole card.
    BACKS,
    /// HUD and deck-builder icons: factions, card sets, the mulligan and leader marks. Not in card space.
    ICONS;

    /// File name stem of the atlas's pages and its name in the manifest.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
