package io.github.digitalsmile.tavern.app.settings;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/// The player's volumes, 0 to 100 each, and whether the game falls silent when its window loses the
/// focus (game-flow 7.2). Kept for the cue player to come: the game has no sound yet (ADR 0097).
///
/// @param levels        every bus's volume
/// @param muteUnfocused whether the game is silent while another window has the focus
public record AudioLevels(Map<AudioBus, Integer> levels, boolean muteUnfocused) {

    /// The highest volume.
    public static final int MAX = 100;
    /// What one press of − or + changes.
    public static final int STEP = 10;
    /// Everything at 80 but the music at 60, silent when unfocused.
    public static final AudioLevels DEFAULT = new AudioLevels(Map.of(AudioBus.MASTER, 80, AudioBus.MUSIC, 60,
            AudioBus.EFFECTS, 80, AudioBus.VOICE, 80), true);

    public AudioLevels {
        Objects.requireNonNull(levels, "levels");
        var copy = new EnumMap<AudioBus, Integer>(AudioBus.class);
        for (var bus : AudioBus.values()) {
            var level = levels.get(bus);
            if (level == null || level < 0 || level > MAX) {
                throw new IllegalArgumentException(bus + " at " + level + "; 0 to " + MAX);
            }
            copy.put(bus, level);
        }
        levels = Map.copyOf(copy);
    }

    public int level(AudioBus bus) {
        return levels.get(bus);
    }

    /// These levels with `bus` at `level`, kept within 0 and [#MAX].
    public AudioLevels with(AudioBus bus, int level) {
        var copy = new EnumMap<>(levels);
        copy.put(bus, Math.clamp(level, 0, MAX));
        return new AudioLevels(copy, muteUnfocused);
    }

    /// These levels with `bus` moved `steps` presses of [#STEP].
    public AudioLevels step(AudioBus bus, int steps) {
        return with(bus, level(bus) + steps * STEP);
    }

    public AudioLevels withMuteUnfocused(boolean mute) {
        return new AudioLevels(levels, mute);
    }
}
