package io.github.digitalsmile.tavern.tools.grabber.plan;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SizeVariantsTest {

    @Test
    void groupsByPathWithoutTheSizeSegmentLargestFirst() {
        var groups = SizeVariants.largestFirst(List.of(
                uri("/img/assets/low/number/power_01.png"),
                uri("/img/assets/max/number/power_01.png"),
                uri("/image/card/high/assets/border-gold.png"),
                uri("/img/assets/medium/number/power_01.png"),
                uri("/image/card/uber/assets/border-gold.png"),
                uri("/ss/font/gnum.ttf"),
                uri("/img/assets/high/number/power_02.png")));

        assertEquals(List.of(
                List.of(uri("/img/assets/max/number/power_01.png"), uri("/img/assets/medium/number/power_01.png"),
                        uri("/img/assets/low/number/power_01.png")),
                List.of(uri("/image/card/uber/assets/border-gold.png"), uri("/image/card/high/assets/border-gold.png")),
                List.of(uri("/ss/font/gnum.ttf")),
                List.of(uri("/img/assets/high/number/power_02.png"))), groups);
    }

    @Test
    void ranksFollowTheSizeOrder() {
        assertEquals(-1, SizeVariants.rank(uri("/ss/font/gnum.ttf")));
        assertEquals(0, SizeVariants.rank(uri("/image/cards/assets/card/art/low/1.jpg")));
        assertEquals(3, SizeVariants.rank(uri("/image/cards/assets/card/art/max/1.jpg")));
    }

    @Test
    void sizeWordsElsewhereInTheFileNameDoNotCount() {
        var groups = SizeVariants.largestFirst(List.of(uri("/img/icons/max-low.png"), uri("/img/icons/high_res.png")));

        assertEquals(2, groups.size());
    }

    private static URI uri(String path) {
        return URI.create("https://cards.example" + path);
    }
}
