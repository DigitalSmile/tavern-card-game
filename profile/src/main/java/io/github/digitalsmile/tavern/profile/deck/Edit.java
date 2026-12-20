package io.github.digitalsmile.tavern.profile.deck;

import java.util.Objects;

/// What an edit of the [DeckBuilder] came to: the next draft, or why there is none.
public sealed interface Edit {

    /// The edit was made.
    record Done(DeckDraft draft) implements Edit {
        public Done {
            Objects.requireNonNull(draft, "draft");
        }
    }

    /// The edit was refused; the draft is unchanged.
    record Refused(Refusal reason) implements Edit {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
