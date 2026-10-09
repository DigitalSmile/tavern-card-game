package io.github.digitalsmile.gwent.render.board.art;

import dev.goldberry.image.Image;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/// The game's [BoardArtProvider] (ADR 0117): decodes a board's four PNGs from the [BoardArtManifest]
/// on `executor`, at most [#KEPT] boards held decoded, the ones asked for longest ago dropped first.
/// A plate decodes in a few hundred milliseconds; until it has, the table is the blockout.
public final class BoardArtLoader implements BoardArtProvider {

    /// Boards held decoded: both halves of this match and of the one before.
    public static final int KEPT = 4;

    private final BoardArtManifest manifest;
    private final Executor executor;
    private final Function<Path, BoardPicture> decoder;
    private final Consumer<Throwable> failures;
    /// In the order they were last asked for.
    private final Map<BoardKey, CompletableFuture<Optional<BoardPictures>>> boards = new LinkedHashMap<>(8, 0.75f, true);

    /// A loader decoding with Goldberry's PNG decoder; `failures` hears of a board that cannot be
    /// read, which then stays the blockout.
    public BoardArtLoader(BoardArtManifest manifest, Executor executor, Consumer<Throwable> failures) {
        this(manifest, executor, path -> BoardPicture.of(Image.decode(path)), failures);
    }

    BoardArtLoader(BoardArtManifest manifest, Executor executor, Function<Path, BoardPicture> decoder,
                   Consumer<Throwable> failures) {
        this.manifest = Objects.requireNonNull(manifest, "manifest");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.decoder = Objects.requireNonNull(decoder, "decoder");
        this.failures = Objects.requireNonNull(failures, "failures");
    }

    @Override
    public synchronized Optional<BoardPictures> take(BoardKey key) {
        var future = load(key);
        return future.isDone() ? future.join() : Optional.empty();
    }

    @Override
    public synchronized void prefetch(TableBoards table) {
        table.distinct().forEach(this::load);
    }

    @Override
    public boolean has(BoardKey key) {
        return manifest.board(key).isPresent();
    }

    /// The future of `key`'s pictures, started when it was not.
    private CompletableFuture<Optional<BoardPictures>> load(BoardKey key) {
        var held = boards.get(key);
        if (held != null) {
            return held;
        }
        var art = manifest.board(key);
        var future = art.isEmpty() ? CompletableFuture.completedFuture(Optional.<BoardPictures>empty()) : decode(art.get());
        boards.put(key, future);
        while (boards.size() > KEPT) {
            boards.remove(boards.keySet().iterator().next());
        }
        return future;
    }

    private CompletableFuture<Optional<BoardPictures>> decode(BoardArt art) {
        var ground = picture(art.ground());
        var groundNormal = picture(art.groundNormal());
        var frame = picture(art.frame());
        var frameNormal = picture(art.frameNormal());
        return CompletableFuture.allOf(ground, groundNormal, frame, frameNormal)
                .thenApply(_ -> Optional.of(new BoardPictures(art.key(), ground.join(), groundNormal.join(),
                        frame.join(), frameNormal.join(), art.frameTile())))
                .exceptionally(failure -> {
                    failures.accept(failure instanceof CompletionException wrapped && wrapped.getCause() != null
                            ? wrapped.getCause() : failure);
                    return Optional.empty();
                });
    }

    private CompletableFuture<BoardPicture> picture(Path file) {
        return CompletableFuture.supplyAsync(() -> decoder.apply(file), executor);
    }
}
