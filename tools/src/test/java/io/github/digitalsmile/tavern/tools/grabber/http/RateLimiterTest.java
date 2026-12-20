package io.github.digitalsmile.tavern.tools.grabber.http;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimiterTest {

    @Test
    void spacesBackToBackCallsByTheInterval() throws InterruptedException {
        var clock = new AtomicLong(1_000);
        var sleeps = new ArrayList<Long>();
        var limiter = new RateLimiter(Duration.ofNanos(100), clock::get, sleeps::add);

        limiter.acquire();
        limiter.acquire();
        limiter.acquire();

        assertEquals(List.of(100L, 200L), sleeps);
    }

    @Test
    void idleTimeIsNotBanked() throws InterruptedException {
        var clock = new AtomicLong(0);
        var sleeps = new ArrayList<Long>();
        var limiter = new RateLimiter(Duration.ofNanos(100), clock::get, sleeps::add);

        limiter.acquire();
        clock.set(10_000);
        limiter.acquire();
        limiter.acquire();

        assertEquals(List.of(100L), sleeps);
    }

    @Test
    void zeroIntervalNeverSleeps() throws InterruptedException {
        var sleeps = new ArrayList<Long>();
        var limiter = new RateLimiter(Duration.ZERO, () -> 0L, sleeps::add);

        limiter.acquire();
        limiter.acquire();

        assertEquals(List.of(), sleeps);
    }
}
