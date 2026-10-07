package io.github.digitalsmile.gwent.render.video;

import java.util.Arrays;
import java.util.Collection;

/// Which video is in which slot of [VideoSlots], and how far each has faded in (ADR 0072): the GPU-free
/// half of the slots. A video keeps its slot while it is given pictures. A new one takes a free slot,
/// else the slot of the video that has been fading out longest; with none, it waits. A video that is
/// no longer given pictures fades out over [#FADE_OUT] on its last picture and then frees its slot; one
/// that comes back while fading fades in again from where it was. Both fades are eased (ADR 0079).
public final class SlotTable {

    /// Seconds a video takes to fade in over its still.
    public static final double FADE = 0.35;
    /// Seconds a video takes to fade out to its still once it stops (ADR 0079): a little longer than
    /// the fade in, eased, so a card the pointer leaves settles rather than snaps.
    public static final double FADE_OUT = 0.5;
    /// A slot without a video.
    public static final int NONE = -1;

    private final long[] keys;
    /// When each slot's video began fading in, shifted back by what it had faded in already.
    private final double[] since;
    /// When each slot's video stopped being given pictures; NaN while it is.
    private final double[] until;
    /// How far each slot's video had faded in when it stopped.
    private final double[] level;

    public SlotTable(int slots) {
        if (slots < 0) {
            throw new IllegalArgumentException(slots + " slots");
        }
        keys = new long[slots];
        since = new double[slots];
        until = new double[slots];
        level = new double[slots];
        Arrays.fill(until, Double.NaN);
    }

    /// How many slots there are.
    public int size() {
        return keys.length;
    }

    /// Starts a frame at `now`: the videos of `live` are given pictures, the others not.
    public void update(Collection<Long> live, double now) {
        for (int slot = 0; slot < keys.length; slot++) {
            long key = keys[slot];
            if (key == 0) {
                continue;
            }
            if (live.contains(key)) {
                if (!Double.isNaN(until[slot])) {
                    since[slot] = now - FADE * uneased(amount(slot, now));
                    until[slot] = Double.NaN;
                }
            } else if (Double.isNaN(until[slot])) {
                level[slot] = fadeIn(slot, now);
                until[slot] = now;
            } else if (now - until[slot] >= FADE_OUT) {
                keys[slot] = 0;
                until[slot] = Double.NaN;
            }
        }
        for (long key : live) {
            if (key == 0 || slotOf(key) != NONE) {
                continue;
            }
            int slot = vacancy();
            if (slot == NONE) {
                continue;
            }
            keys[slot] = key;
            since[slot] = now;
            until[slot] = Double.NaN;
        }
    }

    /// The slot of `key`, or [#NONE].
    public int slotOf(long key) {
        if (key == 0) {
            return NONE;
        }
        for (int slot = 0; slot < keys.length; slot++) {
            if (keys[slot] == key) {
                return slot;
            }
        }
        return NONE;
    }

    /// The video in `slot`, 0 for none.
    public long keyOf(int slot) {
        return keys[slot];
    }

    /// How much of `key`'s video shows over its still at `now`, 0..1; 0 without a slot.
    public float amount(long key, double now) {
        int slot = slotOf(key);
        return slot == NONE ? 0 : amount(slot, now);
    }

    private float amount(int slot, double now) {
        double shown = Double.isNaN(until[slot]) ? ease(fadeIn(slot, now))
                : ease(level[slot]) * (1 - ease(Math.clamp((now - until[slot]) / FADE_OUT, 0, 1)));
        return (float) Math.clamp(shown, 0, 1);
    }

    /// Smoothstep: slow out of rest, slow into it.
    static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    /// The `t` [#ease] takes to `y`, 0..1.
    static double uneased(double y) {
        return 0.5 - Math.sin(Math.asin(1 - 2 * Math.clamp(y, 0, 1)) / 3);
    }

    private double fadeIn(int slot, double now) {
        return Math.clamp((now - since[slot]) / FADE, 0, 1);
    }

    /// A free slot, else the one fading out longest, else [#NONE].
    private int vacancy() {
        int fading = NONE;
        for (int slot = 0; slot < keys.length; slot++) {
            if (keys[slot] == 0) {
                return slot;
            }
            if (!Double.isNaN(until[slot]) && (fading == NONE || until[slot] < until[fading])) {
                fading = slot;
            }
        }
        return fading;
    }
}
