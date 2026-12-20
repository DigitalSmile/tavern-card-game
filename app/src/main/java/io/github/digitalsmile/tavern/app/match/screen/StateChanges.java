package io.github.digitalsmile.tavern.app.match.screen;

/// How the match screen's parts change its state: whether it is still mounted, and a change that rebuilds it.
interface StateChanges {

    /// Whether the screen is mounted: a callback that comes later changes nothing once it is not.
    boolean isMounted();

    /// Runs `change` and rebuilds the screen.
    void change(Runnable change);
}
