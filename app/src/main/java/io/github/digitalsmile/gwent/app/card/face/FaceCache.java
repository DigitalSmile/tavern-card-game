package io.github.digitalsmile.gwent.app.card.face;

import dev.goldberry.Goldberry;
import dev.goldberry.image.Image;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

/// The faces being made and made (ADR 0049): a [FaceKey] asked for is looked up (the card's
/// definition and its name in the key's language), composed on a background thread at the face
/// array's size, and kept until the renderer takes it. A face that fails is logged once and never
/// tried again: its card stays procedural.
public final class FaceCache implements CardFaces, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(FaceCache.class);

    private final FaceComposer composer;
    private final Function<FaceKey, Optional<FaceRequest>> requests;
    private final ExecutorService worker;
    private final Map<Long, FaceImage> ready = new ConcurrentHashMap<>();
    private final Set<Long> pending = ConcurrentHashMap.newKeySet();
    private final Set<Long> failed = ConcurrentHashMap.newKeySet();

    /// @param requests what a key draws; empty for a key that names nothing
    /// @param worker   where faces are composed, one at a time
    public FaceCache(FaceComposer composer, Function<FaceKey, Optional<FaceRequest>> requests, ExecutorService worker) {
        this.composer = Objects.requireNonNull(composer, "composer");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.worker = Objects.requireNonNull(worker, "worker");
    }

    /// A cache over `defs` and `names`, composing on one virtual thread.
    public static FaceCache of(FaceComposer composer, IntFunction<Optional<CardDef>> defs,
                               Function<Language, CardNames> names) {
        return new FaceCache(composer, requests(defs, names),
                Executors.newSingleThreadExecutor(Thread.ofVirtual().name("card-faces").factory()));
    }

    /// What each key draws: a front's definition and name, a back's faction.
    public static Function<FaceKey, Optional<FaceRequest>> requests(IntFunction<Optional<CardDef>> defs,
                                                                   Function<Language, CardNames> names) {
        return key -> switch (key.side()) {
            case FRONT -> defs.apply(key.id()).map(def -> new FaceRequest.Front(def,
                    names.apply(key.language()).name().apply(key.id()), key.style()));
            case BACK -> Optional.of(new FaceRequest.Back(key.faction(), key.style()));
        };
    }

    @Override
    public Optional<FaceImage> take(long key) {
        var face = ready.remove(key);
        if (face != null) {
            return Optional.of(face);
        }
        make(key);
        return Optional.empty();
    }

    @Override
    public void prefetch(Collection<Long> keys) {
        keys.forEach(this::make);
    }

    @Override
    public boolean hasArtwork() {
        return composer.hasArtwork();
    }

    @Override
    public void portrait(int cardId, Language language, Consumer<Optional<Image>> onUi) {
        if (!composer.hasArtwork()) {
            onUi.accept(Optional.empty());
            return;
        }
        var request = requests.apply(FaceKey.front(cardId, CardStyle.ARTWORK, language));
        Goldberry.async(() -> request.map(found -> Image.of(composer.compose(found, PORTRAIT_WIDTH, PORTRAIT_HEIGHT))))
                .thenAccept(onUi)
                .exceptionally(failure -> {
                    LOG.warn("cannot compose the portrait of {}: {}", cardId, failure.toString());
                    return null;
                });
    }

    /// Whether the face of `key` is made and not yet taken.
    public boolean isReady(long key) {
        return ready.containsKey(key);
    }

    /// Whether the face of `key` could not be made.
    public boolean hasFailed(long key) {
        return failed.contains(key);
    }

    private void make(long key) {
        if (key == 0 || ready.containsKey(key) || failed.contains(key) || !pending.add(key)) {
            return;
        }
        try {
            worker.execute(() -> compose(key));
        } catch (RuntimeException e) {
            pending.remove(key);
        }
    }

    private void compose(long key) {
        try {
            var request = requests.apply(FaceKey.of(key));
            if (request.isEmpty()) {
                failed.add(key);
                return;
            }
            var pixels = composer.compose(request.get(), FaceImage.WIDTH, FaceImage.HEIGHT);
            ready.put(key, FaceImage.of(pixels.pixels()));
        } catch (RuntimeException e) {
            failed.add(key);
            LOG.warn("cannot compose the face {}: {}", FaceKey.of(key), e.toString());
        } finally {
            pending.remove(key);
        }
    }

    @Override
    public void close() {
        worker.shutdownNow();
    }
}
