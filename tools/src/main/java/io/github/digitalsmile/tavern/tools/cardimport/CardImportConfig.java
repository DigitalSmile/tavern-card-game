package io.github.digitalsmile.tavern.tools.cardimport;

import io.github.digitalsmile.tavern.tools.common.Args;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/// Settings of a card-import run.
///
/// @param data the card database dump (`data.json`)
public record CardImportConfig(Path data) {

    private static final Set<String> OPTIONS = Set.of("data");

    public static CardImportConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        return new CardImportConfig(args.requireDataFile());
    }

    public static String usage() {
        return """
                Usage: tavern-tools card-import --data <data.json>

                Reports on a dump (plan section 5): builds the card pool the game builds at runtime
                (Syndicate and coin cards dropped, attributes mapped, keywords extracted) and prints
                what the faction filter drops, the keywords that size the scripting work and the
                coverage of the scripts. The game reads data.json itself (ADR 0017).

                  --data <file>      the card database dump (default: -Dtavern.data, else $TAVERN_DATA)
                """;
    }
}
