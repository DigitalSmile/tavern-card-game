package io.github.digitalsmile.tavern.tools.probe.model;

import java.nio.file.Path;

/// Probes one media file. Implementations never throw for a bad file; they answer
/// [ProbeOutcome.Unreadable]. Called from several threads at once.
@FunctionalInterface
public interface MediaProber {

    ProbeOutcome probe(Path file);
}
