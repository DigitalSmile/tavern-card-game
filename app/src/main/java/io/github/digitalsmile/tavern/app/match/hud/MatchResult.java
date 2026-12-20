package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;

import java.util.List;
import java.util.Objects;

/// The result screen's content (ADR 0046): the verdict as the banner says it, the line under it, and
/// every round's scores.
///
/// @param verdict      won, lost or drawn, from the viewer's seat
/// @param summary      `You win the match`, `The match is a draw`
/// @param rounds       the rounds played, in order
/// @param playerWins   rounds the viewer won
/// @param opponentWins rounds the other side won
/// @param notes        what the match booked, said under the rounds: Score and Rating (ADR 0101)
public record MatchResult(Verdict verdict, String summary, List<RoundScore> rounds, int playerWins, int opponentWins,
                          List<String> notes) {

    /// The match from the viewer's seat.
    public enum Verdict {
        VICTORY,
        DEFEAT,
        DRAW;

        /// The banner's word.
        public Msg title() {
            return switch (this) {
                case VICTORY -> MatchMsg.VICTORY;
                case DEFEAT -> MatchMsg.DEFEAT;
                case DRAW -> MatchMsg.DRAW;
            };
        }
    }

    /// One round's final scores.
    public record RoundScore(int round, int player, int opponent) {
    }

    public MatchResult {
        Objects.requireNonNull(verdict, "verdict");
        Objects.requireNonNull(summary, "summary");
        rounds = List.copyOf(rounds);
        notes = List.copyOf(notes);
    }

    /// A result with nothing booked.
    public MatchResult(Verdict verdict, String summary, List<RoundScore> rounds, int playerWins, int opponentWins) {
        this(verdict, summary, rounds, playerWins, opponentWins, List.of());
    }

    public MatchResult withNotes(List<String> value) {
        return new MatchResult(verdict, summary, rounds, playerWins, opponentWins, value);
    }
}
