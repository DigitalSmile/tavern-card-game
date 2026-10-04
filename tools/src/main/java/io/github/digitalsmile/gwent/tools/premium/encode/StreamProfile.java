package io.github.digitalsmile.gwent.tools.premium.encode;

import java.util.List;

/// The two streams every premium card is baked into (ADR 0016). Both keep the source's 60 fps
/// and every frame, so the loop length stays the source's own, and both are cropped to the static
/// art's aspect (992:1424), so video and art are interchangeable layers of a card face.
public enum StreamProfile {

    /// The board: many play at once, so the cheaper decoder wins. VP9, no audio.
    BOARD("board", "vp9", 270, 388, false, List.of(
            "-c:v", "libvpx-vp9", "-crf", "33", "-b:v", "0", "-row-mt", "1",
            "-deadline", "good", "-cpu-used", "2")),

    /// The inspect view: one at a time, so quality and size win. AV1 (SVT), Opus audio.
    INSPECT("inspect", "av1", 558, 800, true, List.of(
            "-c:v", "libsvtav1", "-crf", "35", "-preset", "6", "-svtav1-params", "tune=0"));

    /// Width over height of the static art (992 × 1424), which every stream is cropped to.
    public static final double ART_ASPECT = 992.0 / 1424.0;
    /// Frames between keyframes: one at the loop start, one in the middle of a 20 s loop.
    public static final int KEYFRAME_INTERVAL = 600;
    /// Opus bit rate of streams with audio.
    public static final String AUDIO_BIT_RATE = "96k";

    private final String fileSuffix;
    private final String codec;
    private final int width;
    private final int height;
    private final boolean audio;
    private final List<String> videoEncoder;

    StreamProfile(String fileSuffix, String codec, int width, int height, boolean audio, List<String> videoEncoder) {
        this.fileSuffix = fileSuffix;
        this.codec = codec;
        this.width = width;
        this.height = height;
        this.audio = audio;
        this.videoEncoder = videoEncoder;
    }

    /// `{cardId}-{suffix}.webm`.
    public String fileName(int cardId) {
        return cardId + "-" + fileSuffix + ".webm";
    }

    /// FFmpeg's (and Goldberry's) name of the video codec.
    public String codec() {
        return codec;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean audio() {
        return audio;
    }

    /// Encoder options of the video stream, without the keyframe interval and pixel format.
    public List<String> videoEncoder() {
        return videoEncoder;
    }

    /// Name in reports and on the command line.
    public String cliName() {
        return fileSuffix;
    }
}
