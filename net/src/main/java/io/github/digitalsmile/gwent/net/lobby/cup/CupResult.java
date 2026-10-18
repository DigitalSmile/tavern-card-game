package io.github.digitalsmile.gwent.net.lobby.cup;

import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/// How a multiplayer Cup ended, on its host (ADR 0202).
///
/// @param cup        the Cup, over
/// @param people     every Series a person played, as it ended, in the order they ended
/// @param characters every Series two Characters played headless, with its replays
/// @param table      the final table
/// @param failures   the Series between Characters that broke and went to the higher seed (none should,
///                   ADR 0207)
public record CupResult(Cup cup, Map<Fixture, SeriesResult> people, Map<Fixture, PlayedSeries> characters,
                        List<CupRow> table, List<String> failures) {

    public CupResult {
        Objects.requireNonNull(cup, "cup");
        people = Collections.unmodifiableMap(new LinkedHashMap<>(people));
        characters = Collections.unmodifiableMap(new LinkedHashMap<>(characters));
        table = List.copyOf(table);
        failures = List.copyOf(failures);
    }
}
