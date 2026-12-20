package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.Host;
import dev.goldberry.motion.Clock;
import dev.goldberry.render.event.EventLoop;
import io.github.digitalsmile.tavern.app.match.present.Keyframe;
import io.github.digitalsmile.tavern.app.match.present.Timeline;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/// The match screen's clock and timers (ADR 0044): a [Timeline] played on the host's timers, on the UI
/// thread, each keyframe at its time, and the input locked until the timeline's blocking time. Without a host,
/// the scene's time is the system clock's and what comes later runs at once.
final class TimelinePlayer {

    /// Half a millisecond, in seconds: the host's timers run on whole milliseconds.
    static final double TIMER_RESOLUTION = 0.0005;

    private final StateChanges state;
    private Host host;
    private final List<EventLoop.Timer> timers = new ArrayList<>();
    private double busyUntil = Double.NEGATIVE_INFINITY;

    TimelinePlayer(StateChanges state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    /// Plays on `host`'s timers and clock from now on, when there is a host.
    void attach(Optional<Host> host) {
        this.host = host.orElse(null);
    }

    /// The host, once there is one.
    Optional<Host> host() {
        return Optional.ofNullable(host);
    }

    /// The scene's time: the host's clock once there is a host.
    double seconds() {
        return (host != null ? host.clock() : Clock.system()).nowMillis() / 1000.0;
    }

    /// Whether an action is being played: input waits for it.
    boolean busy() {
        // Within the timers' resolution: the timer that ends a timeline is rounded to whole
        // milliseconds, and start + blocking in doubles may land a hair after it.
        return seconds() < busyUntil - TIMER_RESOLUTION;
    }

    /// Plays `timeline`: busy until its blocking time, `begin` and its first keyframe shown at once, each later
    /// keyframe shown at its time and `end` run at the blocking time, as long as `current` holds then.
    void play(Timeline timeline, Runnable begin, Consumer<Keyframe> show, Runnable end, BooleanSupplier current) {
        double start = seconds();
        busyUntil = start + timeline.blocking();
        begin.run();
        show.accept(timeline.keyframes().getFirst());
        for (var keyframe : timeline.keyframes().subList(1, timeline.keyframes().size())) {
            later(keyframe.at(), () -> {
                if (current.getAsBoolean()) {
                    show.accept(keyframe);
                }
            });
        }
        later(timeline.blocking(), () -> {
            if (current.getAsBoolean()) {
                end.run();
            }
        });
    }

    /// Runs `action` `delay` seconds from now on the UI thread, as a state change; at once
    /// without a host.
    void later(double delay, Runnable action) {
        if (host == null) {
            action.run();
            return;
        }
        var millis = Math.max(1, Math.round(delay * 1000));
        timers.add(host.after(Duration.ofMillis(millis), () -> {
            if (state.isMounted()) {
                state.change(action);
            }
        }));
    }

    /// Cancels what is still to come.
    void cancel() {
        timers.forEach(EventLoop.Timer::cancel);
        timers.clear();
    }

    /// Cancels what is still to come and unlocks the input: a new match begins.
    void stop() {
        cancel();
        busyUntil = Double.NEGATIVE_INFINITY;
    }
}
