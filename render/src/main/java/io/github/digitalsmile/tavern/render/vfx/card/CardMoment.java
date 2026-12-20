package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.render.vfx.EffectClass;

import java.util.Locale;
import java.util.Optional;

/// The moments of a card's abilities that can carry an effect entry of their own (ADR 0070; design
/// system 6.5: "one entry per ability moment: deploy, order, deathwish, passive tick, leader").
public enum CardMoment {
    /// The card is played: a unit lands ([EffectClass#DEPLOY]), a special resolves
    /// ([EffectClass#CAST]).
    DEPLOY,
    /// A unit's Order is used.
    ORDER,
    /// The unit's Deathwish fires.
    DEATHWISH,
    /// A passive ability acts on its own: at the end or start of a turn, or when a Timer runs out.
    TICK,
    /// A leader's ability is used.
    LEADER;

    /// The moment a cue of `kind` is, if it is one: the classes the presenter plays for a card's
    /// own abilities.
    public static Optional<CardMoment> of(EffectClass kind) {
        return Optional.ofNullable(switch (kind) {
            case DEPLOY, CAST -> DEPLOY;
            case ORDER -> ORDER;
            case DEATHWISH -> DEATHWISH;
            case TICK -> TICK;
            case LEADER -> LEADER;
            default -> null;
        });
    }

    /// `deploy`, `order`, …: the key in an entry's file.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// The moment of key `text`.
    ///
    /// @throws IllegalArgumentException for another word
    public static CardMoment parse(String text) {
        for (var moment : values()) {
            if (moment.key().equals(text)) {
                return moment;
            }
        }
        throw new IllegalArgumentException("no moment '" + text + "'");
    }
}
