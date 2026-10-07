package io.github.digitalsmile.gwent.app.premium;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreamPoolTest {

    private final List<FakeDecoder> made = new ArrayList<>();
    private final StreamPool pool = new StreamPool(() -> {
        var decoder = new FakeDecoder();
        made.add(decoder);
        return decoder;
    }, Pictures::image, 2);

    @Test
    void aVideoShowsOnceItsFirstPictureIsDecodedAndKeepsItsImageWhileThePictureStays() {
        assertEquals(Map.of(), pool.play(Map.of(1L, Path.of("a.webm"))), "nothing decoded yet");
        made.getFirst().decode();

        var first = pool.play(Map.of(1L, Path.of("a.webm"))).get(1L);
        assertSame(first, pool.play(Map.of(1L, Path.of("a.webm"))).get(1L), "the same picture, the same image");
        made.getFirst().decode();
        assertNotSame(first, pool.play(Map.of(1L, Path.of("a.webm"))).get(1L), "a new picture, a new image");
        assertEquals(List.of(Path.of("a.webm")), made.getFirst().opened, "opened once");
    }

    @Test
    void atMostTheCapPlayAndAStoppedDecoderIsParkedForTheNext() {
        var wanted = new LinkedHashMap<Long, Path>();
        wanted.put(1L, Path.of("a.webm"));
        wanted.put(2L, Path.of("b.webm"));
        wanted.put(3L, Path.of("c.webm"));
        pool.play(wanted);
        assertEquals(2, pool.playing(), "the cap");
        assertEquals(2, pool.opened());

        pool.play(Map.of(3L, Path.of("c.webm")));
        assertEquals(1, pool.playing());
        assertEquals(2, pool.opened(), "a parked decoder plays the new video");
        assertTrue(made.stream().anyMatch(decoder -> decoder.opened.contains(Path.of("c.webm"))));
        assertTrue(made.stream().anyMatch(decoder -> decoder.paused), "the other one waits");
    }

    @Test
    void stoppingPausesEveryDecoderAndClosingClosesThem() {
        pool.play(Map.of(1L, Path.of("a.webm"), 2L, Path.of("b.webm")));
        pool.stop();
        assertEquals(0, pool.playing());
        assertTrue(made.stream().allMatch(decoder -> decoder.paused));
        assertFalse(made.stream().anyMatch(decoder -> decoder.closed));

        pool.close();
        assertTrue(made.stream().allMatch(decoder -> decoder.closed));
    }
}
