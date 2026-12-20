package io.github.digitalsmile.tavern.tools.cues.catalog;

import io.github.digitalsmile.tavern.audio.cue.Bus;

/// A cue id the game will play, and the bus it plays on.
public record ExpectedCue(String id, Bus bus) {
}
