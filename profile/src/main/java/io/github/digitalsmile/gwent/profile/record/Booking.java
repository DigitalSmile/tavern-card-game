package io.github.digitalsmile.gwent.profile.record;

import java.util.Objects;

/// Books a finished Match against a Character into the Record (game-flow 4.1, 2.4; ADR 0100): its
/// Score on the Mode's ladders, the Rating moved against the Character, and the Character's Dossier
/// grown by what the Match showed of the player, under the keys it remembers. Free play books
/// nothing and never comes here.
public final class Booking {

    private Booking() {
    }

    /// What one booking did.
    ///
    /// @param record the Record after it
    /// @param score  the Match's Score
    /// @param before the Mode's Rating before
    /// @param after  the Mode's Rating after
    public record Booked(Record record, Score score, Rating before, Rating after) {

        public Booked {
            Objects.requireNonNull(record, "record");
            Objects.requireNonNull(score, "score");
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
        }
    }

    /// `report` booked into `record`.
    public static Booked book(Record record, MatchReport report) {
        var opponent = report.opponent();
        var read = report.read();
        var result = Result.of(read);
        var score = new Score(opponent.tier(), result, report.difficulty(), report.declinedStake(), read.margin());
        var before = record.ladders().rating(report.mode());
        var after = before.after(opponent.tier().placeholderElo(), result);
        var next = record.withLadders(record.ladders().book(report.mode(), report.faction(), score.points(),
                result.won(), after));
        if (!opponent.memory().isEmpty()) {
            next = next.withDossier(opponent.id(), next.dossier(opponent.id()).record(read.observation(),
                    opponent.memory()));
        }
        return new Booked(next, score, before, after);
    }
}
