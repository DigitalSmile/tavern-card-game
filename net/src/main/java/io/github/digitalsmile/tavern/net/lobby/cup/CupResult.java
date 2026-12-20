package io.github.digitalsmile.tavern.net.lobby.cup;

import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// How a multiplayer Cup ended, on its host (ADR 0202).
///
/// @param cup        the Cup, over
/// @param people     every Series a person played, as it ended, in the order they ended
/// @param characters every Series two Characters played headless, with its replays
/// @param table      the final table
/// @param failures   the Series between Characters that broke and went to the higher seed (none should,
///                   ADR 0207)
/// @param holdings   in a `run`, what everyone holds once the Pot is paid out (ADR 0231)
/// @param payout     in a `run` with Stakes, the Pot's cards as they were paid out
public record CupResult(Cup cup, Map<Fixture, SeriesResult> people, Map<Fixture, PlayedSeries> characters,
                        List<CupRow> table, List<String> failures, Optional<Holdings> holdings,
                        List<Transfer> payout) {

    public CupResult {
        Objects.requireNonNull(cup, "cup");
        people = Collections.unmodifiableMap(new LinkedHashMap<>(people));
        characters = Collections.unmodifiableMap(new LinkedHashMap<>(characters));
        table = List.copyOf(table);
        failures = List.copyOf(failures);
        Objects.requireNonNull(holdings, "holdings");
        payout = List.copyOf(payout);
    }
}
