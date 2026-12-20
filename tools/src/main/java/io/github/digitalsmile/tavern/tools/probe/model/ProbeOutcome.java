package io.github.digitalsmile.tavern.tools.probe.model;

import java.nio.file.Path;
import java.util.Objects;

/// The result of probing one file: its facts, or why it could not be read.
public sealed interface ProbeOutcome {

    Path file();

    record Probed(MediaFacts facts) implements ProbeOutcome {

        public Probed {
            Objects.requireNonNull(facts, "facts");
        }

        @Override
        public Path file() {
            return facts.file();
        }
    }

    record Unreadable(Path file, String reason) implements ProbeOutcome {

        public Unreadable {
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(reason, "reason");
        }
    }
}
