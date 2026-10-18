package io.github.digitalsmile.gwent.app.flow.page;

import dev.goldberry.widget.BuildContext;
import io.github.digitalsmile.gwent.app.flow.Flow;
import io.github.digitalsmile.gwent.app.flow.FlowController;
import io.github.digitalsmile.gwent.app.flow.FlowScreen;
import io.github.digitalsmile.gwent.app.flow.FlowScreen.MatchStart;
import io.github.digitalsmile.gwent.app.settings.Settings;

import java.util.Optional;

/// What the pages of [FlowScreen] ask of the screen's state: its model, its settings, the page shown, the
/// match started, and its rebuilds.
public interface PageHost {

    /// The flow's model, made when the screen is mounted.
    FlowController flow();

    /// The screen, for what it was given: the art, the avatars, the cards' names and faces, the premium videos.
    FlowScreen screen();

    /// The screen's build context: its host's timers, the stylesheet's custom properties.
    BuildContext buildContext();

    /// Whether the screen is mounted.
    boolean isMounted();

    /// The settings as they are now.
    Settings settings();

    /// Keeps `next` and applies its display mode when it changed, as a state change.
    void changeSettings(Settings next);

    /// Runs `change` and rebuilds the screen.
    void change(Runnable change);

    /// The page shown.
    Flow page();

    /// Shows `next` from the next build on, without a rebuild of its own: inside a change or a build.
    void show(Flow next);

    /// One step up the screen map; returns whether there was somewhere to go ([Flow#up]).
    boolean back();

    /// Shows the match of `start`, made once; leaving it goes back to `from`.
    void play(Flow from, MatchStart start);

    /// Back from the match to the page it started from.
    void leave();

    /// What the main menu says once: where an unreadable profile went, or why it could not; a Run's end.
    Optional<String> note();

    /// Says `text` once on the main menu, or nothing.
    void note(Optional<String> text);
}
