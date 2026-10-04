package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Settings of a card-import run.
///
/// @param data    gwent.one dump (`data.json`)
/// @param out     directory for `cards.json`, `strings/{locale}.json` and `keywords.json`
/// @param grabbed optional grabber output root; its `index.json` supplies premium flags
/// @param locales string tables to write
public record CardImportConfig(Path data, Path out, Optional<Path> grabbed, List<String> locales) {

    private static final Set<String> OPTIONS = Set.of("data", "out", "grabbed", "locales");

    public CardImportConfig {
        locales = List.copyOf(locales);
    }

    public static CardImportConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        var data = args.path("data")
                .or(() -> Optional.ofNullable(System.getenv("GWENT_DATA")).map(Path::of))
                .orElseThrow(() -> new UsageException("--data <data.json> is required (or set GWENT_DATA)"));
        return new CardImportConfig(
                data,
                args.path("out").orElse(Path.of("dump", "card-data")),
                args.path("grabbed"),
                args.list("locales", List.of("en", "ru")));
    }

    public static String usage() {
        return """
                Usage: gwent-tools card-import --data <data.json> [options]

                Reports on a dump (plan section 5): builds the card pool the game builds at runtime
                (Syndicate and coin cards dropped, attributes mapped, keywords extracted) and writes
                it with the string tables per locale and a keyword histogram that sizes the scripting
                work; prints the coverage of the scripts. The game reads data.json itself (ADR 0017).

                  --data <file>      gwent.one dump (default: $GWENT_DATA)
                  --out <dir>        output directory (default: ./dump/card-data, git-ignored)
                  --grabbed <dir>    grabber output root; adds premium flags from its index.json
                  --locales <list>   string tables to write (default: en,ru)
                """;
    }
}
