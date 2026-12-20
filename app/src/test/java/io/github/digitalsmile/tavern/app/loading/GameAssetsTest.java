package io.github.digitalsmile.tavern.app.loading;

import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.board.art.BoardKey;
import io.github.digitalsmile.tavern.render.board.art.BoardPictures;
import io.github.digitalsmile.tavern.render.board.art.TableBoards;
import io.github.digitalsmile.tavern.render.menu.Backdrop;
import io.github.digitalsmile.tavern.render.menu.BackdropLoader;
import io.github.digitalsmile.tavern.render.menu.BackdropManifest;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Everything read before the menu (ADR 0134): faces, backdrops, the table, the first match's boards,
/// the UI kit's pictures and the Characters' avatars (ADR 0136), each a part of the loading screen's count.
class GameAssetsTest {

    /// Boards that record what was fetched; Skellige has no art.
    private static final class Boards implements BoardArtProvider {

        final List<Object> fetched = new ArrayList<>();

        @Override
        public Optional<BoardPictures> take(BoardKey key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(TableBoards table) {
        }

        @Override
        public boolean has(BoardKey key) {
            return key != BoardKey.SKELLIGE;
        }

        @Override
        public CompletableFuture<?> fetch(BoardKey key) {
            fetched.add(key);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<?> fetchTable() {
            fetched.add("table");
            return CompletableFuture.completedFuture(null);
        }
    }

    private static Optional<BackdropLoader> backdrops() {
        var manifest = new BackdropManifest(List.of(
                new Backdrop("a", "A", Path.of("a.jpg"), Path.of("a-mask.png")),
                new Backdrop("b", "B", Path.of("b.jpg"), Path.of("b-mask.png")),
                new Backdrop("c", "C", Path.of("c.jpg"), Path.of("c-mask.png"))));
        return Optional.of(new BackdropLoader(manifest, _ -> {
        }, Throwable::printStackTrace));
    }

    @Test
    void everythingTheMenuAndItsFirstMatchShowIsAPart() {
        var boards = new Boards();
        var read = new ArrayList<Path>();
        var plan = new PreloadPlan(List.of(1L, 2L), List.of(), List.of(Faction.MONSTERS, Faction.MONSTERS,
                Faction.SKELLIGE));
        var assets = new GameAssets(new PreloadTest.Waiting(), plan, backdrops(), boards,
                List.of(Path.of("kit/a.png"), Path.of("kit/b.png")), file -> {
            read.add(file);
            return CompletableFuture.completedFuture(null);
        });
        var parts = assets.parts();
        assertEquals(Map.of("face", 2L, "backdrop", 3L, "table", 1L, "board", 1L, "kit", 2L), Preload.kinds(parts));
        assertEquals(List.of("face", "backdrop", "table", "board", "kit"), List.copyOf(Preload.kinds(parts).keySet()),
                "the cards first");
        assertTrue(boards.fetched.isEmpty() && read.isEmpty(), "nothing read before the preload starts");
        var preload = Preload.start(parts);
        assertEquals(List.of("table", BoardKey.MONSTERS), boards.fetched, "Monsters once, Skellige has no art");
        assertEquals(List.of(Path.of("kit/a.png"), Path.of("kit/b.png")), read);
        assertEquals(4, preload.done(), "the table, the board and the two kit pictures; faces and backdrops on their way");
    }

    @Test
    void withoutArtOnlyTheKitIsLeftAndNothingAtAllMeansNoParts() {
        var plan = new PreloadPlan(List.of(1L), List.of(), List.of(Faction.NILFGAARD)).withoutFaces();
        var parts = new GameAssets(new PreloadTest.Waiting(), plan, Optional.empty(), BoardArtProvider.NONE,
                List.of(Path.of("kit/a.png")), _ -> CompletableFuture.completedFuture(null)).parts();
        assertEquals(Map.of("kit", 1L), Preload.kinds(parts));
        assertTrue(new GameAssets(new PreloadTest.Waiting(), plan, Optional.empty(), BoardArtProvider.NONE, List.of(),
                _ -> CompletableFuture.completedFuture(null)).parts().isEmpty());
    }

    @Test
    void everyCharactersAvatarIsAPartAfterTheKit() {
        var plan = new PreloadPlan(List.of(), List.of(), List.of()).withoutFaces();
        var read = new ArrayList<Path>();
        var parts = new GameAssets(new PreloadTest.Waiting(), plan, Optional.empty(), BoardArtProvider.NONE,
                List.of(Path.of("kit/a.png")), _ -> CompletableFuture.completedFuture(null),
                List.of(Path.of("avatars/zyvik.png"), Path.of("avatars/jorulf.png")), file -> {
            read.add(file);
            return CompletableFuture.completedFuture(null);
        }).parts();
        assertEquals(List.of("kit", "avatar"), List.copyOf(Preload.kinds(parts).keySet()));
        assertEquals(2L, Preload.kinds(parts).get("avatar"));
        assertTrue(read.isEmpty(), "nothing read before the preload starts");
        assertEquals(3, Preload.start(parts).done());
        assertEquals(List.of(Path.of("avatars/zyvik.png"), Path.of("avatars/jorulf.png")), read);
    }
}
