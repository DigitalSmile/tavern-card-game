package io.github.digitalsmile.tavern.tools.premium.check;

import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;
import io.github.digitalsmile.tavern.tools.probe.model.AudioFacts;
import io.github.digitalsmile.tavern.tools.probe.model.FrameRate;
import io.github.digitalsmile.tavern.tools.probe.model.MediaFacts;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.tavern.tools.probe.model.VideoFacts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
                        "no built-in Goldberry decoder for h264", "an audio track the profile has none of",
                        "no built-in Goldberry decoder for aac", "lasts 15000 ms, the source 20017 ms"),
                StreamCheck.problems(wrong, StreamProfile.BOARD, SOURCE));
    }

    @ParameterizedTest
    @ValueSource(ints = {16_666_666, 16_666_667})
    void theWebmPeriodMayBeRoundedOrTruncatedToAWholeNanosecond(int period) {
        var rounded = facts("1-board.webm", "vp9", true, 270, 388, Duration.ofMillis(20_017), false,
                Optional.of(new FrameRate(1_000_000_000, period)));
        assertTrue(StreamCheck.problems(rounded, StreamProfile.BOARD, SOURCE).isEmpty());
    }

    @Test
    void roundingStillDistinguishesSixtyFromNtsc() {
        var ntsc = facts("1-board.webm", "vp9", true, 270, 388, Duration.ofMillis(20_017), false,
                Optional.of(new FrameRate(60_000, 1_001)));
        assertEquals(List.of("59.94 fps, the source 60 fps"), StreamCheck.problems(ntsc, StreamProfile.BOARD, SOURCE));
    }

    @Test
    void theStreamKeepsTheSourcesFrameRate() {
        var halved = facts("1-board.webm", "vp9", true, 270, 388, Duration.ofMillis(20_017), false,
                Optional.of(new FrameRate(30, 1)));
        assertEquals(List.of("30 fps, the source 60 fps"), StreamCheck.problems(halved, StreamProfile.BOARD, SOURCE));
        var unknown = facts("1-board.webm", "vp9", true, 270, 388, Duration.ofMillis(20_017), false, Optional.empty());
        assertEquals(List.of("unknown frame rate, the source 60 fps"),
                StreamCheck.problems(unknown, StreamProfile.BOARD, SOURCE));
        var sourceWithoutRate = facts("src.mp4", "h264", false, 568, 820, Duration.ofMillis(20_017), true, Optional.empty());
        assertEquals(List.of(), StreamCheck.problems(halved, StreamProfile.BOARD, sourceWithoutRate),
                "nothing to compare with");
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
        return facts(file, codec, decodable, width, height, duration, audio, Optional.of(new FrameRate(60, 1)));
    }

    static MediaFacts facts(String file, String codec, boolean decodable, int width, int height, Duration duration,
                            boolean audio, Optional<FrameRate> rate) {
        var video = new VideoFacts(codec, decodable, width, height, Optional.of("yuv420p"), OptionalLong.empty(),
                Optional.of(duration), rate, OptionalLong.empty());
        var sound = audio ? Optional.of(new AudioFacts(decodable ? "opus" : "aac", decodable, 48_000, 2,
                OptionalLong.empty())) : Optional.<AudioFacts>empty();
        return new MediaFacts(Path.of(file), 1_000, Optional.of(duration), Optional.of(video), sound);
    }
}
