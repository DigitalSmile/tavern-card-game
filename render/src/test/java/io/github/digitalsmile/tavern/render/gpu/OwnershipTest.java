package io.github.digitalsmile.tavern.render.gpu;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// What a [GpuOwner] keeps, without a GPU: resources closed in the reverse of the order they were
/// owned, each once, the closed ones skipped, a released one closed at once and not again.
class OwnershipTest {

    /// A resource that writes its name into `closes` when it is closed.
    private static final class Fake {

        private final String name;
        private final List<String> closes;
        private boolean closed;

        Fake(String name, List<String> closes) {
            this.name = name;
            this.closes = closes;
        }

        void close() {
            closes.add(name);
            closed = true;
        }
    }

    private final List<String> closes = new ArrayList<>();
    private final Ownership<Fake> owned = new Ownership<>(fake -> fake.closed, Fake::close);

    private Fake fake(String name) {
        return new Fake(name, closes);
    }

    @Test
    void theResourcesAreClosedLastOwnedFirst() {
        var pipeline = fake("pipeline");
        assertSame(pipeline, owned.own(pipeline));
        owned.own(fake("buffer"));
        owned.own(fake("sampler"));
        owned.close();
        assertEquals(List.of("sampler", "buffer", "pipeline"), closes);
    }

    @Test
    void eachIsClosedOnceAndTheClosedOnesAreSkipped() {
        var early = fake("early");
        owned.own(fake("first"));
        owned.own(early);
        early.close();
        owned.close();
        owned.close();
        assertEquals(List.of("early", "first"), closes, "the early one not again, the second close nothing");
    }

    @Test
    void aReleasedResourceIsClosedAtOnceAndItsReplacementTakesTheLastPlace() {
        var old = fake("old");
        owned.own(fake("pipeline"));
        owned.own(old);
        owned.own(fake("sampler"));
        owned.release(old);
        assertEquals(List.of("old"), closes);
        owned.own(fake("grown"));
        owned.close();
        assertEquals(List.of("old", "grown", "sampler", "pipeline"), closes);
    }

    @Test
    void releasingNothingDoesNothingAndOwningNothingFails() {
        owned.release(null);
        assertEquals(List.of(), closes);
        assertThrows(NullPointerException.class, () -> owned.own(null));
    }

    @Test
    void afterClosingItOwnsAgain() {
        owned.own(fake("first"));
        owned.close();
        owned.own(fake("again"));
        owned.close();
        assertEquals(List.of("first", "again"), closes);
    }
}
