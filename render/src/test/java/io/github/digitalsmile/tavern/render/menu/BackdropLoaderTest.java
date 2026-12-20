package io.github.digitalsmile.tavern.render.menu;

import io.github.digitalsmile.tavern.render.board.art.BoardPicture;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The backdrops decoded ahead (ADR 0134): the loading screen waits for every one of them.
class BackdropLoaderTest {

    private final List<Runnable> queued = new ArrayList<>();

    @Test
    void everyBackdropIsStartedOnceAndEachLoadIsDoneWhenItsPicturesAre() {
        var manifest = new BackdropManifest(List.of(
                new Backdrop("a", "A", Path.of("a.jpg"), Path.of("a-mask.png")),
                new Backdrop("b", "B", Path.of("b.jpg"), Path.of("b-mask.png"))));
        var loader = new BackdropLoader(manifest, queued::add, _ -> BoardPicture.filled(2, 2, 0xFF000000),
                Throwable::printStackTrace);
        var loads = loader.loads();
        assertEquals(2, loads.size());
        assertEquals(4, queued.size(), "a picture and a mask each");
        assertEquals(loads, loader.loads(), "started once");
        assertEquals(4, queued.size());
        assertFalse(loads.getFirst().isDone());
        List.copyOf(queued).forEach(Runnable::run);
        assertTrue(loads.stream().allMatch(load -> load.isDone()));
        assertTrue(loader.take(1).isPresent(), "the canvas takes what the loading screen read");
    }
}
