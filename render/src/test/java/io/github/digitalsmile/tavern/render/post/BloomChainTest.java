package io.github.digitalsmile.tavern.render.post;

import dev.goldberry.render.model.PhysicalSize;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BloomChainTest {

    @Test
    void fiveLevelsEachHalfTheOneBefore() {
        assertEquals(List.of(new PhysicalSize(960, 540), new PhysicalSize(480, 270), new PhysicalSize(240, 135),
                new PhysicalSize(120, 67), new PhysicalSize(60, 33)), BloomChain.levels(new PhysicalSize(1920, 1080)));
    }

    @Test
    void aTinySceneBottomsOutAtOnePixel() {
        var levels = BloomChain.levels(new PhysicalSize(10, 3));
        assertEquals(BloomChain.LEVELS, levels.size());
        assertEquals(new PhysicalSize(5, 1), levels.get(0));
        assertEquals(new PhysicalSize(1, 1), levels.getLast());
    }
}
