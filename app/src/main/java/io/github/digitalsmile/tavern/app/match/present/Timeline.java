package io.github.digitalsmile.tavern.app.match.present;

import java.util.List;

/// What one action looks like (ADR 0044): keyframes in time order, the first at 0, and how long
/// input stays locked: until the last keyframe's cards have arrived (design system 7, "blocking").
///
/// @param keyframes the table at each beat
/// @param blocking  seconds from the start until the human may act again
public record Timeline(List<Keyframe> keyframes, double blocking) {

    public Timeline {
        keyframes = List.copyOf(keyframes);
        if (keyframes.isEmpty()) {
            throw new IllegalArgumentException("a timeline has at least its first keyframe");
        }
        if (keyframes.getFirst().at() != 0) {
            throw new IllegalArgumentException("a timeline starts at 0");
        }
    }

    /// The table the timeline ends with.
    public Keyframe last() {
        return keyframes.getLast();
    }
}
