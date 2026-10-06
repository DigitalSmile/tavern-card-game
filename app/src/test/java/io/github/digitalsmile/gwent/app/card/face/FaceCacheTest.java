package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceCacheTest {

    private final FaceCache cache = new FaceCache(new FaceComposer(Optional.empty()),
            FaceCache.requests(id -> id == 5 ? Optional.of(TestCards.unit(5, 4)) : Optional.empty(),
                    language -> new CardNames(id -> (language == Language.RUSSIAN ? "Карта " : "Card ") + id, _ -> "")),
            new Direct());

    @Test
    void aFaceIsMadeWhenAskedForAndHandedOverOnce() {
        long key = FaceKey.front(5, CardStyle.SIMPLE, Language.ENGLISH).code();
        assertTrue(cache.take(key).isEmpty(), "asked for: being made");
        assertTrue(cache.isReady(key));
        assertTrue(cache.take(key).isPresent());
        assertFalse(cache.isReady(key), "handed over");
    }

    @Test
    void prefetchedFacesWaitToBeTaken() {
        long front = FaceKey.front(5, CardStyle.ARTWORK, Language.RUSSIAN).code();
        long back = FaceKey.back(Faction.SKELLIGE, CardStyle.ARTWORK).code();
        cache.prefetch(List.of(front, back, 0L));
        assertTrue(cache.isReady(front));
        assertTrue(cache.isReady(back));
        assertTrue(cache.take(back).isPresent());
    }

    @Test
    void aFaceThatCannotBeMadeIsNotTriedAgain() {
        long unknown = FaceKey.front(99, CardStyle.SIMPLE, Language.ENGLISH).code();
        assertTrue(cache.take(unknown).isEmpty());
        assertTrue(cache.hasFailed(unknown));
        assertTrue(cache.take(unknown).isEmpty());
        assertFalse(cache.isReady(unknown));
        assertEquals(false, cache.hasArtwork());
    }

    @Test
    void requestsLookUpTheCardAndItsNameInTheKeysLanguage() {
        var requests = FaceCache.requests(id -> Optional.of(TestCards.unit(id, 3)),
                language -> new CardNames(id -> language.code() + id, _ -> ""));
        var front = requests.apply(FaceKey.front(8, CardStyle.ARTWORK, Language.RUSSIAN)).orElseThrow();
        assertEquals("ru8", ((FaceRequest.Front) front).name());
        assertEquals(new FaceRequest.Back(Faction.MONSTERS, CardStyle.SIMPLE),
                requests.apply(FaceKey.back(Faction.MONSTERS, CardStyle.SIMPLE)).orElseThrow());
    }

    /// Runs every task at once, on the caller's thread.
    private static final class Direct extends AbstractExecutorService {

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
