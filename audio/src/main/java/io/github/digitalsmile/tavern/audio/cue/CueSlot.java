package io.github.digitalsmile.tavern.audio.cue;

import java.util.List;

/// One cue of the cue map: an id the game plays and the audio pack files that sound it.
///
/// @param id       cue id (`card.land.gold`, `hit.fire`, `status.lock`)
/// @param bus      the bus the design puts it on
/// @param variants how many files the design asks for (played round-robin); 0 when it sets none
/// @param loop     whether the cue loops until stopped (row effect beds, music, ambience)
/// @param files    files below the audio pack root, `/`-separated; empty while unmapped
public record CueSlot(String id, Bus bus, int variants, boolean loop, List<String> files) {

    public CueSlot {
        if (id.isBlank()) {
            throw new IllegalArgumentException("blank cue id");
        }
        if (variants < 0) {
            throw new IllegalArgumentException(id + ": negative variants");
        }
        files = List.copyOf(files);
    }

    /// Whether at least one file sounds the cue.
    public boolean mapped() {
        return !files.isEmpty();
    }
}
