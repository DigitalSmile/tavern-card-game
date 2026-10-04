package io.github.digitalsmile.gwent.tools.probe.analysis;

/// Ways a file can differ from what the rest of the set has in common.
public enum Deviation {
    /// The probe could not read it at all.
    UNREADABLE,
    /// No video track.
    NO_VIDEO,
    /// Video codec, size or pixel format differs from the most common one.
    VIDEO_FORMAT,
    /// Frame rate differs from the most common one, or is unknown while the others state one (a
    /// loop at another rate hitches at its seam).
    FRAME_RATE,
    /// No audio track while most files have one.
    NO_AUDIO,
    /// Audio codec, sample rate or channel count differs from the most common one.
    AUDIO_FORMAT,
    /// The container does not say how long it is.
    NO_DURATION,
    /// Length further from the median than the tolerance (loop length outlier).
    DURATION
}
