package io.github.digitalsmile.gwent.app.card.face;

import dev.goldberry.Goldberry;
import dev.goldberry.image.Image;
import io.github.digitalsmile.gwent.render.face.DigitSheet;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.face.NumberSheet;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

/// The faces being made and made (ADR 0049): a [FaceKey] asked for is looked up (the card's
/// definition), composed on a background thread at the face array's size, and kept until the
/// renderer takes it. A face that fails is logged once and never tried again: its card stays
/// procedural. The inspect view's portraits are composed on the same thread (ADR 0053), which is the
/// only one the composer is used from.
public final class FaceCache implements CardFaces, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(FaceCache.class);

    private final FaceComposer composer;
    private final Function<FaceKey, Optional<FaceRequest>> requests;
    private final ExecutorService worker;
    private final Map<Long, FaceImage> ready = new ConcurrentHashMap<>();
    private final Set<Long> pending = ConcurrentHashMap.newKeySet();
    private final Set<Long> failed = ConcurrentHashMap.newKeySet();
    private final Optional<NumberSheet> sheet;
    private final DigitSheet digits;

    /// @param requests what a key draws; empty for a key that names nothing
    /// @param worker   where faces are composed, one at a time
    public FaceCache(FaceComposer composer, Function<FaceKey, Optional<FaceRequest>> requests, ExecutorService worker) {
        this.composer = Objects.requireNonNull(composer, "composer");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.worker = Objects.requireNonNull(worker, "worker");
        this.sheet = composer.numberSheet();
        this.digits = composer.digitSheet();
    }

    /// A cache over `defs`, composing on one virtual thread.
    public static FaceCache of(FaceComposer composer, IntFunction<Optional<CardDef>> defs) {
        return new FaceCache(composer, requests(defs),
                Executors.newSingleThreadExecutor(Thread.ofVirtual().name("card-faces").factory()));
    }

    /// What each key draws: a front's definition, a back's faction, a layer of the number sheet.
    public static Function<FaceKey, Optional<FaceRequest>> requests(IntFunction<Optional<CardDef>> defs) {
        return key -> switch (key.kind()) {
            case FRONT -> defs.apply(key.id()).map(def -> new FaceRequest.Front(def, key.style()));
            case OVERLAY -> defs.apply(key.id()).map(FaceRequest.Overlay::new);
            case BACK -> Optional.of(new FaceRequest.Back(key.faction(), key.style()));
            case POWER_DIGITS -> Optional.of(new FaceRequest.PowerDigits());
            case ARMOR_DIGITS -> Optional.of(new FaceRequest.ArmorDigits());
            case ARMOR_ICON -> Optional.of(new FaceRequest.ArmorIcon());
            case SCORE_DIGITS -> Optional.of(new FaceRequest.ScoreDigits());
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
    public Optional<NumberSheet> numbers() {
        return sheet;
    }

    @Override
    public Optional<DigitSheet> digits() {
        return Optional.of(digits);
    }

    @Override
    public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
        portrait(cardId, marks, onUi, Goldberry.ui());
    }

    @Override
    public void portraitOverlay(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
        portraitOverlay(cardId, marks, onUi, Goldberry.ui());
    }

    /// [#portrait(int, PortraitMarks, Consumer)], `onUi` run by `ui`.
    void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi, Executor ui) {
        portrait(cardId, def -> new FaceRequest.Portrait(def, marks), onUi, ui);
    }

    /// [#portraitOverlay(int, PortraitMarks, Consumer)], `onUi` run by `ui`.
    void portraitOverlay(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi, Executor ui) {
        portrait(cardId, def -> new FaceRequest.PortraitOverlay(def, marks), onUi, ui);
    }

    /// What `drawn` asks of `cardId`'s definition, composed at the portrait's size on the worker.
    private void portrait(int cardId, Function<CardDef, FaceRequest> drawn, Consumer<Optional<Image>> onUi,
                          Executor ui) {
        if (!composer.hasArtwork()) {
            ui.execute(() -> onUi.accept(Optional.empty()));
            return;
        }
        var request = requests.apply(FaceKey.front(cardId, CardStyle.ARTWORK))
                .flatMap(found -> found instanceof FaceRequest.Front(var def, _)
                        ? Optional.of(drawn.apply(def)) : Optional.empty());
        CompletableFuture.supplyAsync(() -> request.map(found ->
                        Image.of(composer.compose(found, PORTRAIT_WIDTH, PORTRAIT_HEIGHT))), worker)
                .thenAcceptAsync(onUi, ui)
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
