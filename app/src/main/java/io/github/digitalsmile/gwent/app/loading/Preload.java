package io.github.digitalsmile.gwent.app.loading;

import io.github.digitalsmile.gwent.app.card.face.CardFaces;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/// A [PreloadPlan] being made (ADR 0092): everything asked of the face cache at once, its workers
/// making them side by side, and counted as each is done, for the loading screen's bar.
public final class Preload {

    private final int total;
    private final AtomicInteger done = new AtomicInteger();
    private final CompletableFuture<Void> finished;

    private Preload(CardFaces faces, PreloadPlan plan) {
        total = plan.size();
        var parts = new ArrayList<CompletableFuture<Void>>(total);
        for (long key : plan.faces()) {
            parts.add(counted(faces.load(List.of(key))));
        }
        for (var portrait : plan.portraits()) {
            parts.add(counted(faces.loadPortrait(portrait.cardId(), portrait.marks())));
        }
        finished = CompletableFuture.allOf(parts.toArray(CompletableFuture[]::new));
    }

    /// Starts making `plan` with `faces`.
    public static Preload start(CardFaces faces, PreloadPlan plan) {
        return new Preload(Objects.requireNonNull(faces, "faces"), Objects.requireNonNull(plan, "plan"));
    }

    private CompletableFuture<Void> counted(CompletableFuture<Void> part) {
        return part.handle((_, _) -> {
            done.incrementAndGet();
            return null;
        });
    }

    /// How many things are made (or could not be).
    public int done() {
        return done.get();
    }

    /// How many things the plan has.
    public int total() {
        return total;
    }

    /// How far it has come, 0 to 1; 1 for an empty plan.
    public double fraction() {
        return total == 0 ? 1 : done() / (double) total;
    }

    /// Done once everything is made or could not be; never fails.
    public CompletableFuture<Void> finished() {
        return finished;
    }
}
