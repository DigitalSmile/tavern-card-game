package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.image.Image;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceCacheTest {

    private final FaceCache cache = new FaceCache(new FaceComposer(Optional.empty()),
            FaceCache.requests(id -> id == 5 ? Optional.of(TestCards.unit(5, 4)) : Optional.empty()), new Direct());

    @Test
    void aFaceIsMadeWhenAskedForAndHandedOverOnce() {
        long key = FaceKey.front(5, CardStyle.ARTWORK).code();
        assertTrue(cache.take(key).isEmpty(), "asked for: being made");
        assertTrue(cache.isReady(key));
        assertTrue(cache.take(key).isPresent());
        assertFalse(cache.isReady(key), "handed over");
    }

    @Test
    void prefetchedFacesWaitToBeTaken() {
        long front = FaceKey.front(5, CardStyle.ARTWORK).code();
        long back = FaceKey.back(Faction.SKELLIGE, CardStyle.ARTWORK).code();
        cache.prefetch(List.of(front, back, 0L));
        assertTrue(cache.isReady(front));
        assertTrue(cache.isReady(back));
        assertTrue(cache.take(back).isPresent());
    }

    @Test
    void aFaceThatCannotBeMadeIsNotTriedAgain() {
        long unknown = FaceKey.front(99, CardStyle.ARTWORK).code();
        assertTrue(cache.take(unknown).isEmpty());
        assertTrue(cache.hasFailed(unknown));
        assertTrue(cache.take(unknown).isEmpty());
        assertFalse(cache.isReady(unknown));
        assertEquals(false, cache.hasArtwork());
        assertTrue(cache.numbers().isEmpty(), "no frame set, no number sheet");
    }

    @Test
    void requestsLookUpTheCard() {
        var requests = FaceCache.requests(id -> Optional.of(TestCards.unit(id, 3)));
        assertEquals(new FaceRequest.Front(TestCards.unit(8, 3), CardStyle.ARTWORK),
                requests.apply(FaceKey.front(8, CardStyle.ARTWORK)).orElseThrow());
        assertEquals(new FaceRequest.Back(Faction.MONSTERS, CardStyle.SIMPLE),
                requests.apply(FaceKey.back(Faction.MONSTERS, CardStyle.SIMPLE)).orElseThrow());
        assertEquals(new FaceRequest.PowerDigits(), requests.apply(FaceKey.powerDigits()).orElseThrow());
        assertEquals(new FaceRequest.ArmorDigits(), requests.apply(FaceKey.armorDigits()).orElseThrow());
        assertEquals(new FaceRequest.ArmorIcon(), requests.apply(FaceKey.armorIcon()).orElseThrow());
        assertEquals(new FaceRequest.ScoreDigits(), requests.apply(FaceKey.scoreDigits()).orElseThrow());
    }

    @Test
    void portraitsAreComposedOnTheCachesOwnThreadAndHandedToTheUi(@TempDir Path dump) throws IOException {
        var threads = new ArrayList<Thread>();
        var worker = new Direct() {
            @Override
            public void execute(Runnable command) {
                var thread = Thread.ofPlatform().unstarted(command);
                threads.add(thread);
                thread.start();
                try {
                    thread.join();
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
            }
        };
        var withArt = new FaceCache(new FaceComposer(Optional.of(FaceComposerTest.synthetic(dump))),
                FaceCache.requests(_ -> Optional.of(FaceComposerTest.UNIT)), worker);
        var delivered = new ArrayList<Thread>();
        var portraits = new ArrayList<Image>();
        withArt.portrait(5, new PortraitMarks(7, OptionalInt.empty(), 0), image -> {
            delivered.add(Thread.currentThread());
            portraits.add(image.orElseThrow());
        }, Runnable::run);
        assertEquals(1, portraits.size());
        assertEquals(0xFFFFFFFF, portraits.getFirst().argb(180 * CardFaces.PORTRAIT_WIDTH / 992,
                180 * CardFaces.PORTRAIT_HEIGHT / 1424), "the power it has now, in the frame set's digits");
        assertEquals(1, threads.size(), "composed on the worker");
        assertEquals(1, delivered.size(), "handed on once, by the given executor");
    }

    @Test
    void aLoadIsDoneOnceItsFacesAreMadeOrCannotBe() {
        long front = FaceKey.front(5, CardStyle.ARTWORK).code();
        long unknown = FaceKey.front(99, CardStyle.ARTWORK).code();
        var queued = new ArrayList<Runnable>();
        var later = new Direct() {
            @Override
            public void execute(Runnable command) {
                queued.add(command);
            }
        };
        var cache = new FaceCache(new FaceComposer(Optional.empty()),
                FaceCache.requests(id -> id == 5 ? Optional.of(TestCards.unit(5, 4)) : Optional.empty()), later);
        var load = cache.load(List.of(front, unknown, 0L));
        assertFalse(load.isDone(), "both on their way");
        assertTrue(cache.load(List.of(front)) != load && queued.size() == 2, "asked again: not made twice");
        queued.forEach(Runnable::run);
        assertTrue(load.isDone(), "made, and failed");
        assertTrue(cache.isReady(front));
        assertTrue(cache.hasFailed(unknown));
        assertTrue(cache.load(List.of(front, unknown)).isDone(), "known already: done at once");
    }

    @Test
    void aPortraitMadeAheadIsHandedOverWithoutComposingItAgain(@TempDir Path dump) throws IOException {
        var composed = new ArrayList<Runnable>();
        var counting = new Direct() {
            @Override
            public void execute(Runnable command) {
                composed.add(command);
                command.run();
            }
        };
        var withArt = new FaceCache(new FaceComposer(Optional.of(FaceComposerTest.synthetic(dump))),
                FaceCache.requests(_ -> Optional.of(FaceComposerTest.UNIT)), counting);
        var marks = new PortraitMarks(7, OptionalInt.empty(), 0);
        assertTrue(withArt.loadPortrait(5, marks).isDone());
        assertEquals(1, composed.size());
        var portraits = new ArrayList<Image>();
        withArt.portrait(5, marks, image -> portraits.add(image.orElseThrow()), Runnable::run);
        withArt.portrait(5, marks, image -> portraits.add(image.orElseThrow()), Runnable::run);
        assertEquals(2, portraits.size());
        assertEquals(1, composed.size(), "kept: composed once");
        withArt.portrait(5, new PortraitMarks(8, OptionalInt.empty(), 0), _ -> { }, Runnable::run);
        withArt.portraitOverlay(5, marks, _ -> { }, Runnable::run);
        assertEquals(3, composed.size(), "other numbers, and the overlay, are portraits of their own");
    }

    /// Runs every task at once, on the caller's thread.
    private static class Direct extends AbstractExecutorService {

        private boolean shut;

        @Override
        public void execute(Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
            shut = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            shut = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return shut;
        }

        @Override
        public boolean isTerminated() {
            return shut;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }
}
