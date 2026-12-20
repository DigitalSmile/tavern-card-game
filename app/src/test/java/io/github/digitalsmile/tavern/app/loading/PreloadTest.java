package io.github.digitalsmile.tavern.app.loading;

import dev.goldberry.image.Image;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreloadTest {

    /// Faces whose every load waits until the test lets it finish.
    static final class Waiting implements CardFaces {

        final List<CompletableFuture<Void>> loads = new ArrayList<>();
        final List<Long> keys = new ArrayList<>();
        final List<Integer> portraits = new ArrayList<>();

        @Override
        public Optional<FaceImage> take(long key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(Collection<Long> keys) {
        }

        @Override
        public CompletableFuture<Void> load(Collection<Long> asked) {
            keys.addAll(asked);
            var load = new CompletableFuture<Void>();
            loads.add(load);
            return load;
        }

        @Override
        public CompletableFuture<Void> loadPortrait(int cardId, PortraitMarks marks) {
            portraits.add(cardId);
            var load = new CompletableFuture<Void>();
            loads.add(load);
            return load;
        }

        @Override
        public boolean hasArtwork() {
            return true;
        }

        @Override
        public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            onUi.accept(Optional.empty());
        }
    }

    private static final PortraitMarks MARKS = new PortraitMarks(3, OptionalInt.empty(), 0);

    @Test
    void everythingIsAskedAtOnceAndCountedAsItIsDone() {
        var faces = new Waiting();
        var plan = new PreloadPlan(List.of(11L, 12L), List.of(new PreloadPlan.Portrait(7, MARKS)));
        var preload = Preload.start(faces, plan);
        assertEquals(List.of(11L, 12L), faces.keys);
        assertEquals(List.of(7), faces.portraits);
        assertEquals(3, preload.total());
        assertEquals(0, preload.done());
        faces.loads.get(1).complete(null);
        faces.loads.get(2).completeExceptionally(new IllegalStateException("no art"));
        assertEquals(2, preload.done(), "a failure counts as done");
        assertEquals(2 / 3.0, preload.fraction(), 1e-9);
        assertFalse(preload.finished().isDone());
        faces.loads.getFirst().complete(null);
        assertTrue(preload.finished().isDone());
        assertFalse(preload.finished().isCompletedExceptionally(), "and never fails the whole");
    }

    @Test
    void anEmptyPlanIsDoneAtOnce() {
        var preload = Preload.start(new Waiting(), PreloadPlan.NOTHING);
        assertTrue(preload.finished().isDone());
        assertEquals(1, preload.fraction());
    }

    @Test
    void aPartThatFailsOrThrowsAsItStartsIsCountedDone() {
        var waiting = new CompletableFuture<Void>();
        var preload = Preload.start(List.of(
                new Preload.Part("board", () -> CompletableFuture.failedFuture(new IllegalStateException("gone"))),
                new Preload.Part("kit", () -> {
                    throw new IllegalStateException("cannot start");
                }),
                new Preload.Part("backdrop", () -> waiting)));
        assertEquals(3, preload.total());
        assertEquals(2, preload.done());
        assertFalse(preload.finished().isDone());
        waiting.complete(null);
        assertTrue(preload.finished().isDone() && !preload.finished().isCompletedExceptionally(), "never fails");
        assertEquals(1, preload.fraction(), 1e-9);
    }
}
