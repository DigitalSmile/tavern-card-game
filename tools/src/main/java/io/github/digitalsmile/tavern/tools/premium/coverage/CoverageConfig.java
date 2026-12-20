package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.tools.common.Args;
import io.github.digitalsmile.tavern.tools.pool.ToolPool;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/// Settings of a `premium-coverage` report (ADR 0146).
///
/// @param dump   the grabber's output root (`index.json`)
/// @param bake   the premium bake's directory (`manifest.json`, the streams, `posters/`)
/// @param data   the card database dump
/// @param pool   the cards the report covers
/// @param strict whether a card that still needs the grabber or the baker fails the run
public record CoverageConfig(Path dump, Path bake, Path data, ToolPool pool, boolean strict) {

    private static final Set<String> OPTIONS = Set.of("dump", "bake", "data", "pool");
    private static final Set<String> FLAGS = Set.of("strict");

    public CoverageConfig {
        Objects.requireNonNull(dump, "dump");
        Objects.requireNonNull(bake, "bake");
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(pool, "pool");
    }

    public static CoverageConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        var dump = args.dump();
        return new CoverageConfig(dump, args.path("bake").orElse(dump.resolve("premium-baked")),
                args.dataFileOrDefault(), args.choice("pool", ToolPool.class, ToolPool.SCRIPTED), args.flag("strict"));
    }

    public static String usage() {
        return """
                Usage: tavern-tools premium-coverage [options]

                Reports how the premium bake (ADR 0016) covers a pool of cards (ADR 0146): per
                faction, the cards baked (both streams and posters on disk), those the card database has no
                premium video for, and those still to grab or bake; the baked cards whose static
                art is a card back, so their still comes from the video (ADR 0025).

                  --dump <dir>     grabber output root, holds index.json (default: ./dump)
                  --bake <dir>     the bake's directory (default: <dump>/premium-baked)
                  --data <file>    the card database dump (default: -Dtavern.data, else $TAVERN_DATA, else
                                   ./data.json)
                  --pool <name>    scripted (every scripted card, default) or starter (the five
                                   starter decks)
                  --strict         a card still to grab or bake is an error (exit status 1)
                """;
    }
}
