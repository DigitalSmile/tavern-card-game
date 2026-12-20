package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.rating.Elo;

/// The player's single-player Elo in one Mode (game-flow glossary, 4.1). It starts at 900 and moves
/// by the Elo rule after every Match against a calibrated Character, against the Elo the calibration
/// measured for it (ADR 0165); a Character it has not measured stands for its Tier's
/// [StrengthTier#placeholderElo()] (ADR 0100).
///
/// @param elo the rating
public record Rating(int elo) {

    /// Where everyone begins: the middle of T1's band.
    public static final Rating START = new Rating(900);
    /// How far one Match moves it at most.
    public static final int K = 32;

    /// The rating after `result` against an opponent rated `opponentElo`.
    public Rating after(int opponentElo, Result result) {
        double expected = Elo.expected(elo, opponentElo);
        return new Rating((int) Math.round(elo + K * (result.elo() - expected)));
    }

    /// The rating band: the Tier whose band contains it, or the one below.
    public StrengthTier band() {
        return StrengthTier.ofRating(elo);
    }
}
