package io.github.digitalsmile.tavern.rules.resolution;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResolutionQueueTest {

    @Test
    void pushFrontKeepsTheProducedOrderAheadOfWaitingEffects() {
        var queue = new ResolutionQueue();
        queue.add(new Boost(0, 0, 1));
        queue.add(new Boost(0, 0, 2));
        queue.pushFront(List.of(new Boost(0, 0, 8), new Boost(0, 0, 9)));
        assertEquals(List.of(new Boost(0, 0, 8), new Boost(0, 0, 9), new Boost(0, 0, 1), new Boost(0, 0, 2)),
                queue.snapshot());
    }

    @Test
    void iteratesInResolutionOrderWithoutAllowingChanges() {
        var queue = new ResolutionQueue();
        queue.add(new Boost(0, 0, 1));
        queue.pushFront(List.of(new Boost(0, 0, 2)));
        var seen = new ArrayList<Effect>();
        queue.forEach(seen::add);
        assertEquals(queue.snapshot(), seen);
        var iterator = queue.iterator();
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
        assertEquals(2, queue.size());
    }

    @Test
    void copiesAreIndependent() {
        var queue = new ResolutionQueue();
        queue.add(new Boost(0, 0, 1));
        var copy = queue.copy();
        copy.poll();
        assertTrue(copy.isEmpty());
        assertEquals(1, queue.size());
    }
}
