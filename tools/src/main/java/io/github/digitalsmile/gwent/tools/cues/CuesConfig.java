package io.github.digitalsmile.gwent.tools.cues;

import io.github.digitalsmile.gwent.tools.cli.Args;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Settings of a cue map check.
///
/// @param map  cue map to check; empty for the game's bundled one
/// @param pack audio pack root the map's files are relative to
/// @param dump grabber output root (`index.json` and the voice lines)
/// @param data gwent.one dump; when given, voice coverage counts the collectible cards of the pool only
public record CuesConfig(Optional<Path> map, Path pack, Path dump, Optional<Path> data) {

    private static final Set<String> OPTIONS = Set.of("map", "pack", "dump", "data");

    public static CuesConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, Set.of());
        var dump = args.path("dump").orElse(Path.of("dump"));
        return new CuesConfig(
                args.path("map"),
                args.path("pack").orElse(dump.resolve("audio-pack")),
                dump,
                args.path("data").or(() -> Optional.ofNullable(System.getenv("GWENT_DATA")).map(Path::of)));
    }

    public static String usage() {
        return """
                Usage: gwent-tools cues [options]

                Checks the cue map (ADR 0041) against the cues the game plays and against an audio
                pack: cues the map lacks or the game never plays, wrong buses, files the pack lacks
                (errors, exit status 1); cues without files, cues with fewer files than variants
                and unused pack files (the state of the draft). Reports how the grabbed voice lines
                cover the cards.

                  --map <file>     cue map (default: the game's bundled cue-map.json)
                  --pack <dir>     audio pack root (default: <dump>/audio-pack)
                  --dump <dir>     grabber output root, for index.json and voice lines (default: ./dump)
                  --data <file>    gwent.one dump; voice coverage over the collectible pool only
                                   (default: $GWENT_DATA, else every card of the index)
                """;
    }
}
