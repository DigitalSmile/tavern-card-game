package io.github.digitalsmile.tavern.host.match;

import java.util.Objects;

/// The host's answer to an [Intent].
public sealed interface Verdict {

    /// The Intent was applied; its Views have the sequence `sequence`.
    record Applied(int sequence) implements Verdict {
    }

    /// The Intent was not applied and the match did not change.
    record Rejected(String reason) implements Verdict {

        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
