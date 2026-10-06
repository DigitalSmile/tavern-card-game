package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameOptionsTest {

    @Test
    void defaultsAreATierOneMatch() {
        var options = GameOptions.parse("--frames=600");
        assertFalse(options.spike());
        assertEquals(OptionalLong.empty(), options.seed());
        assertEquals(Tier.LOOKAHEAD, options.tier());
        assertEquals(Duration.ZERO, options.aiPace(), "the timeline shows the AI's moves");
        assertEquals(1, options.speed());
        assertFalse(options.autoplay());
        assertEquals(Optional.empty(), options.capture());
    }

    @Test
    void everyOptionParses() {
        var options = GameOptions.parse("--spike", "--seed=42", "--ai=random", "--ai-pace=50", "--speed=1.5", "--autoplay",
                "--capture=board.png", "--capture-frame=300");
        assertTrue(options.spike());
        assertEquals(OptionalLong.of(42), options.seed());
        assertEquals(Tier.RANDOM, options.tier());
        assertEquals(Duration.ofMillis(50), options.aiPace());
        assertEquals(1.5, options.speed());
        assertTrue(options.autoplay());
        assertEquals(Optional.of(Path.of("board.png")), options.capture());
        assertEquals(300, options.captureFrame());
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--seed=x"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--ai=2"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--ai-pace=-1"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--capture-frame=0"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--speed=3"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--speed=fast"));
    }
}
