package io.github.digitalsmile.tavern.sim.calibrate.progress;

/// Hears how far a round-robin has got (ADR 0107), so a run of hours tells where it is. Called from the
/// threads that play the games.
public interface Progress {

    /// Hears nothing.
    Progress NONE = new Progress() {
        @Override
        public void started(int total) {
        }

        @Override
        public void played() {
        }
    };

    /// A round-robin of `total` games starts.
    void started(int total);

    /// One of its games ended.
    void played();

    /// One of its games broke and is left out of the tally (ADR 0147); before its [#played()].
    default void broken(BrokenGame game) {
    }
}
