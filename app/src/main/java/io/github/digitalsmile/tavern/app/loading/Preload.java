package io.github.digitalsmile.tavern.app.loading;

import io.github.digitalsmile.tavern.app.card.face.CardFaces;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/// Everything the game reads before the main menu, being read (ADR 0092, ADR 0134): every [Part]
/// started at once, each counted as it is done or has failed, for the loading screen's bar.
public final class Preload {

    /// One thing to read ahead: the card faces' and portraits' each, a menu backdrop, a board's
    /// pictures, the table objects, a picture of the UI kit.
    ///
    /// @param kind  what it is, for the log (`face`, `backdrop`, `board`, …)
    /// @param start starts reading it; the future is done when it is read or could not be
    public record Part(String kind, Supplier<? extends CompletableFuture<?>> start) {
        public Part {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(start, "start");
        }
    }

    private final int total;
    private final AtomicInteger done = new AtomicInteger();
    private final CompletableFuture<Void> finished;

    private Preload(List<Part> parts) {
        total = parts.size();
        var counted = new ArrayList<CompletableFuture<Void>>(total);
        for (var part : parts) {
            counted.add(counted(started(part)));
        }
        finished = CompletableFuture.allOf(counted.toArray(CompletableFuture[]::new));
    }

    /// Starts every part.
    public static Preload start(List<Part> parts) {
        return new Preload(List.copyOf(parts));
    }

    /// Starts making `plan` with `faces` (ADR 0092).
    public static Preload start(CardFaces faces, PreloadPlan plan) {
        return start(parts(faces, plan));
    }

    /// The parts of `plan`: a face a part, a portrait a part.
    public static List<Part> parts(CardFaces faces, PreloadPlan plan) {
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(plan, "plan");
        var parts = new ArrayList<Part>(plan.size());
        for (long key : plan.faces()) {
            parts.add(new Part("face", () -> faces.load(List.of(key))));
        }
        for (var portrait : plan.portraits()) {
            parts.add(new Part("portrait", () -> faces.loadPortrait(portrait.cardId(), portrait.marks())));
        }
        return List.copyOf(parts);
    }

    /// How many parts of each kind there are, in the order the kinds first come: for the log.
    public static Map<String, Long> kinds(List<Part> parts) {
        return parts.stream().collect(Collectors.groupingBy(Part::kind, LinkedHashMap::new, Collectors.counting()));
    }

    /// A part's future; a part that throws as it starts has failed, and is done.
    private static CompletableFuture<?> started(Part part) {
        try {
            return part.start().get();
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private CompletableFuture<Void> counted(CompletableFuture<?> part) {
        return part.handle((_, _) -> {
            done.incrementAndGet();
            return null;
        });
    }

    /// How many things are read (or could not be).
    public int done() {
        return done.get();
    }

    /// How many things there are to read.
    public int total() {
        return total;
    }

    /// How far it has come, 0 to 1; 1 for nothing to read.
    public double fraction() {
        return total == 0 ? 1 : done() / (double) total;
    }

    /// Done once everything is read or could not be; never fails.
    public CompletableFuture<Void> finished() {
        return finished;
    }
}
