package io.github.digitalsmile.tavern.host.fixture;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventuallyTest {

    @Test
    void itWaitsForAnotherThreadsAnswer() {
        var count = new AtomicInteger();
        Thread.ofVirtual().start(() -> {
            for (int i = 0; i < 3; i++) {
                count.incrementAndGet();
            }
        });

        Eventually.until(() -> count.get() == 3, "three counts");
        assertEquals("three", Eventually.value(() -> count.get() == 3 ? Optional.of("three") : Optional.empty(),
                "the word"));
    }
}
