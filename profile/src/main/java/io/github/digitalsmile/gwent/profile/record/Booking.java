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

    /// `report` booked into `record`: a Random game's Match, its Score on the ladders at once.
    public static Booked book(Record record, MatchReport report) {
        var rated = rate(record, report);
        var won = Result.of(report.read()).won();
        var ladders = rated.record().ladders().book(report.mode(), report.faction(), rated.score().points(), won,
                rated.after());
        return new Booked(rated.record().withLadders(ladders), rated.score(), rated.before(), rated.after());
    }

    /// `report` rated into `record`: a Tournament Run's Match (ADR 0168), whose Score the Run keeps until it
    /// ends ([Ladders#bookRun]). The Rating moves and the Character's Dossier grows at once, as after
    /// every Match against a calibrated Character (game-flow 4.1).
    public static Booked rate(Record record, MatchReport report) {
        var opponent = report.opponent();
        var read = report.read();
        var result = Result.of(read);
        var score = new Score(opponent.tier(), result, report.difficulty(), report.declinedStake(), read.margin());
        var before = record.ladders().rating(report.mode());
        var after = before.after(report.opponentElo(), result);
        var ratings = record.ladders().withRating(report.mode(), after);
        var next = record.withLadders(ratings);
        if (!opponent.memory().isEmpty()) {
            next = next.withDossier(opponent.id(), next.dossier(opponent.id()).record(read.observation(),
                    opponent.memory()));
        }
        return new Booked(next, score, before, after);
    }

    /// `run` ended in `record` (game-flow 4.1, ADR 0168 and 0173): its Matches and Cup bonuses on the ladders
    /// of its Mode, and the Run among the finished ones.
    public static Record end(Record record, FinishedRun run) {
        return record.withLadders(record.ladders().bookRun(run.mode(), run.matches(), run.bonus())).withRun(run);
    }
}
