package io.github.digitalsmile.tavern.tournament.stake;

import java.util.Arrays;
import java.util.Optional;

/// A Stake band (game-flow glossary): the provisions a Stake must fall in. Cards under 4 provisions are in
/// none (ADR 0185).
public enum Band {
    I(4, 5),
    II(6, 8),
    III(9, 11),
    IV(12, Integer.MAX_VALUE);

    private final int low;
    private final int high;

    Band(int low, int high) {
        this.low = low;
        this.high = high;
    }

    /// The band of a card of `provision`; none under 4.
    public static Optional<Band> of(int provision) {
        return Arrays.stream(values()).filter(band -> provision >= band.low && provision <= band.high).findFirst();
    }

    /// The band below, whose two cards may stand in for one of this (trade up); none below I.
    public Optional<Band> below() {
        return ordinal() == 0 ? Optional.empty() : Optional.of(values()[ordinal() - 1]);
    }

    /// The band of the word `I` to `IV`.
    ///
    /// @throws IllegalArgumentException for another word
    public static Band parse(String word) {
        return valueOf(word);
    }

    public int low() {
        return low;
    }

    public int high() {
        return high;
    }
}
