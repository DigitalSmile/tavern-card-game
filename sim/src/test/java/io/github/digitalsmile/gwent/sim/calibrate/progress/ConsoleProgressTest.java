package io.github.digitalsmile.gwent.sim.calibrate.progress;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleProgressTest {

    @Test
    void itSaysEachTenthTheTimeAndTheEnd() {
        var lines = new ArrayList<String>();
        var now = new AtomicLong();
        var progress = new ConsoleProgress(lines::add, Duration.ofHours(1), now::get);
        progress.started(20);
        for (int i = 0; i < 20; i++) {
            now.addAndGet(Duration.ofSeconds(30).toNanos());
            progress.played();
        }
        // then: the start, nine tenths and the end
        assertEquals(11, lines.size(), String.join("\n", lines));
        assertTrue(lines.getFirst().startsWith("  playing 20 games on "));
        assertEquals("  2 of 20 games (10 %), 0:01:00 so far, about 0:09:00 to go", lines.get(1));
        assertEquals("  20 games in 0:10:00, 0.03 games a second", lines.getLast());
    }

    @Test
    void betweenTenthsItSpeaksOnlyAfterItsInterval() {
        var lines = new ArrayList<String>();
        var now = new AtomicLong();
        var progress = new ConsoleProgress(lines::add, Duration.ofMinutes(1), now::get);
        progress.started(1_000);
        for (int i = 0; i < 50; i++) {
            now.addAndGet(Duration.ofSeconds(10).toNanos());
            progress.played();
        }
        // then: 500 seconds, a line a minute after the start line
        assertEquals(1 + 8, lines.size(), String.join("\n", lines));
        assertEquals("1:02:03", ConsoleProgress.clock(Duration.ofSeconds(3723).toNanos()));
    }
}
