package io.github.digitalsmile.gwent.tools.vfx;

import io.github.digitalsmile.gwent.cards.data.DataFile;
import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import io.github.digitalsmile.gwent.tools.pool.ToolPool;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Settings of a VFX coverage report (ADR 0070).
///
/// @param entries the entries' directory; empty for the game's bundled ones
/// @param data    the gwent.one dump
/// @param pool    the cards the report covers
/// @param strict  whether a `todo` in the pool fails the run too
public record VfxConfig(Optional<Path> entries, Path data, ToolPool pool, boolean strict) {

    private static final Set<String> OPTIONS = Set.of("entries", "data", "pool");
    private static final Set<String> FLAGS = Set.of("strict");

    public static VfxConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        var data = args.dataFile().orElse(DataFile.DEFAULT);
        var pool = args.choices("pool", List.of("starter"), ToolPool.NAMES).getFirst();
        if (args.list("pool", List.of()).size() > 1) {
            throw new UsageException("--pool takes one of starter, scripted");
        }
        return new VfxConfig(args.path("entries"), data, ToolPool.parse(pool), args.flag("strict"));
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
                  --data <file>    gwent.one dump (default: -Dgwent.data, else $GWENT_DATA, else
                                   ./data.json)
                  --pool <name>    starter (the five starter decks, default) or scripted (every
                                   scripted card)
                  --strict         a todo in the pool is an error too
                """;
    }
}
