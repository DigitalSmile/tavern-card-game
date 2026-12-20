package io.github.digitalsmile.tavern.rules.resolution;

import io.github.digitalsmile.tavern.rules.effect.Effect;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/// Explicit FIFO of pending [Effect]s held in the game state (plan section 4.1: resolution queue
/// instead of the Java call stack). The effects are immutable records, so a copy of the queue is a
/// shallow one.
///
/// Triggers push effects here; the engine pops and resolves them until the queue is empty or an
/// effect needs input (then the state carries a [PendingChoice]). Because the queue is data, a
/// state can be copied, hashed and serialized at any point. The invariant checker asserts the
/// queue is empty at every action boundary unless a choice is pending.
///
/// Resolution is depth-first: the effects one effect produces (a destroyed unit's Deathwish, a
/// Deploy's damage) are pushed to the front with [#pushFront], so they resolve before the
/// effects that were already waiting.
public final class ResolutionQueue implements Iterable<Effect> {

    private final ArrayDeque<Effect> effects;

    public ResolutionQueue() {
        effects = new ArrayDeque<>();
    }

    private ResolutionQueue(ResolutionQueue other) {
        effects = new ArrayDeque<>(other.effects);
    }

    /// Appends an effect to resolve after all queued ones.
    public void add(Effect effect) {
        effects.addLast(effect);
    }

    /// Puts `produced` in front of every queued effect, keeping their order.
    public void pushFront(List<? extends Effect> produced) {
        for (int i = produced.size() - 1; i >= 0; i--) {
            effects.addFirst(produced.get(i));
        }
    }

    /// Puts `items` right behind the first queued effect that matches `marker`, keeping their order.
    ///
    /// @return whether a queued effect matched (otherwise nothing changed)
    public boolean insertAfter(Predicate<? super Effect> marker, List<? extends Effect> items) {
        var before = new ArrayDeque<Effect>(effects.size() + items.size());
        while (!effects.isEmpty()) {
            var effect = effects.removeFirst();
            before.addLast(effect);
            if (marker.test(effect)) {
                before.addAll(items);
                before.addAll(effects);
                effects.clear();
                effects.addAll(before);
                return true;
            }
        }
        effects.addAll(before);
        return false;
    }

    /// Removes and returns the next effect.
    public Effect poll() {
        return effects.removeFirst();
    }

    public boolean isEmpty() {
        return effects.isEmpty();
    }

    public int size() {
        return effects.size();
    }

    /// Queued effects in resolution order.
    public List<Effect> snapshot() {
        return List.copyOf(effects);
    }

    /// Queued effects in resolution order, without a copy; the queue must not change meanwhile.
    @Override
    public Iterator<Effect> iterator() {
        return Collections.unmodifiableCollection(effects).iterator();
    }

    /// Copy sharing the (immutable) effects.
    public ResolutionQueue copy() {
        return new ResolutionQueue(this);
    }
}
