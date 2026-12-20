package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;

import java.util.Comparator;
import java.util.Objects;

/// The decks' strengths as the calibration measured them (ADR 0107), for the Characters' Lineups, Bans and
/// deck choices (ADR 0166). A deck the calibration did not measure counts as the average deck.
///
/// @param calibration the decks' round-robin
public record DeckStrengths(Calibration calibration) {

    /// The average deck's strength.
    public static final int AVERAGE = 1500;

    public DeckStrengths {
        Objects.requireNonNull(calibration, "calibration");
    }

    /// The game's.
    public static DeckStrengths standard() {
        return new DeckStrengths(Calibration.standard());
    }

    /// The strength of `deck`.
    public int of(PredefinedDeck deck) {
        return calibration.deck(deck.id()).orElse(AVERAGE);
    }

    /// The stronger deck first.
    public Comparator<PredefinedDeck> strongestFirst() {
        return Comparator.comparingInt(this::of).reversed();
    }
}
