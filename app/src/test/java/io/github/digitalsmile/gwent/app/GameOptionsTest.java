package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.settings.AnimationSpeed;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.roster.character.Roster;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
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
        assertEquals(OptionalDouble.empty(), options.speed(), "the stored speed");
        assertEquals(1, options.speed(Settings.DEFAULT));
        assertFalse(options.autoplay());
        assertEquals(Optional.empty(), options.language(), "the stored language");
        assertEquals(Optional.empty(), options.cards(), "the stored card style");
        assertEquals(Optional.empty(), options.premium(), "the stored premium policy");
        assertEquals(Optional.empty(), options.quality(), "the stored tier");
        assertEquals(Quality.standard(), options.quality(Settings.DEFAULT), "Medium: 4x MSAA, bloom");
        var high = Quality.parse("high");
        assertEquals(high, options.quality(Settings.DEFAULT.withQuality(high.tier())));
        assertEquals(2, options.speed(Settings.DEFAULT.withSpeed(AnimationSpeed.FASTEST)));
    }

    @Test
    void everyOptionParses() {
        var options = GameOptions.parse("--spike", "--seed=42", "--ai=random", "--ai-pace=50", "--speed=1.5", "--autoplay",
                "--lang=ru", "--cards=simple", "--premium=focused", "--msaa=1", "--frames=400", "--capture=board.png",
                "--think=0.05");
        assertTrue(options.spike());
        assertEquals(OptionalLong.of(42), options.seed());
        assertEquals(Tier.RANDOM, options.tier());
        assertEquals(Duration.ofMillis(50), options.aiPace());
        assertEquals(1.5, options.speed(Settings.DEFAULT.withSpeed(AnimationSpeed.FASTEST)), "over the stored one");
        assertTrue(options.autoplay(), "and Goldberry's --frames and --capture are left to its launcher");
        assertEquals(Optional.of(Language.RUSSIAN), options.language());
        assertEquals(Optional.of(CardStyle.SIMPLE), options.cards());
        assertEquals(Optional.of(PremiumPolicy.FOCUSED), options.premium());
        assertEquals(1, options.quality(Settings.DEFAULT.withQuality(Quality.parse("high").tier())).samples(),
                "over the tier's");
        assertEquals(0.05, options.think());
        assertEquals(1, GameOptions.parse().think(), "the Characters think in full by default");
        assertEquals(Tier.SEARCH, GameOptions.parse("--ai=2").tier());
    }

    @Test
    void aCharacterPlaysTheGamesOwnOpponentInsteadOfTheTier() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(Opponent.of(Tier.LOOKAHEAD), GameOptions.parse().opponent());
        assertEquals(Optional.empty(), GameOptions.parse().character());
        assertEquals(Opponent.of(Tier.RANDOM), GameOptions.parse("--ai=random").opponent());
        var options = GameOptions.parse("--ai=random", "--character=zyvik");
        assertEquals(Optional.of(zyvik), options.character());
        assertEquals(Opponent.of(zyvik), options.opponent());
        var thrown = assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--character=geralt"));
        assertEquals("no Character geralt in the roster", thrown.getMessage());
    }

    @Test
    void theQualityTierSetsTheFeaturesAndMsaaOverridesItsSamples() {
        var low = GameOptions.parse("--quality=low").quality(Settings.DEFAULT.withQuality(Quality.parse("high").tier()));
        assertEquals(1, low.samples());
        assertFalse(low.bloom());
        var high = GameOptions.parse("--msaa=8", "--quality=high").quality(Settings.DEFAULT);
        assertEquals(8, high.samples(), "--msaa wins whatever the order");
        assertEquals(4096, high.shadowSize());
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--seed=x"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--ai=3"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--think=0"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--think=lots"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--ai-pace=-1"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--speed=3"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--speed=fast"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--lang=de"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--cards=fancy"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--premium=some"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--msaa=3"));
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--quality=ultra"));
    }

    @Test
    void theLabRunsOnItsCardWithItsEntries() {
        assertEquals(Optional.empty(), GameOptions.parse().lab(), "a match by default");
        var lab = GameOptions.parse("--lab").lab().orElseThrow();
        assertEquals(OptionalInt.empty(), lab.card());
        assertEquals(Optional.empty(), lab.entries());
        var chosen = GameOptions.parse("--lab-card=122101", "--lab-entries=/tmp/entries").lab().orElseThrow();
        assertEquals(OptionalInt.of(122101), chosen.card(), "the card alone implies the lab");
        assertEquals(Optional.of(Path.of("/tmp/entries")), chosen.entries());
        assertThrows(IllegalArgumentException.class, () -> GameOptions.parse("--lab-card=x"));
    }

    @Test
    void theGameIsFullscreenUnlessWindowedOrCaptured() {
        assertFalse(GameOptions.parse().windowed(), "fullscreen by default");
        assertTrue(GameOptions.parse("--windowed").windowed());
        assertTrue(GameOptions.parse("--frames=300").windowed(), "a capture keeps its window size");
        assertTrue(GameOptions.parse("--capture=/tmp/a.png").windowed());
        assertTrue(GameOptions.parse("--size=1280x720").windowed());
    }
}
