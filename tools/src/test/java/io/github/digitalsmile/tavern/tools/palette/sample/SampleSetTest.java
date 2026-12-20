package io.github.digitalsmile.tavern.tools.palette.sample;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SampleSetTest {

    @Test
    void parsesAndGroupsByToken() {
        var set = SampleSet.parse(JsonReader.parse("""
                {"schema": 1, "samples": [
                  {"token": "gold-300", "image": "a.png", "regions": [[1, 2, 3, 4], [5, 6, 7, 8]], "note": "score"},
                  {"token": "ink-900", "image": "a.png", "regions": [[0, 0, 10, 10]]},
                  {"token": "gold-300", "image": "b.png", "regions": [[9, 9, 2, 2]]}
                ]}""").asObject());
        assertEquals(List.of("gold-300", "ink-900"), List.copyOf(set.byToken().keySet()));
        var gold = set.byToken().get("gold-300");
        assertEquals(2, gold.size());
        assertEquals(List.of(new Rect(1, 2, 3, 4), new Rect(5, 6, 7, 8)), gold.getFirst().regions());
        assertEquals("score", gold.getFirst().note());
        assertEquals("", set.byToken().get("ink-900").getFirst().note());
        assertEquals("a.png 1,2,3,4; 5,6,7,8", gold.getFirst().describe());
    }

    @Test
    void regionsHaveFourNumbers() {
        assertEquals(new Rect(10, 20, 3, 4), SampleSet.rect("10, 20,3,4"));
        assertThrows(IllegalArgumentException.class, () -> SampleSet.rect("1,2,3"));
        assertThrows(IllegalArgumentException.class, () -> SampleSet.rect("1,2,three,4"));
        assertThrows(IllegalArgumentException.class, () -> SampleSet.parse(JsonReader.parse(
                "{\"schema\": 2, \"samples\": []}").asObject()));
        assertThrows(IllegalArgumentException.class, () -> new SampleSpec("x", "a.png", List.of(), ""));
    }
}
