package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;

/// A finished Match against a Character, to be booked ([Booking]).
///
/// @param mode          the Mode it was played in
/// @param opponent      the Character
/// @param faction       the faction of the player's deck
/// @param read          the Match from the player's side
/// @param difficulty    the difficulty it was played at
/// @param declinedStake whether an entrant declined the Stake (Modern Runs only)
/// @param opponentElo   the Elo the Rating moves against: the Character's calibrated one (ADR 0165)
public record MatchReport(Mode mode, CharacterProfile opponent, Faction faction, MatchRead read, Difficulty difficulty,
                          boolean declinedStake, int opponentElo) {

    public MatchReport {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(difficulty, "difficulty");
    }

    /// A Match against `opponent` at the Elo the game's calibration gives it.
    public MatchReport(Mode mode, CharacterProfile opponent, Faction faction, MatchRead read, Difficulty difficulty,
                       boolean declinedStake) {
        this(mode, opponent, faction, read, difficulty, declinedStake, Calibration.standard().eloOf(opponent));
    }

    /// A Classic Match at Normal difficulty.
    public static MatchReport classic(CharacterProfile opponent, Faction faction, MatchRead read) {
        return new MatchReport(Mode.CLASSIC, opponent, faction, read, Difficulty.NORMAL, false);
    }
}
