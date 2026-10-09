package io.github.digitalsmile.gwent.tools.premium.coverage;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import io.github.digitalsmile.gwent.tools.pool.ToolPool;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// Settings of a `premium-coverage` report (ADR 0146).
///
/// @param dump   the grabber's output root (`index.json`)
/// @param bake   the premium bake's directory (`manifest.json`, the streams, `posters/`)
/// @param data   the gwent.one dump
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
        var dump = args.path("dump").orElse(Path.of("dump"));
        var data = args.path("data").or(() -> Optional.ofNullable(System.getenv("GWENT_DATA")).map(Path::of))
                .or(() -> Optional.ofNullable(System.getProperty("gwent.data")).map(Path::of))
                .orElse(Path.of("data.json"));
        var pools = args.choices("pool", List.of("scripted"), ToolPool.NAMES);
        if (pools.size() > 1) {
            throw new UsageException("--pool takes one of starter, scripted");
        }
        return new CoverageConfig(dump, args.path("bake").orElse(dump.resolve("premium-baked")), data,
                ToolPool.parse(pools.getFirst()), args.flag("strict"));
    }

    public static String usage() {
        return """
                Usage: gwent-tools premium-coverage [options]

                Reports how the premium bake (ADR 0016) covers a pool of cards (ADR 0146): per
                faction, the cards baked (both streams and posters on disk), those gwent.one has no
                premium video for, and those still to grab or bake; the baked cards whose static
                art is a card back, so their still comes from the video (ADR 0025).

                  --dump <dir>     grabber output root, holds index.json (default: ./dump)
                  --bake <dir>     the bake's directory (default: <dump>/premium-baked)
                  --data <file>    gwent.one dump (default: $GWENT_DATA, else -Dgwent.data, else
                                   ./data.json)
                  --pool <name>    scripted (every scripted card, default) or starter (the five
                                   starter decks)
                  --strict         a card still to grab or bake is an error (exit status 1)
                """;
    }
}
