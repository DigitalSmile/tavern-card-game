package io.github.digitalsmile.gwent.app.spike;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpikeOptionsTest {

    @Test
    void defaults() {
        var options = SpikeOptions.parse();
        assertEquals(0, options.stress());
    }

    @Test
    void readsItsOwnAndLeavesGoldberrysAlone() {
        var options = SpikeOptions.parse("--frames=600", "--stress=10", "--size=1280x720", "--stress=2000",
                "--capture=out/board.png");
        assertEquals(2000, options.stress());
    }

    @Test
    void refusesWhatIsNotACount() {
        assertThrows(IllegalArgumentException.class, () -> SpikeOptions.parse("--stress=many"));
        assertThrows(IllegalArgumentException.class, () -> SpikeOptions.parse("--stress=-1"));
    }
}
