package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.rules.deck.DeckViolation;

import java.util.Objects;

/// Why a person's deck cannot be registered in a Modern Run's Cup (ADR 0183).
public sealed interface DeckProblem {

    /// The deck breaks the Cup's deck rules under the person's allowance.
    record Illegal(DeckViolation violation) implements DeckProblem {

        public Illegal {
            Objects.requireNonNull(violation, "violation");
        }
    }

    /// The deck holds more copies of `card` than the Collection: `wanted` against `held`.
    record NotOwned(int card, int wanted, int held) implements DeckProblem {
    }
}
