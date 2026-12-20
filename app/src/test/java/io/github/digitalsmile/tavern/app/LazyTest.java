package io.github.digitalsmile.tavern.app;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A [Lazy] value is made at the first ask, once, however many threads ask at once.
class LazyTest {

    @Test
    void theValueIsMadeAtTheFirstAskAndKept() {
        var made = new AtomicInteger();
        var lazy = Lazy.of(() -> "value " + made.incrementAndGet());
        assertFalse(lazy.made());
        assertEquals(0, made.get(), "nothing made before it is asked for");
        assertEquals("value 1", lazy.get());
        assertSame(lazy.get(), lazy.get());
        assertTrue(lazy.made());
        assertEquals(1, made.get());
    }

    @Test
    void threadsAskingAtOnceGetTheOneValue() throws Exception {
        var made = new AtomicInteger();
        var go = new CountDownLatch(1);
        var lazy = Lazy.of(() -> {
            made.incrementAndGet();
            return new Object();
        });
        try (var threads = Executors.newFixedThreadPool(8)) {
            var answers = new ArrayList<Future<Object>>();
            for (int i = 0; i < 8; i++) {
                answers.add(threads.submit(() -> {
                    go.await();
                    return lazy.get();
                }));
            }
            go.countDown();
            for (var answer : answers) {
                assertSame(lazy.get(), answer.get());
            }
        }
        assertEquals(1, made.get(), "made once");
    }

    @Test
    void aMadeNullIsRefusedAndAskedAgain() {
        var asked = new AtomicInteger();
        var lazy = Lazy.<String>of(() -> {
            asked.incrementAndGet();
            return null;
        });
        assertThrows(NullPointerException.class, lazy::get);
        assertThrows(NullPointerException.class, lazy::get);
        assertFalse(lazy.made());
        assertEquals(2, asked.get(), "nothing kept");
    }
}
