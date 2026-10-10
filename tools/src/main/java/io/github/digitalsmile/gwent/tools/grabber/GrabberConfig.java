package io.github.digitalsmile.gwent.tools.grabber;

import io.github.digitalsmile.gwent.tools.cli.Args;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import io.github.digitalsmile.gwent.tools.grabber.http.Downloader;
import io.github.digitalsmile.gwent.tools.grabber.layout.SiteUrls;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/// Settings of one grabber run.
///
/// @param data           gwent.one dump (`data.json`)
/// @param out            output root, kept outside the repository (CD PROJEKT RED assets)
/// @param kinds          asset kinds to collect
/// @param locales        page and voice locales, e.g. `en`, `ru`
/// @param artFormats     `jpg` and/or `png`
/// @param premiumFormats `mp4` and/or `webm`
/// @param cardIds        restrict to these card ids; empty for all
/// @param factions       restrict to these dump factions (`Monster`, `Northern Realms`, …); empty for all
/// @param includeExcluded also grab the cards card-import drops (Syndicate and coin cards, ADR 0172)
/// @param limit          stop after this many cards (after filtering); 0 for no limit
/// @param force          download again even if the file exists
/// @param dryRun         fetch pages for planning, report what would be downloaded, write nothing else
public record GrabberConfig(
        Path data,
        Path out,
        Set<AssetKind> kinds,
        List<String> locales,
        List<String> artFormats,
        List<String> premiumFormats,
        Set<Integer> cardIds,
        Set<String> factions,
        boolean includeExcluded,
        int limit,
        URI baseUrl,
        Downloader.Options http,
        boolean force,
        boolean dryRun) {

    /// Art sizes, largest first. Only `max` is downloaded; the others are fallbacks for art the
    /// site lacks at full size. Each size is the next one scaled by ½ (992×1424 down to 150×215).
    public static final List<String> ART_SIZES = List.of("max", "high", "medium", "low");
    public static final List<String> ART_FORMATS = List.of("jpg", "png");
    public static final List<String> PREMIUM_FORMATS = List.of("mp4", "webm");
    public static final List<String> LOCALES = List.of("en", "ru", "de", "es", "fr", "it", "jp", "kr", "mx", "pl", "pt", "cn");
    public static final String DEFAULT_USER_AGENT = "gwent-clone-asset-grabber/0.1 (personal non-distributed build)";

    private static final Set<String> OPTIONS = Set.of(
            "data", "out", "kinds", "locales", "art-formats", "premium-formats", "cards", "factions",
            "limit", "base-url", "concurrency", "delay-ms", "retries", "retry-delay-ms", "timeout-s", "user-agent");
    private static final Set<String> FLAGS = Set.of("force", "dry-run", "include-excluded");

    public GrabberConfig {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(out, "out");
        kinds = Collections.unmodifiableSet(kinds.isEmpty() ? EnumSet.noneOf(AssetKind.class) : EnumSet.copyOf(kinds));
        locales = List.copyOf(locales);
        artFormats = List.copyOf(artFormats);
        premiumFormats = List.copyOf(premiumFormats);
        cardIds = Set.copyOf(cardIds);
        factions = Set.copyOf(factions);
        if (locales.isEmpty() && kinds.stream().anyMatch(AssetKind::needsPages)) {
            throw new UsageException("--locales must not be empty for kinds " + kinds);
        }
    }

    public boolean wants(AssetKind kind) {
        return kinds.contains(kind);
    }

    public static GrabberConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        var data = args.path("data")
                .or(() -> Optional.ofNullable(System.getenv("GWENT_DATA")).map(Path::of))
                .orElseThrow(() -> new UsageException("--data <data.json> is required (or set GWENT_DATA)"));
        var kinds = args.choices("kinds", List.copyOf(AssetKind.cliNames()), AssetKind.cliNames()).stream()
                .map(AssetKind::fromCli)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(AssetKind.class)));
        var cardIds = new LinkedHashSet<Integer>();
        for (var id : args.list("cards", List.of())) {
            try {
                cardIds.add(Integer.parseInt(id));
            } catch (NumberFormatException _) {
                throw new UsageException("--cards takes numeric card ids, got '" + id + "'");
            }
        }
        var http = new Downloader.Options(
                args.integer("concurrency", 4),
                args.millis("delay-ms", Duration.ofMillis(200)),
                args.integer("retries", 4),
                args.millis("retry-delay-ms", Duration.ofSeconds(2)),
                Duration.ofSeconds(args.integer("timeout-s", 300)),
                args.string("user-agent", DEFAULT_USER_AGENT));
        return new GrabberConfig(
                data,
                args.path("out").orElse(Path.of("dump")),
                kinds,
                args.choices("locales", List.of("en", "ru"), Set.copyOf(LOCALES)),
                args.choices("art-formats", List.of("jpg"), Set.copyOf(ART_FORMATS)),
                args.choices("premium-formats", List.of("mp4"), Set.copyOf(PREMIUM_FORMATS)),
                cardIds,
                Set.copyOf(args.list("factions", List.of())),
                args.flag("include-excluded"),
                args.integer("limit", 0),
                URI.create(args.string("base-url", SiteUrls.CANONICAL.toString())),
                http,
                args.flag("force"),
                args.flag("dry-run"));
    }

    public static String usage() {
        return """
                Usage: gwent-tools grab --data <data.json> [options]

                Collects card visuals and sounds from gwent.one for the keys in the dump.

                  --data <file>              gwent.one dump (default: $GWENT_DATA)
                  --out <dir>                output root (default: ./dump, git-ignored)
                  --kinds <list>             attributes,art,premium,audio,ui,cardback
                                             (default: all, premium videos and voice lines included)
                  --locales <list>           page/voice locales (default: en,ru)
                  --art-formats <list>       jpg,png (default: jpg)
                  --premium-formats <list>   mp4,webm (default: mp4)
                  --cards <ids>              only these card ids
                  --factions <list>          only these dump factions, e.g. "Nilfgaard,Northern Realms,Neutral"
                  --include-excluded         also the Syndicate and coin cards the game leaves out
                  --limit <n>                only the first n selected cards
                  --concurrency <n>          parallel requests (default: 4)
                  --delay-ms <ms>            minimum spacing of request starts (default: 200)
                  --retries <n>              retries on 429/5xx/network errors (default: 4)
                  --retry-delay-ms <ms>      first backoff, doubled per retry (default: 2000)
                  --timeout-s <s>            per-request timeout (default: 300)
                  --user-agent <text>        User-Agent header
                  --base-url <url>           site root (default: https://gwent.one)
                  --force                    download again even if files exist
                  --dry-run                  fetch pages only and report the plan

                Cards the game leaves out (Syndicate, coins) are skipped unless --include-excluded.
                Existing files are skipped, so an interrupted run resumes where it stopped.
                """;
    }
}
