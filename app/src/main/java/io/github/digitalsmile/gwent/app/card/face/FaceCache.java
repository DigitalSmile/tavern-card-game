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
import java.util.LinkedHashMap;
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
/// definition), composed in the background at the face array's size, and kept until the renderer
/// takes it. A face that fails is logged once and never tried again: its card stays procedural.
/// The portraits (ADR 0050, ADR 0053) are composed by the same workers and the latest
/// [#PORTRAITS] kept, so a portrait made ahead (ADR 0092) or shown before comes back at once.
///
/// Since ADR 0092 the workers are several: composing is most of the wait for a card's art to show
/// (the art decoded from the dump at its largest and scaled, about 40 ms a face), and the composer
/// keeps no state between faces, so they are made side by side, as many at once as the machine
/// has cores less one.
public final class FaceCache implements CardFaces, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(FaceCache.class);

    private final FaceComposer composer;
    private final Function<FaceKey, Optional<FaceRequest>> requests;
    private final ExecutorService worker;
    /// How many portraits are kept: a few pages of the deck builder's grid and a match's cards.
    static final int PORTRAITS = 128;

    private final Map<Long, FaceImage> ready = new ConcurrentHashMap<>();
    private final Map<Long, CompletableFuture<Void>> pending = new ConcurrentHashMap<>();
    private final Set<Long> failed = ConcurrentHashMap.newKeySet();
    /// The portraits made and being made, the least recently asked for dropped first.
    private final Map<Portrayed, CompletableFuture<Optional<Image>>> portraits = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Portrayed, CompletableFuture<Optional<Image>>> eldest) {
            return size() > PORTRAITS;
        }
    };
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

    /// A cache over `defs`, composing on a pool of daemon threads, one fewer than the cores (ADR 0092).
    public static FaceCache of(FaceComposer composer, IntFunction<Optional<CardDef>> defs) {
        int workers = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        return new FaceCache(composer, requests(defs), Executors.newFixedThreadPool(workers,
                Thread.ofPlatform().daemon().priority(Thread.NORM_PRIORITY - 1).name("card-faces-", 0).factory()));
    }

    /// One portrait: the card, its numbers, and whether it is the overlay without the art.
    private record Portrayed(int cardId, PortraitMarks marks, boolean overlay) {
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
    public CompletableFuture<Void> load(Collection<Long> keys) {
        return CompletableFuture.allOf(keys.stream().map(this::make).toArray(CompletableFuture[]::new));
    }

    @Override
    public CompletableFuture<Void> loadPortrait(int cardId, PortraitMarks marks) {
        return portrait(cardId, marks, false).thenApply(_ -> null);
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
        portrait(cardId, marks, false).thenAcceptAsync(onUi, ui);
    }

    /// [#portraitOverlay(int, PortraitMarks, Consumer)], `onUi` run by `ui`.
    void portraitOverlay(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi, Executor ui) {
        portrait(cardId, marks, true).thenAcceptAsync(onUi, ui);
    }

    /// The portrait of `cardId` with `marks`, the overlay without its art when `overlay`: kept, being
    /// made, or made now on the workers at the portrait's size. Empty without the art, or when it
    /// cannot be made (then logged and not kept).
    private CompletableFuture<Optional<Image>> portrait(int cardId, PortraitMarks marks, boolean overlay) {
        if (!composer.hasArtwork()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        var key = new Portrayed(cardId, marks, overlay);
        synchronized (portraits) {
            var known = portraits.get(key);
            if (known != null) {
                return known;
            }
            var request = requests.apply(FaceKey.front(cardId, CardStyle.ARTWORK))
                    .flatMap(found -> found instanceof FaceRequest.Front(var def, _)
                            ? Optional.of(overlay ? new FaceRequest.PortraitOverlay(def, marks)
                            : new FaceRequest.Portrait(def, marks)) : Optional.<FaceRequest>empty());
            var made = CompletableFuture.supplyAsync(() -> request.map(found ->
                            Image.of(composer.compose(found, PORTRAIT_WIDTH, PORTRAIT_HEIGHT))), worker)
                    .exceptionally(failure -> {
                        LOG.warn("cannot compose the portrait of {}: {}", cardId, failure.toString());
                        synchronized (portraits) {
                            portraits.remove(key);
                        }
                        return Optional.empty();
                    });
            portraits.put(key, made);
            return made;
        }
    }

    /// Whether the face of `key` is made and not yet taken.
    public boolean isReady(long key) {
        return ready.containsKey(key);
    }

    /// Whether the face of `key` could not be made.
    public boolean hasFailed(long key) {
        return failed.contains(key);
    }

    /// Starts making the face of `key` unless it is made, being made or failed; done when it is made
    /// or has failed.
    private CompletableFuture<Void> make(long key) {
        if (key == 0 || ready.containsKey(key) || failed.contains(key)) {
            return CompletableFuture.completedFuture(null);
        }
        var making = new CompletableFuture<Void>();
        var already = pending.putIfAbsent(key, making);
        if (already != null) {
            return already;
        }
        try {
            worker.execute(() -> compose(key, making));
        } catch (RuntimeException e) {
            pending.remove(key);
            making.complete(null);
        }
        return making;
    }

    private void compose(long key, CompletableFuture<Void> making) {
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
            making.complete(null);
        }
    }

    @Override
    public void close() {
        worker.shutdownNow();
    }
}
