package io.github.digitalsmile.gwent.tools.probe.analysis;

import java.nio.file.Path;
import java.util.Objects;

/// One deviation of one file, with a human-readable detail such as `vp9 568×820 yuv420p`.
public record Finding(Path file, Deviation deviation, String detail) {

    public Finding {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(deviation, "deviation");
        Objects.requireNonNull(detail, "detail");
    }
}
