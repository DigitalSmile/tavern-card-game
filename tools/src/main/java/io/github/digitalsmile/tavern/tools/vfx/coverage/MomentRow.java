package io.github.digitalsmile.tavern.tools.vfx.coverage;

import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.List;
import java.util.Objects;

/// One moment of one card of the pool in the coverage report (ADR 0070).
///
/// @param problems what its effect spends over its budget, one line each
public record MomentRow(int card, String name, Faction faction, CardMoment moment, Coverage coverage,
                        List<String> problems) {

    public MomentRow {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(coverage, "coverage");
        problems = List.copyOf(problems);
    }
}
