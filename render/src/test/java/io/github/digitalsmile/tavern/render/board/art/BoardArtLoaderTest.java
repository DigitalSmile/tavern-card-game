package io.github.digitalsmile.tavern.render.board.art;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardArtLoaderTest {

    private final List<Path> decoded = new ArrayList<>();
    private final List<Runnable> queued = new ArrayList<>();
    private final Executor later = queued::add;

    @Test
    void aBoardIsDecodedOffTheCallerAndHandedOverWhenDone() {
        var loader = loader(manifest(BoardKey.NORTHERN_REALMS), later, path -> picture(path));
        assertTrue(loader.take(BoardKey.NORTHERN_REALMS).isEmpty(), "asking starts the decoding");
        assertEquals(4, queued.size(), "the four pictures, each on the executor");
        run();
        var pictures = loader.take(BoardKey.NORTHERN_REALMS).orElseThrow();
        assertEquals(BoardKey.NORTHERN_REALMS, pictures.key());
        assertEquals(0.88f, pictures.frameTile(), 1e-6f);
        assertEquals(4, decoded.size());
        assertSame(pictures, loader.take(BoardKey.NORTHERN_REALMS).orElseThrow(), "decoded once");
    }

    @Test
    void aBoardWithoutArtIsNeverThere() {
        var loader = loader(manifest(BoardKey.NORTHERN_REALMS), Runnable::run, path -> picture(path));
        assertFalse(loader.has(BoardKey.TAVERN_TABLE));
        assertTrue(loader.take(BoardKey.TAVERN_TABLE).isEmpty());
        assertTrue(decoded.isEmpty());
    }

    @Test
    void prefetchStartsBothHalvesOnce() {
        var loader = loader(manifest(BoardKey.NILFGAARD, BoardKey.MONSTERS), later, path -> picture(path));
        loader.prefetch(new TableBoards(BoardKey.NILFGAARD, BoardKey.MONSTERS));
        loader.prefetch(new TableBoards(BoardKey.MONSTERS, BoardKey.NILFGAARD));
        assertEquals(8, queued.size());
        run();
        assertTrue(loader.take(BoardKey.MONSTERS).isPresent());
        assertTrue(loader.take(BoardKey.NILFGAARD).isPresent());
    }

    @Test
    void aPictureThatCannotBeReadLeavesTheBoardOutAndSaysWhy() {
        var heard = new AtomicReference<Throwable>();
        var loader = new BoardArtLoader(manifest(BoardKey.SKELLIGE), Runnable::run, path -> {
            throw new UncheckedIOException("cannot read " + path, new IOException("gone"));
        }, heard::set);
        assertTrue(loader.take(BoardKey.SKELLIGE).isEmpty());
        assertTrue(heard.get() instanceof UncheckedIOException, String.valueOf(heard.get()));
    }

    @Test
    void fetchingABoardOrTheTableIsDoneOnceTheirPicturesAre() {
        var files = new EnumMap<TablePicture, Path>(TablePicture.class);
        for (var picture : TablePicture.values()) {
            files.put(picture, Path.of("table", picture.key() + ".png"));
        }
        var dir = Path.of("boards", BoardKey.MONSTERS.key());
        var manifest = new BoardArtManifest(Path.of("."), Map.of(BoardKey.MONSTERS, new BoardArt(BoardKey.MONSTERS,
                dir.resolve("ground.png"), dir.resolve("ground-normal.png"), dir.resolve("frame.png"),
                dir.resolve("frame-normal.png"), 0.88f)), files);
        var loader = loader(manifest, later, path -> picture(path));
        var board = loader.fetch(BoardKey.MONSTERS);
        var table = loader.fetchTable();
        assertFalse(board.isDone() || table.isDone(), "started, not done");
        assertSame(board, loader.fetch(BoardKey.MONSTERS), "asked once");
        run();
        assertTrue(board.isDone() && table.isDone());
        assertTrue(loader.take(BoardKey.MONSTERS).isPresent(), "the board the screen takes");
        assertTrue(loader.table().isPresent());
        assertTrue(BoardArtProvider.NONE.fetch(BoardKey.MONSTERS).isDone(), "nothing to read");
    }

    @Test
    void theBoardsAskedForLongestAgoAreDropped() {
        var all = BoardKey.values();
        var loader = loader(manifest(all), Runnable::run, path -> picture(path));
        for (var key : all) {
            loader.take(key);
        }
        int before = decoded.size();
        loader.take(all[all.length - 1]);
        assertEquals(before, decoded.size(), "the last asked is held");
        loader.take(all[0]);
        assertEquals(before + 4, decoded.size(), "the first was dropped, past " + BoardArtLoader.KEPT);
    }

    @Test
    void theTableObjectsAreDecodedOnceInTheirOrder() {
        var files = new EnumMap<TablePicture, Path>(TablePicture.class);
        for (var picture : TablePicture.values()) {
            files.put(picture, Path.of("table", picture.key() + ".png"));
        }
        var manifest = new BoardArtManifest(Path.of("."), Map.of(), files);
        var loader = new BoardArtLoader(manifest, later, path -> picture(path),
                path -> BoardPicture.filled(4, 4, 0xFF000000 | decoded.size()), failure -> {
            throw new AssertionError(failure);
        });
        assertTrue(loader.table().isEmpty(), "asking starts the decoding");
        assertEquals(TablePicture.values().length, queued.size());
        run();
        var pictures = loader.table().orElseThrow();
        assertEquals(TablePicture.values().length, pictures.size());
        assertSame(pictures, loader.table().orElseThrow(), "decoded once");
        assertTrue(new BoardArtLoader(manifest(BoardKey.NILFGAARD), Runnable::run, path -> picture(path), failure -> {
        }).table().isEmpty(), "no table without its pictures");
    }

    private BoardArtLoader loader(BoardArtManifest manifest, Executor executor,
                                  Function<Path, BoardPicture> decoder) {
        return new BoardArtLoader(manifest, executor, decoder, failure -> {
            throw new AssertionError(failure);
        });
    }

    private BoardPicture picture(Path path) {
        synchronized (decoded) {
            decoded.add(path);
        }
        return BoardPicture.filled(2, 2, 0xFF808080);
    }

    private void run() {
        var now = List.copyOf(queued);
        queued.clear();
        now.forEach(Runnable::run);
    }

    private static BoardArtManifest manifest(BoardKey... keys) {
        var boards = new EnumMap<BoardKey, BoardArt>(BoardKey.class);
        for (var key : keys) {
            var dir = Path.of("boards", key.key());
            boards.put(key, new BoardArt(key, dir.resolve("ground.png"), dir.resolve("ground-normal.png"),
                    dir.resolve("frame.png"), dir.resolve("frame-normal.png"), 0.88f));
        }
        return new BoardArtManifest(Path.of("."), boards);
    }
}
