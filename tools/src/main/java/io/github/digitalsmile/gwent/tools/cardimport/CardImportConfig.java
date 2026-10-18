package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/// Settings of a card-import run.
///
/// @param data gwent.one dump (`data.json`)
public record CardImportConfig(Path data) {

    private static final Set<String> OPTIONS = Set.of("data");

    public static CardImportConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        return new CardImportConfig(args.dataFile()
                .orElseThrow(() -> new UsageException("--data <data.json> is required (or set -Dgwent.data or GWENT_DATA)")));
    }

    public static String usage() {
        return """
                Usage: gwent-tools card-import --data <data.json>

                Reports on a dump (plan section 5): builds the card pool the game builds at runtime
                (Syndicate and coin cards dropped, attributes mapped, keywords extracted) and prints
                what the faction filter drops, the keywords that size the scripting work and the
                coverage of the scripts. The game reads data.json itself (ADR 0017).

                  --data <file>      gwent.one dump (default: -Dgwent.data, else $GWENT_DATA)
                """;
    }
}
