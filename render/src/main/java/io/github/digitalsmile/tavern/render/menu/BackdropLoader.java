package io.github.digitalsmile.tavern.render.menu;

import dev.goldberry.image.Image;
import io.github.digitalsmile.tavern.render.board.art.BoardPicture;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/// The menus' backdrops decoded off the UI thread (ADR 0130), all of them, as soon as [#start] is
/// called; each is taken when it is ready, in order. A backdrop that cannot be read is left out and
/// `failures` hears why. The pictures are kept, so a backdrop drawn again (the menu shown after a
/// match) uploads them without decoding.
public final class BackdropLoader {

    /// A backdrop decoded: its picture and its mask, ready to upload.
    public record Pictures(Backdrop backdrop, BoardPicture picture, BoardPicture mask) {

        public Pictures {
            Objects.requireNonNull(backdrop, "backdrop");
            Objects.requireNonNull(picture, "picture");
            Objects.requireNonNull(mask, "mask");
        }
    }

    private final List<Backdrop> backdrops;
    private final Executor executor;
    private final Function<Path, BoardPicture> decoder;
    private final Consumer<Throwable> failures;
    private List<CompletableFuture<Optional<Pictures>>> loads = List.of();

    /// A loader decoding with Goldberry's decoder.
    public BackdropLoader(BackdropManifest manifest, Executor executor, Consumer<Throwable> failures) {
        this(manifest, executor, path -> BoardPicture.of(Image.decode(path)), failures);
    }

    BackdropLoader(BackdropManifest manifest, Executor executor, Function<Path, BoardPicture> decoder,
                   Consumer<Throwable> failures) {
        this.backdrops = Objects.requireNonNull(manifest, "manifest").backdrops();
        this.executor = Objects.requireNonNull(executor, "executor");
        this.decoder = Objects.requireNonNull(decoder, "decoder");
        this.failures = Objects.requireNonNull(failures, "failures");
    }

    /// How many backdrops there are to show.
    public int count() {
        return backdrops.size();
    }

    /// Starts decoding every backdrop, once.
    public synchronized void start() {
        if (!loads.isEmpty()) {
            return;
        }
        var started = new ArrayList<CompletableFuture<Optional<Pictures>>>();
        for (var backdrop : backdrops) {
            var picture = CompletableFuture.supplyAsync(() -> decoder.apply(backdrop.picture()), executor);
            var mask = CompletableFuture.supplyAsync(() -> decoder.apply(backdrop.mask()), executor);
            started.add(picture.thenCombine(mask, (p, m) -> Optional.of(new Pictures(backdrop, p, m)))
                    .exceptionally(failure -> {
                        failures.accept(failure instanceof CompletionException wrapped && wrapped.getCause() != null
                                ? wrapped.getCause() : failure);
                        return Optional.empty();
                    }));
        }
        loads = List.copyOf(started);
    }

    /// Starts decoding every backdrop, once, and answers each one's decoding, done when it is decoded
    /// or has failed: what the loading screen waits for (ADR 0134).
    public synchronized List<CompletableFuture<?>> loads() {
        start();
        return List.copyOf(loads);
    }

    /// The backdrop `index` once it is decoded; empty while it is on its way, when it failed, or before
    /// [#start].
    public synchronized Optional<Pictures> take(int index) {
        if (index < 0 || index >= loads.size()) {
            return Optional.empty();
        }
        var load = loads.get(index);
        return load.isDone() ? load.join() : Optional.empty();
    }

    /// Whether backdrop `index` has been decoded or has failed.
    public synchronized boolean settled(int index) {
        return index >= 0 && index < loads.size() && loads.get(index).isDone();
    }
}
