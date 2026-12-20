package io.github.digitalsmile.tavern.tools.vfx;

import io.github.digitalsmile.tavern.tools.common.Args;
import io.github.digitalsmile.tavern.tools.pool.ToolPool;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Settings of a VFX coverage report (ADR 0070).
///
/// @param entries the entries' directory; empty for the game's bundled ones
/// @param data    the card database dump
/// @param pool    the cards the report covers
/// @param strict  whether a `todo` in the pool fails the run too
public record VfxConfig(Optional<Path> entries, Path data, ToolPool pool, boolean strict) {

    private static final Set<String> OPTIONS = Set.of("entries", "data", "pool");
    private static final Set<String> FLAGS = Set.of("strict");

    public static VfxConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        return new VfxConfig(args.path("entries"), args.dataFileOrDefault(),
                args.choice("pool", ToolPool.class, ToolPool.STARTER), args.flag("strict"));
    }

    public static String usage() {
        return """
                Usage: tavern-tools vfx [options]

                Reports how the cards' effect entries (ADR 0070; design system 6.5) cover a pool:
                every ability moment of every card (deploy, order, deathwish, tick, leader) as own,
                class or todo, per faction; the todo list; own effects over their budget (blocking
                time, particles, lights, distortion) and entries' moments their card does not have
                (errors, exit status 1).

                  --entries <dir>  the entries' directory (default: the game's bundled entries)
                  --data <file>    the card database dump (default: -Dtavern.data, else $TAVERN_DATA, else
                                   ./data.json)
                  --pool <name>    starter (the five starter decks, default) or scripted (every
                                   scripted card)
                  --strict         a todo in the pool is an error too
                """;
    }
}
