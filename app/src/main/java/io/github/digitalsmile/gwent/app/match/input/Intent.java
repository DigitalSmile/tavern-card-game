package io.github.digitalsmile.gwent.app.match.input;

import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.rules.action.Action;

/// What a click means for the match.
public sealed interface Intent {

    /// Apply this legal action.
    record Submit(Action action) implements Intent {
    }

    /// Pick up this hand card, to be played by the next click.
    record Select(int key) implements Intent {
    }

    /// Put the selected card back.
    record Clear() implements Intent {
    }

    /// Nothing happens; `reason` says why, for the HUD.
    record Nothing(Msg reason) implements Intent {
    }
}
