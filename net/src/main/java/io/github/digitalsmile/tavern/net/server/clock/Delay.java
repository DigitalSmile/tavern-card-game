package io.github.digitalsmile.tavern.net.server.clock;

/// A task a [HostClock] runs later (ADR 0209).
@FunctionalInterface
public interface Delay {

    /// A delay that never runs anything.
    Delay NONE = () -> {
    };

    /// Keeps the task from running if it has not run yet.
    void cancel();
}
