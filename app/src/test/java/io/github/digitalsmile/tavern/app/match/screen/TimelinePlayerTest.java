package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.match.present.Keyframe;
import io.github.digitalsmile.tavern.app.match.present.Timeline;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen's timelines without a host: what comes later runs at once, the input stays locked until
/// the blocking time, and a timeline no longer current shows nothing more.
class TimelinePlayerTest {

    /// A screen that is mounted and runs its changes at once, counting them.
    private static final class Changes implements StateChanges {
        int changes;

        @Override
        public boolean isMounted() {
            return true;
        }

        @Override
        public void change(Runnable change) {
            changes++;
            change.run();
        }
    }

    private static Keyframe at(double seconds) {
        return new Keyframe(seconds, List.of(), Map.of(), Map.of(), Map.of(), Scoreboard.EMPTY, List.of());
    }

    @Test
    void withoutAHostEveryKeyframeAndTheEndComeAtOnceInOrder() {
        var player = new TimelinePlayer(new Changes());
        player.attach(Optional.empty());
        var seen = new ArrayList<String>();
        var timeline = new Timeline(List.of(at(0), at(0.5), at(1)), 1.5);
        player.play(timeline, () -> seen.add("begin"), keyframe -> seen.add("at " + keyframe.at()),
                () -> seen.add("end"), () -> true);
        assertEquals(List.of("begin", "at 0.0", "at 0.5", "at 1.0", "end"), seen);
        assertTrue(player.host().isEmpty());
    }

    @Test
    void theInputIsLockedUntilTheBlockingTimeAndAStopUnlocksIt() {
        var player = new TimelinePlayer(new Changes());
        assertFalse(player.busy(), "nothing played yet");
        player.play(new Timeline(List.of(at(0)), 60), () -> {
        }, _ -> {
        }, () -> {
        }, () -> true);
        assertTrue(player.busy(), "a minute to go");
        player.stop();
        assertFalse(player.busy(), "a new match");
    }

    @Test
    void aTimelineNoLongerCurrentShowsOnlyItsFirstKeyframe() {
        var player = new TimelinePlayer(new Changes());
        var seen = new ArrayList<Double>();
        var ended = new ArrayList<Boolean>();
        player.play(new Timeline(List.of(at(0), at(0.2)), 0.4), () -> {
        }, keyframe -> seen.add(keyframe.at()), () -> ended.add(true), () -> false);
        assertEquals(List.of(0.0), seen);
        assertTrue(ended.isEmpty());
    }

    @Test
    void laterRunsAtOnceWithoutAHostAndNotAsAChange() {
        var changes = new Changes();
        var player = new TimelinePlayer(changes);
        var ran = new ArrayList<String>();
        player.later(3, () -> ran.add("later"));
        assertEquals(List.of("later"), ran);
        assertEquals(0, changes.changes);
    }
}
