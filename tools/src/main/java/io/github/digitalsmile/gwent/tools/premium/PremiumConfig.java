package io.github.digitalsmile.gwent.tools.premium;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/// Settings of a `premium` run.
///
/// @param dump   the grabber's output root (`index.json`, `premium/`, `art/`)
/// @param out    directory for the baked streams, `posters/`, `manifest.json` and `faces/`
/// @param cards  card ids to bake; empty for every premium card
/// @param limit  bake at most this many cards (0: no limit)
/// @param jobs   cards baked at once (each FFmpeg uses several threads itself)
/// @param ffmpeg the FFmpeg executable
/// @param force   bake again even when the streams exist
/// @param align   find each video's place on its static art
/// @param faces   write a static-vs-video card face sheet per card
/// @param realign align baked cards again, keeping their streams (after an aligner change)
public record PremiumConfig(Path dump, Path out, Set<Integer> cards, int limit, int jobs, String ffmpeg,
                            boolean force, boolean align, boolean faces, boolean realign) {

    private static final Set<String> OPTIONS = Set.of("dump", "out", "cards", "limit", "jobs", "ffmpeg");
    private static final Set<String> FLAGS = Set.of("force", "no-align", "faces", "realign");

    public PremiumConfig {
        cards = Set.copyOf(cards);
        if (jobs < 1) {
            throw new UsageException("--jobs must be at least 1");
        }
        if (limit < 0) {
            throw new UsageException("--limit must not be negative");
        }
        if (realign && !align) {
            throw new UsageException("--realign and --no-align exclude each other");
        }
    }

    public static PremiumConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        var cards = new LinkedHashSet<Integer>();
        for (var id : args.list("cards", List.of())) {
            try {
                cards.add(Integer.parseInt(id));
            } catch (NumberFormatException _) {
                throw new UsageException("--cards takes numeric card ids, got '" + id + "'");
            }
        }
        var dump = args.path("dump").orElse(Path.of("dump"));
        return new PremiumConfig(
                dump,
                args.path("out").orElse(dump.resolve("premium-baked")),
                cards,
                args.integer("limit", 0),
                args.integer("jobs", Math.max(1, Runtime.getRuntime().availableProcessors() / 4)),
                args.string("ffmpeg", "ffmpeg"),
                args.flag("force"),
                !args.flag("no-align"),
                args.flag("faces"),
                args.flag("realign"));
    }

    public static String usage() {
        return """
                Usage: gwent-tools premium [options]

                Bakes the grabbed premium videos (H.264 + AAC) into the two streams the game plays
                (ADR 0016): a board stream (VP9 270×388, no audio) and an inspect stream (AV1
                558×800, Opus), both cropped to the static art's aspect, every frame kept. Each
                stream is checked with Goldberry's probe, its first frame is saved as the card's
                still (posters/<id>-board.jpg, posters/<id>-inspect.jpg, decoded by Goldberry), and
                each video is aligned against its static art. Needs FFmpeg with libvpx, SVT-AV1 and
                libopus. Resumable: cards whose streams and posters exist are skipped; a baked card
                without posters gets them without a new encode, keeping its alignment.

                  --dump <dir>     grabber output root (default: ./dump)
                  --out <dir>      output directory (default: <dump>/premium-baked)
                  --cards <ids>    comma-separated card ids (default: every premium card)
                  --limit <n>      bake at most n cards
                  --jobs <n>       cards baked at once (default: CPU count / 4)
                  --ffmpeg <path>  FFmpeg executable (default: ffmpeg)
                  --force          bake again even when the streams exist
                  --no-align       skip the alignment against the static art
                  --faces          write faces/<id>.png: static face next to a video-frame face
                                   (baked cards without one get it, their streams kept)
                  --realign        align baked cards again, keeping their streams

                Exit status: 0 when every card was baked, 2 when some failed.
                """;
    }
}
