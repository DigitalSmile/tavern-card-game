package io.github.digitalsmile.gwent.render.motion;

import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/// The motion tokens (design system 1.3, ADR 0044) as the game reads them: `motion.json` in this
/// package's resources. Durations are milliseconds at speed ×1; [#seconds] divides by the speed
/// setting (×1, ×1.5, ×2), which scales every clip but not hover or drag.
///
/// @param instant hover response, button press
/// @param fast    highlights, fades
/// @param base    flips, pops, row reflow
/// @param move    card travel
/// @param slow    dissolve, round score compare
/// @param epic    leader ability, round banner
/// @param stagger between the cards of a deal or a multi-target effect
/// @param arrive  things coming to rest
/// @param leave   things departing
/// @param travel  travel
/// @param pop     number punch, badge appear
/// @param slam    landing on the board
/// @param springStiffness `spring-ui`: hover lift, hand reflow, drag follow
/// @param springDamping   `spring-ui`'s damping
/// @param speed   the speed setting; springs are not scaled by it (design system 1.3)
public record MotionTokens(int instant, int fast, int base, int move, int slow, int epic, int stagger,
                           Easing arrive, Easing leave, Easing travel, Easing pop, Easing slam,
                           double springStiffness, double springDamping, double speed) {

    public static final String RESOURCE = "motion.json";

    public MotionTokens {
        if (!(speed > 0)) {
            throw new IllegalArgumentException("speed must be above 0, not " + speed);
        }
    }

    /// `millis` at this speed, in seconds.
    public double seconds(int millis) {
        return millis / 1000.0 / speed;
    }

    public MotionTokens withSpeed(double value) {
        return new MotionTokens(instant, fast, base, move, slow, epic, stagger, arrive, leave, travel, pop, slam,
                springStiffness, springDamping, value);
    }

    /// The tokens the game ships with, at speed ×1.
    public static MotionTokens bundled() {
        try (InputStream in = MotionTokens.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("no bundled " + RESOURCE);
            }
            return parse(JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).asObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static MotionTokens parse(JsonObject root) {
        var duration = root.object("duration");
        var ease = root.object("ease");
        var spring = root.object("spring").object("ui");
        return new MotionTokens(duration.integer("instant"), duration.integer("fast"), duration.integer("base"),
                duration.integer("move"), duration.integer("slow"), duration.integer("epic"), duration.integer("stagger"),
                Easing.of(ease.string("arrive")), Easing.of(ease.string("leave")), Easing.of(ease.string("move")),
                Easing.of(ease.string("pop")), Easing.of(ease.string("slam")),
                ((JsonNumber) spring.get("stiffness")).doubleValue(), ((JsonNumber) spring.get("damping")).doubleValue(), 1);
    }
}
