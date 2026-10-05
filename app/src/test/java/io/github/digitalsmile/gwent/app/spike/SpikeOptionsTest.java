package io.github.digitalsmile.gwent.app.spike;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpikeOptionsTest {

    @Test
    void defaults() {
        var options = SpikeOptions.parse();
        assertEquals(0, options.stress());
        assertEquals(Optional.empty(), options.capture());
        assertEquals(SpikeOptions.DEFAULT_CAPTURE_FRAME, options.captureFrame());
    }

    @Test
    void readsItsOwnAndLeavesGoldberrysAlone() {
        var options = SpikeOptions.parse("--frames=600", "--stress=10", "--size=1280x720", "--stress=2000",
                "--capture=out/board.png", "--capture-frame=30");
        assertEquals(2000, options.stress());
        assertEquals(Optional.of(Path.of("out/board.png")), options.capture());
        assertEquals(30, options.captureFrame());
    }

    @Test
    void refusesWhatIsNotACount() {
        assertThrows(IllegalArgumentException.class, () -> SpikeOptions.parse("--stress=many"));
        assertThrows(IllegalArgumentException.class, () -> SpikeOptions.parse("--stress=-1"));
        assertThrows(IllegalArgumentException.class, () -> SpikeOptions.parse("--capture-frame=0"));
    }
}
