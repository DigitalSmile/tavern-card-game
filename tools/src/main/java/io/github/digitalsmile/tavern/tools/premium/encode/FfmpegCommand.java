package io.github.digitalsmile.tavern.tools.premium.encode;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// The FFmpeg command line that bakes one stream. Pure data, so the exact options are tested.
public final class FfmpegCommand {

    private FfmpegCommand() {
    }

    /// Video filter: centered crop to the art's aspect, Lanczos scale to the profile's size,
    /// square pixels.
    public static String filter(StreamProfile profile) {
        var aspect = "%d/%d".formatted(992, 1424);
        return String.format(Locale.ROOT, "crop=w='min(iw,ih*%s)':h='min(ih,iw/(%s))',scale=%d:%d:flags=lanczos,setsar=1",
                aspect, aspect, profile.width(), profile.height());
    }

    /// Arguments for `ffmpeg` (the executable first) baking `source` into `target` as WebM.
    public static List<String> arguments(String ffmpeg, Path source, StreamProfile profile, Path target) {
        var args = new ArrayList<String>(List.of(ffmpeg, "-hide_banner", "-nostdin", "-loglevel", "error", "-y",
                "-i", source.toString(),
                "-map", "0:v:0"));
        if (profile.audio()) {
            args.addAll(List.of("-map", "0:a:0?"));
        }
        args.addAll(List.of("-map_metadata", "-1", "-fps_mode", "passthrough", "-vf", filter(profile),
                "-pix_fmt", "yuv420p", "-g", Integer.toString(StreamProfile.KEYFRAME_INTERVAL)));
        args.addAll(profile.videoEncoder());
        if (profile.audio()) {
            args.addAll(List.of("-c:a", "libopus", "-b:a", StreamProfile.AUDIO_BIT_RATE));
        } else {
            args.add("-an");
        }
        args.addAll(List.of("-f", "webm", target.toString()));
        return List.copyOf(args);
    }
}
