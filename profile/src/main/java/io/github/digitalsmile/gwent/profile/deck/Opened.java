package io.github.digitalsmile.gwent.profile.deck;

import java.util.List;
import java.util.Objects;

/// A saved deck opened in the [DeckBuilder]: the draft, and the cards left out of it because the
/// pool, the faction or the collection no longer allows them.
///
/// @param draft   what could be kept
/// @param dropped card ids left out, one per copy (a stratagem replaced by the default included)
public record Opened(DeckDraft draft, List<Integer> dropped) {

    public Opened {
        Objects.requireNonNull(draft, "draft");
        dropped = List.copyOf(dropped);
    }

    /// Whether the saved deck came back whole.
    public boolean intact() {
        return dropped.isEmpty();
    }
}
