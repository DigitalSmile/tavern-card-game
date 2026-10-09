package io.github.digitalsmile.gwent.tools.vfx;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;
import io.github.digitalsmile.gwent.render.vfx.card.Coverage;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.cards.strings.CardStrings;
import io.github.digitalsmile.gwent.tools.vfx.coverage.CardMoments;
import io.github.digitalsmile.gwent.tools.vfx.coverage.MomentRow;
import io.github.digitalsmile.gwent.tools.vfx.coverage.VfxCoverage;
import io.github.digitalsmile.gwent.tools.vfx.draft.DraftWriter;
import io.github.digitalsmile.gwent.tools.vfx.draft.EntryDraft;
import io.github.digitalsmile.gwent.tools.vfx.draft.EntryDrafter;

import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/// `gwent-tools vfx` (ADR 0070): the effect entries' coverage report; with `--draft`, the missing
/// entries drafted first (ADR 0140).
public final class VfxRun {

    /// Exit status when an effect is over its budget, an entry names a moment its card lacks, or
    /// (with `--strict`) the pool has a todo.
    public static final int ERRORS_EXIT = 1;

    private final VfxConfig config;
    private final PrintStream log;

    public VfxRun(VfxConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var registry = ScriptRegistry.standard();
        var data = CardData.load(config.data(), registry, List.of("en"));
        var cards = pool(data, registry);
        if (config.draft()) {
            draft(data, registry, cards);
        }
        var effects = config.entries().isPresent() ? CardEffects.read(config.entries().get()) : CardEffects.bundled();
        var coverage = VfxCoverage.of(cards, registry::find, data::name, effects);
        report(coverage, effects, cards.size());
        boolean errors = !coverage.overBudget().isEmpty() || !coverage.unneeded().isEmpty()
                || (config.strict() && !coverage.of(Coverage.TODO).isEmpty());
        log.println(errors ? "Errors found." : "No errors.");
        return errors ? ERRORS_EXIT : 0;
    }

    /// The pool's cards: the five starter decks (ADR 0070, expansion slice 5d), in the decks' order (leader, stratagem, cards) or the registry's.
    private List<CardDef> pool(CardData data, ScriptRegistry registry) {
        var ids = new LinkedHashSet<Integer>();
        switch (config.pool()) {
            case STARTER -> StarterDecks.all().forEach(deck -> {
                ids.add(deck.list().leaderId());
                ids.add(deck.list().stratagemId());
                ids.addAll(deck.list().cardIds());
            });
            case SCRIPTED -> registry.cards().stream().map(ScriptedCard::id).forEach(ids::add);
        }
        var out = new ArrayList<CardDef>();
        for (int id : ids) {
            data.pool().find(id).ifPresent(out::add);
        }
        return out;
    }

    /// Drafts an entry for every card of `cards` of the chosen factions that has none in the entries'
    /// directory, and lists what each plays.
    private void draft(CardData data, ScriptRegistry registry, List<CardDef> cards) throws IOException {
        var directory = config.entries().orElseThrow();
        var existing = CardEffects.read(directory);
        var drafts = new ArrayList<EntryDraft>();
        for (var def : cards) {
            if ((config.factions().isEmpty() || config.factions().contains(def.faction()))
                    && existing.entry(def.id()).isEmpty()) {
                var ability = data.strings("en").find(def.id()).map(CardStrings::ability).orElse("");
                drafts.add(EntryDrafter.draft(def, data.name(def.id()), ability, CardMoments.of(def, registry.find(def.id()))));
            }
        }
        var written = DraftWriter.write(directory, drafts);
        log.printf("Drafted %d entries into %s:%n", written.size(), directory);
        for (var draft : written) {
            var own = draft.own();
            log.printf("  %d %s: %s%n", draft.card(), draft.name(), own.isEmpty() ? "class"
                    : own.entrySet().stream().map(entry -> entry.getKey().key() + " " + entry.getValue())
                    .collect(Collectors.joining(", ")));
        }
    }

    private void report(VfxCoverage coverage, CardEffects effects, int cards) {
        log.printf("Entries %s: %d cards%n", config.entries().map(Object::toString).orElse("(bundled)"),
                effects.entries().size());
        log.printf("Pool %s: %d cards, %d moments: own %d, class %d, todo %d%n", config.pool().name().toLowerCase(Locale.ROOT),
                cards, coverage.rows().size(), coverage.of(Coverage.OWN).size(), coverage.of(Coverage.CLASS).size(),
                coverage.of(Coverage.TODO).size());
        var own = coverage.count(Coverage.OWN);
        var plain = coverage.count(Coverage.CLASS);
        var todo = coverage.count(Coverage.TODO);
        for (var faction : coverage.factions()) {
            log.printf("  %-16s own %d, class %d, todo %d%n", faction, own.getOrDefault(faction, 0),
                    plain.getOrDefault(faction, 0), todo.getOrDefault(faction, 0));
        }
        list("Todo", coverage.of(Coverage.TODO).stream().map(VfxRun::moment).toList());
        for (var row : coverage.overBudget()) {
            log.printf("  over budget: %s: %s%n", moment(row), String.join("; ", row.problems()));
        }
        list("Entries' moments their card lacks", coverage.unneeded());
    }

    private static String moment(MomentRow row) {
        return row.card() + " " + row.name() + ": " + row.moment().key();
    }

    private void list(String title, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        log.printf("%s (%d):%n%s%n", title, lines.size(),
                lines.stream().map(line -> "  " + line).collect(Collectors.joining("\n")));
    }
}
