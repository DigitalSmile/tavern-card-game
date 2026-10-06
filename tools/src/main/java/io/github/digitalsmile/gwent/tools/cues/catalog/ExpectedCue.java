package io.github.digitalsmile.gwent.tools.cues.catalog;

import io.github.digitalsmile.gwent.audio.cue.Bus;

/// A cue id the game will play, and the bus it plays on.
public record ExpectedCue(String id, Bus bus) {
}
