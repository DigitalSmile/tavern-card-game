package io.github.digitalsmile.tavern.tools.grabber.http;

import java.nio.file.Path;

/// Outcome of fetching one URL to one file.
public sealed interface FetchResult {

    Path file();

    /// Fetched now and stored.
    record Downloaded(Path file, long bytes, String sha256) implements FetchResult {
    }

    /// Already on disk from an earlier run; not requested again.
    record Cached(Path file, long bytes) implements FetchResult {
    }

    /// The server has no such resource (404/410), e.g. a card without a premium video.
    record Missing(Path file, int status) implements FetchResult {
    }

    /// Gave up after retries, or an unexpected status.
    record Failed(Path file, String reason) implements FetchResult {
    }

    /// Planned only (`--dry-run`).
    record Skipped(Path file) implements FetchResult {
    }

    /// Whether the file is on disk now.
    default boolean available() {
        return switch (this) {
            case Downloaded _, Cached _ -> true;
            case Missing _, Failed _, Skipped _ -> false;
        };
    }
}
