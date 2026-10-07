package io.github.digitalsmile.gwent.app.match.input;

import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.rules.action.Action;

/// What a click means for the match (named `ClickMeaning` since ADR 0094; a Seat's Intent is the host's).
public sealed interface ClickMeaning {

    /// Apply this legal action.
    record Submit(Action action) implements ClickMeaning {
    }

    /// Pick up this hand card, to be played by the next click.
    record Select(int key) implements ClickMeaning {
    }

    /// Put the selected card back.
    record Clear() implements ClickMeaning {
    }

    /// Nothing happens; `reason` says why, for the HUD.
    record Nothing(Msg reason) implements ClickMeaning {
    }
}
