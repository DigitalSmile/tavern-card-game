package io.github.digitalsmile.tavern.app.character.banter;

import java.util.Objects;

/// A line a Character says (ADR 0158), shown by its avatar until `until` on the screen's clock, in
/// seconds.
public record Spoken(String text, double until) {

    public Spoken {
        Objects.requireNonNull(text, "text");
    }

    /// Whether it is still shown at `now`.
    public boolean shownAt(double now) {
        return now < until;
    }
}
