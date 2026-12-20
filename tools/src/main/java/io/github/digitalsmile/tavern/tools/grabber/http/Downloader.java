package io.github.digitalsmile.tavern.tools.grabber.http;

import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Cached;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Downloaded;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Failed;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Semaphore;

/// Polite file downloader: bounded concurrency, globally spaced request starts, retries with
/// exponential backoff on 429/5xx/IO errors, resume by skipping files that already exist, and
/// atomic writes so an interrupted run never leaves a truncated asset behind.
public final class Downloader implements AutoCloseable {

    private final HttpClient client;
    private final Semaphore permits;
    private final RateLimiter rateLimiter;
    private final Options options;

    /// @param concurrency     parallel requests in flight
    /// @param requestInterval minimum spacing of request starts
    /// @param retries         attempts after the first one for retryable failures
    /// @param retryBaseDelay  first backoff; doubles per attempt, `Retry-After` wins when larger
    /// @param timeout         per-request timeout, including the body
    public record Options(int concurrency, Duration requestInterval, int retries, Duration retryBaseDelay,
                          Duration timeout, String userAgent) {

        public Options {
            if (concurrency < 1) {
                throw new IllegalArgumentException("concurrency must be at least 1");
            }
            if (retries < 0) {
                throw new IllegalArgumentException("retries must not be negative");
            }
        }
    }

    public Downloader(Options options) {
        this.options = options;
        this.permits = new Semaphore(options.concurrency(), true);
        this.rateLimiter = new RateLimiter(options.requestInterval());
        this.client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    /// Fetches `url` into `target` unless `target` already exists and `force` is off.
    public FetchResult fetch(URI url, Path target, boolean force) throws InterruptedException {
        if (!force && Files.isRegularFile(target)) {
            try {
                var size = Files.size(target);
                if (size > 0) {
                    return new Cached(target, size);
                }
            } catch (IOException _) {
                // Unreadable leftover: download again.
            }
        }
        permits.acquire();
        try {
            return fetchWithRetries(url, target);
        } finally {
            permits.release();
        }
    }

    private FetchResult fetchWithRetries(URI url, Path target) throws InterruptedException {
        String lastFailure = "no attempt";
        for (var attempt = 0; attempt <= options.retries(); attempt++) {
            rateLimiter.acquire();
            Path temp = null;
            try {
                Files.createDirectories(target.toAbsolutePath().getParent());
                // Not Files.createTempFile: that creates owner-only (0600) files, and the atomic move
                // would keep the mode. The body subscriber creates the file honouring the umask.
                temp = target.toAbsolutePath().resolveSibling(".part-" + UUID.randomUUID() + ".tmp");
                var request = HttpRequest.newBuilder(url)
                        .timeout(options.timeout())
                        .header("User-Agent", options.userAgent())
                        .GET()
                        .build();
                var bodyFile = temp;
                HttpResponse<Path> response = client.send(request, info -> info.statusCode() == 200
                        ? BodySubscribers.ofFile(bodyFile)
                        : BodySubscribers.replacing(null));
                var status = response.statusCode();
                switch (status) {
                    case 200 -> {
                        var bytes = Files.size(temp);
                        var digest = sha256(temp);
                        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                        return new Downloaded(target, bytes, digest);
                    }
                    case 404, 410 -> {
                        return new Missing(target, status);
                    }
                    case 429, 500, 502, 503, 504 -> {
                        lastFailure = "HTTP " + status;
                        backoff(attempt, retryAfter(response));
                    }
                    default -> {
                        return new Failed(target, "HTTP " + status);
                    }
                }
            } catch (IOException e) {
                lastFailure = e.getClass().getSimpleName() + ": " + e.getMessage();
                backoff(attempt, Duration.ZERO);
            } finally {
                deleteQuietly(temp);
            }
        }
        return new Failed(target, lastFailure + " after " + (options.retries() + 1) + " attempts");
    }

    private void backoff(int attempt, Duration retryAfter) throws InterruptedException {
        if (attempt >= options.retries()) {
            return;
        }
        var exponential = options.retryBaseDelay().multipliedBy(1L << Math.min(attempt, 10));
        var delay = retryAfter.compareTo(exponential) > 0 ? retryAfter : exponential;
        Thread.sleep(delay);
    }

    private static Duration retryAfter(HttpResponse<?> response) {
        return response.headers().firstValue("Retry-After")
                .flatMap(value -> {
                    try {
                        return Optional.of(Duration.ofSeconds(Math.min(Long.parseLong(value.strip()), 300)));
                    } catch (NumberFormatException _) {
                        return Optional.empty();
                    }
                })
                .orElse(Duration.ZERO);
    }

    static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is mandatory in every JDK", e);
        }
        try (InputStream in = Files.newInputStream(file)) {
            var buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException _) {
            // A stale .part file is harmless; the next run overwrites its target anyway.
        }
    }

    @Override
    public void close() {
        client.close();
    }
}
