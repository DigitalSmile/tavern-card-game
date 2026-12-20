package io.github.digitalsmile.tavern.app.settings;

import java.util.Locale;

/// A volume the player sets (game-flow 7.2): the master and the three groups under it. Effects
/// drives the SFX, UI and ambience buses of the design system's mix (8.1).
public enum AudioBus {
    MASTER,
    MUSIC,
    EFFECTS,
    VOICE;

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
