package io.github.digitalsmile.tavern.tools.vfx.coverage;

import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.render.vfx.card.MomentEntry;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.script.CardScript;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntFunction;

/// The effect entries' coverage of a pool of cards (ADR 0070; design system 6.5, "the coverage report
/// lists `todo` per faction"): every moment of every card, own, class or todo (no entry is todo),
/// what its own effect spends over its budget, and the entries' moments its card does not have.
///
/// @param rows     every moment of the pool's cards, in the pool's order
/// @param unneeded the entries' moments their card does not have, `card name: moment` each
public record VfxCoverage(List<MomentRow> rows, List<String> unneeded) {

    public VfxCoverage {
        rows = List.copyOf(rows);
        unneeded = List.copyOf(unneeded);
    }

    /// The coverage of `cards` by `effects`, their scripts from `scripts` and their names from `names`.
    public static VfxCoverage of(Collection<CardDef> cards, IntFunction<Optional<CardScript>> scripts,
                                 IntFunction<String> names, CardEffects effects) {
        var rows = new ArrayList<MomentRow>();
        var unneeded = new ArrayList<String>();
        for (var def : cards) {
            var moments = CardMoments.of(def, scripts.apply(def.id()));
            var entry = effects.entry(def.id());
            for (var moment : moments) {
                var settled = entry.flatMap(found -> found.moment(moment)).orElse(MomentEntry.TODO);
                var problems = settled.coverage() == Coverage.OWN
                        ? CardMoments.budget(def).check(settled.effect(CardMoments.base(moment, def), Flavor.PHYSICAL,
                        def.color() != CardColor.BRONZE, false))
                        : List.<String>of();
                rows.add(new MomentRow(def.id(), names.apply(def.id()), def.faction(), moment, settled.coverage(), problems));
            }
            entry.ifPresent(found -> found.moments().keySet().stream().filter(moment -> !moments.contains(moment))
                    .forEach(moment -> unneeded.add(def.id() + " " + names.apply(def.id()) + ": " + moment.key())));
        }
        return new VfxCoverage(rows, unneeded);
    }

    /// How many moments are of `coverage`, per faction.
    public Map<Faction, Integer> count(Coverage coverage) {
        var out = new EnumMap<Faction, Integer>(Faction.class);
        for (var row : rows) {
            if (row.coverage() == coverage) {
                out.merge(row.faction(), 1, Integer::sum);
            }
        }
        return out;
    }

    /// The rows of `coverage`.
    public List<MomentRow> of(Coverage coverage) {
        return rows.stream().filter(row -> row.coverage() == coverage).toList();
    }

    /// The rows whose effect is over its budget.
    public List<MomentRow> overBudget() {
        return rows.stream().filter(row -> !row.problems().isEmpty()).toList();
    }

    /// The factions the pool has cards of.
    public Set<Faction> factions() {
        var out = new TreeSet<Faction>();
        rows.forEach(row -> out.add(row.faction()));
        return out;
    }
}
