package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.tournament.series.Pair;

import java.util.ArrayList;

/// What scenario 4 must leave, however its lobby is hosted (ADR 0200, ADR 0201); each check throws an
/// [AssertionError] naming what is wrong.
public final class ScenarioFourChecks {

    private ScenarioFourChecks() {
    }

    public static void check(OpenOneOnOne.Played played) {
        // the host's Deck validator took both Lineups built from the full card pool
        expect(played.annsProblems().isEmpty(), "Ann's Lineup refused: " + played.annsProblems());
        expect(played.bobsProblems().isEmpty(), "Bob's Lineup refused: " + played.bobsProblems());
        // Bob came back to a View snapshot of the table as it stood, in Round 2
        var snapshot = played.bobBack().views.getFirst();
        expect(snapshot.sequence() >= played.lastSeen().sequence(), "an older View after coming back");
        expect(snapshot.snapshot().round() == 2, "Bob came back to round " + snapshot.snapshot().round());
        // each banned one deck
        var over = played.ann().series.getLast();
        expect(over.step() == SeriesStep.OVER, "the Series is not over: " + over.step());
        expect(over.banned().a().size() == 1 && over.banned().b().size() == 1, "Bans " + over.banned());
        // both received every replay and their Score with E
        var result = played.result();
        expect(result.winner().isPresent(), "no winner");
        expect(result.replays().equals(played.ann().replays), "Ann's replays");
        var bobs = new ArrayList<>(played.bob().replays);
        bobs.addAll(played.bobBack().replays);
        expect(result.replays().equals(bobs), "Bob's replays");
        expect(result.matches().size() == played.ann().scores.size(), "Ann's Scores");
        expect(result.matches().size() == played.bob().scores.size() + played.bobBack().scores.size(), "Bob's Scores");
        var first = played.ann().scores.getFirst();
        expect(first.ratingBefore() == OpenOneOnOne.ANNS_RATING, "Ann's rating " + first.ratingBefore());
        expect(first.factorPercent() > 100, "Ann, rated below Bob, plays for E " + first.factorPercent() + "%");
        // nobody forfeited; an open game has no Stake, Collection or Dossier to give
        expect(result.forfeits().equals(new Pair<>(0, 0)), "forfeits " + result.forfeits());
    }

    private static void expect(boolean holds, String what) {
        if (!holds) {
            throw new AssertionError(what);
        }
    }
}
