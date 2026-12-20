package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.cards.dump.DumpCard;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.dump.ExclusionRules;
import io.github.digitalsmile.tavern.tools.grabber.css.StylesheetHarvester;
import io.github.digitalsmile.tavern.tools.grabber.http.Downloader;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Skipped;
import io.github.digitalsmile.tavern.tools.grabber.layout.AssetLayout;
import io.github.digitalsmile.tavern.tools.grabber.layout.SiteUrls;
import io.github.digitalsmile.tavern.tools.grabber.manifest.Manifest;
import io.github.digitalsmile.tavern.tools.grabber.output.CardOutput;
import io.github.digitalsmile.tavern.tools.grabber.page.CardPage;
import io.github.digitalsmile.tavern.tools.grabber.page.CardPageParser;
import io.github.digitalsmile.tavern.tools.grabber.plan.Download;
import io.github.digitalsmile.tavern.tools.grabber.plan.DownloadPlanner;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/// Collects the card database assets for the cards of the dump.
///
/// Phases: (1) card pages per locale, needed for voice line names, current attributes and the
/// stylesheet links; (2) stylesheets, harvested for the frame set; (3) all binary downloads;
/// (4) `cards/*.json`, `index.json`, `manifest.json`. Work runs on virtual threads; the
/// [Downloader] bounds concurrency and spaces requests.
public final class Grabber {

    private final GrabberConfig config;
    private final PrintStream log;
    private final AssetLayout layout;
    private final SiteUrls urls;

    public Grabber(GrabberConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
        this.layout = new AssetLayout(config.out());
        this.urls = config.urls();
    }

    public GrabReport run() throws IOException, InterruptedException {
        var dump = DumpReader.read(config.data());
        var cards = select(dump);
        log.printf("Grabbing %d of %d cards (dump %s) from %s into %s, kinds %s%s%s%n",
                cards.size(), dump.cards().size(), dump.gameVersion(), urls.base(), layout.root().toAbsolutePath(),
                config.kinds(), config.includeExcluded() ? "" : ", Syndicate and coin cards skipped",
                config.dryRun() ? " [dry run]" : "");
        // --force re-downloads; it never forgets what earlier runs recorded for other files.
        var manifest = Manifest.resume(layout.manifest());
        var results = new ConcurrentHashMap<Path, FetchResult>();
        try (var downloader = new Downloader(config.http())) {
            var pages = fetchPages(cards, downloader, manifest);
            var uiAssets = config.wants(AssetKind.UI) ? harvestStylesheets(pages, downloader, manifest) : List.<URI>of();
            var plan = new DownloadPlanner(config, layout).plan(cards, pages, uiAssets);
            download(plan, downloader, manifest, results);
            if (!config.dryRun()) {
                writeOutputs(dump, cards, pages, results);
                manifest.write(layout.manifest(), dump.gameVersion());
            }
        }
        var report = GrabReport.of(cards.size(), manifest.entries());
        log.print(report.render());
        return report;
    }

    /// The cards to grab: those card-import keeps ([ExclusionRules]) unless `--include-excluded`,
    /// narrowed by `--cards`, `--factions` and `--limit`.
    List<DumpCard> select(Dump dump) {
        var selected = dump.cards().stream()
                .filter(c -> config.includeExcluded() || ExclusionRules.reason(c).isEmpty())
                .filter(c -> config.cardIds().isEmpty() || config.cardIds().contains(c.cardId()))
                .filter(c -> config.factions().isEmpty() || config.factions().contains(c.attributes().faction()))
                .toList();
        return config.limit() > 0 && selected.size() > config.limit() ? selected.subList(0, config.limit()) : selected;
    }

    /// Fetches and parses card pages. All cards × locales when attributes or audio are wanted;
    /// a single page when only the stylesheet links are needed.
    private Map<Integer, Map<String, CardPage>> fetchPages(List<DumpCard> cards, Downloader downloader, Manifest manifest)
            throws InterruptedException {
        var pages = new ConcurrentHashMap<Integer, Map<String, CardPage>>();
        if (cards.isEmpty() || config.locales().isEmpty()) {
            return pages;
        }
        record PageJob(int cardId, String locale) {
        }
        var jobs = new ArrayList<PageJob>();
        if (config.wants(AssetKind.ATTRIBUTES) || config.wants(AssetKind.AUDIO)) {
            for (var card : cards) {
                config.locales().forEach(locale -> jobs.add(new PageJob(card.cardId(), locale)));
            }
        } else if (config.wants(AssetKind.UI)) {
            jobs.add(new PageJob(cards.getFirst().cardId(), config.locales().getFirst()));
        }
        if (jobs.isEmpty()) {
            return pages;
        }
        var progress = new Progress("pages", jobs.size(), log);
        runAll(jobs, job -> {
            var url = urls.cardPage(job.locale(), job.cardId());
            var target = layout.page(job.locale(), job.cardId());
            var result = downloader.fetch(url, target, config.force());
            manifest.record("page", url, layout.relative(target), result);
            progress.step(url.toString(), result);
            if (result.available()) {
                var page = CardPageParser.parse(read(target), url, job.locale());
                pages.computeIfAbsent(job.cardId(), _ -> new ConcurrentHashMap<>()).put(job.locale(), page);
            }
            return null;
        });
        // Fix the locale order to the configured one, whatever order the threads finished in.
        var ordered = new ConcurrentHashMap<Integer, Map<String, CardPage>>();
        pages.forEach((id, byLocale) -> {
            var sorted = new LinkedHashMap<String, CardPage>();
            config.locales().stream().filter(byLocale::containsKey).forEach(l -> sorted.put(l, byLocale.get(l)));
            ordered.put(id, sorted);
        });
        return ordered;
    }

    private SequencedSet<URI> harvestStylesheets(Map<Integer, Map<String, CardPage>> pages, Downloader downloader,
                                                 Manifest manifest) throws InterruptedException {
        var sheets = new LinkedHashSet<URI>();
        pages.values().stream().flatMap(p -> p.values().stream()).forEach(p -> p.stylesheets().forEach(sheets::add));
        var assets = new LinkedHashSet<URI>();
        if (sheets.isEmpty()) {
            log.println("  no stylesheet links found; the UI frame set is skipped");
            return assets;
        }
        var harvester = new StylesheetHarvester(StylesheetHarvester.DEFAULT_EXTENSIONS);
        for (var sheet : sheets) {
            var url = urls.rebase(sheet);
            if (!urls.host().equalsIgnoreCase(url.getHost())) {
                continue;
            }
            var target = layout.stylesheet(url);
            var result = downloader.fetch(url, target, config.force());
            manifest.record("css", url, layout.relative(target), result);
            if (result.available()) {
                assets.addAll(harvester.harvest(read(target), url, urls.hosts()));
            } else {
                log.printf("  stylesheet %s unavailable: %s%n", url, result);
            }
        }
        return assets;
    }

    private void download(List<Download> plan, Downloader downloader, Manifest manifest, Map<Path, FetchResult> results)
            throws InterruptedException {
        var byKind = new LinkedHashMap<AssetKind, List<Download>>();
        plan.forEach(d -> byKind.computeIfAbsent(d.kind(), _ -> new ArrayList<>()).add(d));
        for (var entry : byKind.entrySet()) {
            var kind = entry.getKey();
            var downloads = entry.getValue();
            var progress = new Progress(kind.cliName(), downloads.size(), log);
            runAll(downloads, first -> {
                // Walk the fallback chain (smaller sizes) only while the server answers 404.
                var d = config.force() ? first : resumePoint(first);
                var result = fetch(d, downloader);
                results.put(d.target(), result);
                while (result instanceof Missing && d.fallback().isPresent()) {
                    d = d.fallback().get();
                    result = fetch(d, downloader);
                    results.put(d.target(), result);
                }
                if (result.available() || d == first) {
                    var note = d == first ? "" : "largest size missing: " + layout.relative(first.target());
                    manifest.record(kind.cliName(), d.url(), layout.relative(d.target()), result, note);
                } else {
                    // Every size is missing (or a fallback failed): report it under the largest.
                    manifest.record(kind.cliName(), first.url(), layout.relative(first.target()), result);
                }
                progress.step(d.url().toString(), result);
                return null;
            });
        }
    }

    /// The first link of the chain already on disk, so a resumed run does not ask again for a
    /// larger size that answered 404 before; `first` when none is.
    private static Download resumePoint(Download first) {
        for (var d = Optional.of(first); d.isPresent(); d = d.get().fallback()) {
            var target = d.get().target();
            try {
                if (Files.isRegularFile(target) && Files.size(target) > 0) {
                    return d.get();
                }
            } catch (IOException _) {
                // Unreadable: treat as absent.
            }
        }
        return first;
    }

    private FetchResult fetch(Download d, Downloader downloader) throws InterruptedException {
        return config.dryRun() && !Files.isRegularFile(d.target())
                ? new Skipped(d.target())
                : downloader.fetch(d.url(), d.target(), config.force() && !config.dryRun());
    }

    private void writeOutputs(Dump dump, List<DumpCard> cards, Map<Integer, Map<String, CardPage>> pages,
                              Map<Path, FetchResult> results) throws IOException {
        var output = new CardOutput(config, layout, results);
        var index = new LinkedHashMap<Integer, JsonObject>();
        var siteVersion = "";
        for (var card : cards) {
            var cardPages = pages.getOrDefault(card.cardId(), Map.of());
            var entry = output.indexEntry(card, cardPages);
            index.put(card.cardId(), entry);
            if (config.wants(AssetKind.ATTRIBUTES) && !cardPages.isEmpty()) {
                output.writeCard(card, output.cardRecord(card, cardPages, entry));
            }
            if (siteVersion.isEmpty()) {
                siteVersion = cardPages.values().stream().map(CardPage::gameVersion)
                        .filter(v -> !v.isEmpty()).findFirst().orElse("");
            }
        }
        output.writeIndex(dump.gameVersion(), siteVersion, index,
                output.cardBacks(DownloadPlanner.cardBackSlugs(cards)));
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// Runs `task` for every item on its own virtual thread and waits for all of them.
    private static <T> void runAll(List<T> items, InterruptibleTask<T> task) throws InterruptedException {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new ArrayList<Future<Void>>();
            for (var item : items) {
                Callable<Void> call = () -> {
                    task.run(item);
                    return null;
                };
                futures.add(executor.submit(call));
            }
            for (var future : futures) {
                try {
                    future.get();
                } catch (ExecutionException e) {
                    executor.shutdownNow();
                    switch (e.getCause()) {
                        case InterruptedException interrupted -> throw interrupted;
                        case RuntimeException runtime -> throw runtime;
                        case Error error -> throw error;
                        case Throwable other -> throw new IllegalStateException(other);
                    }
                }
            }
        }
    }

    @FunctionalInterface
    private interface InterruptibleTask<T> {
        Void run(T item) throws InterruptedException;
    }
}
