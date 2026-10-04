package io.github.digitalsmile.gwent.tools.premium.check;

import io.github.digitalsmile.gwent.tools.premium.encode.StreamProfile;
import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.gwent.tools.probe.model.VideoFacts;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreamCheckTest {

    static final MediaFacts SOURCE = facts("src.mp4", "h264", false, 568, 820, Duration.ofMillis(20_017), true);

    @Test
    void aStreamThatMatchesItsProfileBecomesARecord() throws IOException {
        var stream = facts("1-inspect.webm", "av1", true, 558, 800, Duration.ofMillis(20_040), true);
        var check = new StreamCheck(_ -> new Probed(stream));
        var baked = check.verify(Path.of("out", "1-inspect.webm"), StreamProfile.INSPECT, SOURCE);
        assertEquals("1-inspect.webm", baked.file());
        assertEquals(558, baked.width());
        assertTrue(baked.audio());
        assertEquals(Duration.ofMillis(20_040), baked.duration());
    }

    @Test
    void everyShortcomingIsListed() {
        var wrong = facts("1-board.webm", "h264", false, 256, 386, Duration.ofSeconds(15), true);
        assertEquals(List.of("codec h264, expected vp9", "size 256×386, expected 270×388",
                        "Goldberry's FFmpeg cannot decode h264", "an audio track the profile has none of",
                        "Goldberry's FFmpeg cannot decode aac", "lasts 15000 ms, the source 20017 ms"),
                StreamCheck.problems(wrong, StreamProfile.BOARD, SOURCE));
    }

    @Test
    void anInspectStreamHasAudioOnlyWhenTheSourceHas() {
        var silent = facts("1-inspect.webm", "av1", true, 558, 800, Duration.ofMillis(20_000), false);
        assertEquals(List.of("no audio track"), StreamCheck.problems(silent, StreamProfile.INSPECT, SOURCE));
        var silentSource = facts("src.mp4", "h264", false, 568, 820, Duration.ofMillis(20_017), false);
        assertEquals(List.of(), StreamCheck.problems(silent, StreamProfile.INSPECT, silentSource));
    }

    @Test
    void anUnreadableStreamFails() {
        var check = new StreamCheck(file -> new Unreadable(file, "Invalid data found"));
        var error = assertThrows(IOException.class,
                () -> check.verify(Path.of("1-board.webm"), StreamProfile.BOARD, SOURCE));
        assertTrue(error.getMessage().contains("Invalid data found"));
    }

    static MediaFacts facts(String file, String codec, boolean decodable, int width, int height, Duration duration,
                            boolean audio) {
        var video = new VideoFacts(codec, decodable, width, height, Optional.of("yuv420p"), OptionalLong.empty(),
                Optional.of(duration));
        var sound = audio ? Optional.of(new AudioFacts(decodable ? "opus" : "aac", decodable, 48_000, 2,
                OptionalLong.empty())) : Optional.<AudioFacts>empty();
        return new MediaFacts(Path.of(file), 1_000, Optional.of(duration), Optional.of(video), sound);
    }
}
