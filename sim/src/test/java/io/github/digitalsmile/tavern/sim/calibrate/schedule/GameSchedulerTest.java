package io.github.digitalsmile.tavern.sim.calibrate.schedule;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSchedulerTest {

    @Test
    void theDearestGamesComeFirstAndEqualOnesInIndexOrder() {
        assertArrayEquals(new int[]{2, 0, 3, 1}, GameScheduler.order(new double[]{5, 1, 9, 5}));
        assertArrayEquals(new int[0], GameScheduler.order(new double[0]));
    }

    @Test
    void oneThreadRunsTheJobsInThatOrder() {
        var ran = new ArrayList<Integer>();
        new GameScheduler(1).run(new double[]{1, 3, 2}, index -> ran.add(index));
        assertEquals(List.of(1, 2, 0), ran);
    }

    @Test
    void eachResultLandsAtItsIndexWhateverTheThreads() {
        double[] costs = IntStream.range(0, 200).mapToDouble(index -> index % 7).toArray();
        var expected = IntStream.range(0, 200).mapToObj(index -> "game " + index).toList();
        for (int threads : new int[]{1, 3, 16}) {
            assertEquals(expected, new GameScheduler(threads).run(costs, index -> "game " + index), threads + " threads");
        }
    }

    @Test
    void everyJobRunsOnceOnUpToItsThreads() {
        var runs = new AtomicInteger();
        var names = Collections.synchronizedSet(new HashSet<String>());
        new GameScheduler(4).run(new double[1_000], index -> {
            runs.incrementAndGet();
            names.add(Thread.currentThread().getName());
            return index;
        });
        assertEquals(1_000, runs.get());
        assertTrue(names.size() <= 4, names.toString());
        assertTrue(names.stream().allMatch(name -> name.startsWith("calibration-")), names.toString());
    }

    @Test
    void aFailingJobStopsTheRunAndIsThrown() {
        var started = new AtomicInteger();
        var thrown = assertThrows(IllegalStateException.class, () -> new GameScheduler(1).run(new double[10], index -> {
            started.incrementAndGet();
            if (index == 2) {
                throw new IllegalStateException("game 2 broke");
            }
            return index;
        }));
        assertEquals("game 2 broke", thrown.getMessage());
        assertEquals(3, started.get(), "the jobs after it are dropped");
    }

    @Test
    void noJobsNoResultsAndAThreadIsNeeded() {
        assertEquals(List.of(), new GameScheduler(4).run(new double[0], index -> index));
        assertThrows(IllegalArgumentException.class, () -> new GameScheduler(0));
        assertEquals(Runtime.getRuntime().availableProcessors(), GameScheduler.standard().threads());
    }
}
