package io.github.digitalsmile.gwent.tools.vfx;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/// Settings of a VFX coverage report (ADR 0070), and of drafting entries before it (ADR 0140).
///
/// @param entries the entries' directory; empty for the game's bundled ones
/// @param data    the gwent.one dump
/// @param pool    the cards the report covers
/// @param strict  whether a `todo` in the pool fails the run too
/// @param draft   whether to draft an entry for every card of the pool (of `factions`) that has none,
///                into `entries`, before the report
/// @param factions the factions drafted; empty for every one
public record VfxConfig(Optional<Path> entries, Path data, Pool pool, boolean strict, boolean draft,
                        Set<Faction> factions) {

    public VfxConfig {
        factions = factions.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(factions));
        if (draft && entries.isEmpty()) {
            throw new UsageException("--draft writes into --entries <dir>");
        }
    }

    /// A report without drafting.
    public VfxConfig(Optional<Path> entries, Path data, Pool pool, boolean strict) {
        this(entries, data, pool, strict, false, Set.of());
    }

    /// The cards a report covers.
    public enum Pool {
        /// The five starter decks: leaders, stratagems and cards (M5's exit criterion, expansion slice 5d).
        STARTER,
        /// Every scripted card of the dump.
        SCRIPTED
    }

    private static final Set<String> OPTIONS = Set.of("entries", "data", "pool", "faction");
    private static final Set<String> FLAGS = Set.of("strict", "draft");

    public static VfxConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        var data = args.path("data").or(() -> Optional.ofNullable(System.getenv("GWENT_DATA")).map(Path::of))
                .or(() -> Optional.ofNullable(System.getProperty("gwent.data")).map(Path::of))
                .orElse(Path.of("data.json"));
        var pool = args.choices("pool", List.of("starter"), Set.of("starter", "scripted")).getFirst();
        if (args.list("pool", List.of()).size() > 1) {
            throw new UsageException("--pool takes one of starter, scripted");
        }
        var factions = args.choices("faction", List.of(), FACTION_NAMES).stream().map(VfxConfig::faction)
                .collect(Collectors.toUnmodifiableSet());
        return new VfxConfig(args.path("entries"), data, Pool.valueOf(pool.toUpperCase(Locale.ROOT)),
                args.flag("strict"), args.flag("draft"), factions);
    }

    /// `northern-realms`, `nilfgaard`, `monsters`, `skellige`, `scoiatael`, `neutral`.
    static final Set<String> FACTION_NAMES = Arrays.stream(Faction.values()).map(VfxConfig::name)
            .collect(Collectors.toUnmodifiableSet());

    static String name(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static Faction faction(String name) {
        return Faction.valueOf(name.toUpperCase(Locale.ROOT).replace('-', '_'));
    }

    public static String usage() {
        return """
                Usage: gwent-tools vfx [options]

                Reports how the cards' effect entries (ADR 0070; design system 6.5) cover a pool:
                every ability moment of every card (deploy, order, deathwish, tick, leader) as own,
                class or todo, per faction; the todo list; own effects over their budget (blocking
                time, particles, lights, distortion) and entries' moments their card does not have
                (errors, exit status 1).

                  --entries <dir>  the entries' directory (default: the game's bundled entries)
                  --data <file>    gwent.one dump (default: $GWENT_DATA, else -Dgwent.data, else
                                   ./data.json)
                  --pool <name>    starter (the five starter decks, default) or scripted (every
                                   scripted card)
                  --strict         a todo in the pool is an error too
                  --draft          before the report, draft an entry for every card of the pool
                                   that has none into --entries <dir> (required), by ADR 0070's
                                   rule and the ability text's motif (ADR 0140); never overwrites
                  --faction <list> draft only these: northern-realms, nilfgaard, monsters,
                                   skellige, scoiatael, neutral (default: every faction)
                """;
    }
}
