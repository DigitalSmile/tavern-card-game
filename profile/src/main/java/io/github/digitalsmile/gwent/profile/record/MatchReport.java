package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.dossier.MatchRead;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Objects;

/// A finished Match against a Character, to be booked ([Booking]).
///
/// @param mode          the Mode it was played in
/// @param opponent      the Character
/// @param faction       the faction of the player's deck
/// @param read          the Match from the player's side
/// @param difficulty    the difficulty it was played at
/// @param declinedStake whether an entrant declined the Stake (Modern Runs only)
public record MatchReport(Mode mode, CharacterProfile opponent, Faction faction, MatchRead read, Difficulty difficulty,
                          boolean declinedStake) {

    public MatchReport {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(difficulty, "difficulty");
    }

    /// A Classic Match at Normal difficulty.
    public static MatchReport classic(CharacterProfile opponent, Faction faction, MatchRead read) {
        return new MatchReport(Mode.CLASSIC, opponent, faction, read, Difficulty.NORMAL, false);
    }
}
