package io.github.digitalsmile.tavern.sim.batch;

import java.util.List;

/// Aggregate of a batch run.
///
/// @param matches         matches played
/// @param player0Wins     matches won by player 0
/// @param player1Wins     matches won by player 1
/// @param draws           drawn matches
/// @param totalActions    actions applied over all matches
/// @param maxActions      most actions in one match
/// @param totalRounds     rounds played over all matches
/// @param failureCount    matches with a failure
/// @param failures        descriptions of the first failures (at most [BatchRunner#MAX_REPORTED_FAILURES])
/// @param elapsedMillis   wall time of the batch
public record BatchSummary(
        int matches,
        int player0Wins,
        int player1Wins,
        int draws,
        long totalActions,
        int maxActions,
        long totalRounds,
        int failureCount,
        List<String> failures,
        long elapsedMillis) {

    public BatchSummary {
        failures = List.copyOf(failures);
    }

    /// Whether every match finished without a failure.
    public boolean ok() {
        return failureCount == 0;
    }

    /// Multi-line human-readable summary.
    public String format() {
        var text = new StringBuilder();
        text.append("matches        ").append(matches).append('\n');
        text.append("player 0 wins  ").append(player0Wins).append('\n');
        text.append("player 1 wins  ").append(player1Wins).append('\n');
        text.append("draws          ").append(draws).append('\n');
        text.append("actions        ").append(totalActions)
                .append(String.format(" (avg %.1f, max %d)", matches == 0 ? 0.0 : (double) totalActions / matches,
                        maxActions))
                .append('\n');
        text.append("rounds         ").append(totalRounds)
                .append(String.format(" (avg %.2f)", matches == 0 ? 0.0 : (double) totalRounds / matches))
                .append('\n');
        text.append("failures       ").append(failureCount).append('\n');
        for (var failure : failures) {
            text.append("  ").append(failure).append('\n');
        }
        text.append("time           ").append(elapsedMillis).append(" ms\n");
        text.append(ok() ? "OK" : "FAILED");
        return text.toString();
    }
}
