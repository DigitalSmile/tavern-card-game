package io.github.digitalsmile.tavern.tournament.stake;

import java.util.Objects;

/// What a Series is played for (game-flow 4.3, Stake per Series; ADR 0185): both Stakes held until it ends,
/// or none, and why. The Series holds them: a Stake covers every Match of it, where a Match Host plays one.
public sealed interface Escrow {

    /// Whether an entrant declined, so the Series pays half Score (`F`).
    default boolean declined() {
        return this instanceof Unstaked(var why) && why == Why.DECLINED;
    }

    /// Why a Series is played without Stakes.
    enum Why {
        /// The Cup's Stakes are off.
        STAKES_OFF,
        /// The entrants share no band: full Score.
        NO_SHARED_BAND,
        /// An entrant declined: half Score.
        DECLINED
    }

    /// No Stakes.
    record Unstaked(Why why) implements Escrow {

        public Unstaked {
            Objects.requireNonNull(why, "why");
        }
    }

    /// Both Stakes held: `a` of entrant A, `b` of entrant B.
    record Held(Band band, Stake a, Stake b) implements Escrow {

        public Held {
            Objects.requireNonNull(band, "band");
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
        }
    }
}
