package io.github.digitalsmile.tavern.tools.premium.encode;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FfmpegCommandTest {

    private static final Path SOURCE = Path.of("dump", "premium", "112101.mp4");
    private static final Path TARGET = Path.of("out", "112101-board.webm.part");

    @Test
    void theBoardStreamIsSilentVp9() {
        var args = FfmpegCommand.arguments("ffmpeg", SOURCE, StreamProfile.BOARD, TARGET);
        assertEquals("ffmpeg", args.getFirst());
        assertEquals(TARGET.toString(), args.getLast());
        assertFollows(args, "-i", SOURCE.toString());
        assertFollows(args, "-c:v", "libvpx-vp9");
        assertFollows(args, "-f", "webm");
        assertFollows(args, "-g", "600");
        assertFollows(args, "-fps_mode", "passthrough");
        assertTrue(args.contains("-an"));
        assertFalse(args.contains("0:a:0?"));
        assertFalse(args.contains("libopus"));
    }

    @Test
    void theInspectStreamIsAv1WithOptionalOpusAudio() {
        var args = FfmpegCommand.arguments("/opt/ffmpeg", SOURCE, StreamProfile.INSPECT, TARGET);
        assertFollows(args, "-c:v", "libsvtav1");
        assertFollows(args, "-c:a", "libopus");
        assertFollows(args, "-b:a", StreamProfile.AUDIO_BIT_RATE);
        assertEquals(1, Collections.frequency(args, "0:a:0?"), "a source without audio still bakes");
        assertFalse(args.contains("-an"));
    }

    @Test
    void theFilterCropsToTheArtsAspectThenScales() {
        assertEquals("crop=w='min(iw,ih*992/1424)':h='min(ih,iw/(992/1424))',scale=270:388:flags=lanczos,setsar=1",
                FfmpegCommand.filter(StreamProfile.BOARD));
        assertTrue(FfmpegCommand.filter(StreamProfile.INSPECT).contains("scale=558:800"));
    }

    private static void assertFollows(List<String> args, String option, String value) {
        int index = args.indexOf(option);
        assertTrue(index >= 0 && index + 1 < args.size(), option + " missing in " + args);
        assertEquals(value, args.get(index + 1), option);
    }
}
