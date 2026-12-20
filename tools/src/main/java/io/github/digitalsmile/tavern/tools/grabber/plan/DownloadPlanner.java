package io.github.digitalsmile.tavern.tools.grabber.plan;

import io.github.digitalsmile.tavern.cards.dump.DumpCard;
import io.github.digitalsmile.tavern.tools.grabber.AssetKind;
import io.github.digitalsmile.tavern.tools.grabber.GrabberConfig;
import io.github.digitalsmile.tavern.tools.grabber.layout.AssetLayout;
import io.github.digitalsmile.tavern.tools.grabber.layout.SiteUrls;
import io.github.digitalsmile.tavern.tools.grabber.page.CardPage;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;

/// Turns the selected cards, their parsed pages and the harvested UI URLs into a de-duplicated
/// list of downloads. Pictures are planned at their largest size only, with smaller sizes as
/// 404 fallbacks. Pure: no I/O, so the whole plan is unit-testable.
public final class DownloadPlanner {

    private final GrabberConfig config;
    private final AssetLayout layout;
    private final SiteUrls urls;

    public DownloadPlanner(GrabberConfig config, AssetLayout layout) {
        this.config = config;
        this.layout = layout;
        this.urls = config.urls();
    }

    /// @param pages   parsed pages per card id and locale; cards without pages get no audio
    /// @param uiAssets asset URLs harvested from the site stylesheets
    public List<Download> plan(List<DumpCard> cards, Map<Integer, Map<String, CardPage>> pages, Collection<URI> uiAssets) {
        // Keyed by target path: several cards share art, several variants share voice lines.
        SequencedMap<Path, Download> plan = new LinkedHashMap<>();
        for (var card : cards) {
            if (config.wants(AssetKind.ART)) {
                // Only the largest size; smaller ones are tried only if it is missing.
                for (var format : config.artFormats()) {
                    var sizes = GrabberConfig.ART_SIZES.stream()
                            .map(size -> new Download(AssetKind.ART, card.cardId(),
                                    urls.art(size, card.artId(), format), layout.art(size, card.artId(), format)))
                            .toList();
                    add(plan, Download.chain(sizes));
                }
            }
            if (config.wants(AssetKind.PREMIUM)) {
                for (var format : config.premiumFormats()) {
                    add(plan, new Download(AssetKind.PREMIUM, card.cardId(),
                            urls.premium(card.cardId(), format), layout.premium(card.cardId(), format)));
                }
            }
            if (config.wants(AssetKind.AUDIO)) {
                var byLocale = pages.getOrDefault(card.cardId(), Map.of());
                for (var locale : config.locales()) {
                    var page = byLocale.get(locale);
                    if (page == null) {
                        continue;
                    }
                    for (var line : page.voiceLines()) {
                        add(plan, new Download(AssetKind.AUDIO, card.cardId(),
                                urls.rebase(line.url()), layout.audio(line.locale(), line.lineId())));
                    }
                }
            }
        }
        if (config.wants(AssetKind.CARDBACK)) {
            for (var slug : cardBackSlugs(cards)) {
                add(plan, new Download(AssetKind.CARDBACK, 0, urls.cardBack(slug), layout.cardBack(slug)));
            }
        }
        if (config.wants(AssetKind.UI)) {
            // The CSS references every frame asset in up to four sizes; keep the largest of each,
            // with the smaller referenced sizes as fallbacks.
            var rebased = uiAssets.stream().map(urls::rebase).toList();
            for (var variants : SizeVariants.largestFirst(rebased)) {
                add(plan, Download.chain(variants.stream()
                        .map(url -> new Download(AssetKind.UI, 0, url, layout.ui(url)))
                        .toList()));
            }
        }
        return new ArrayList<>(plan.values());
    }

    /// Card back slugs of the factions present in `cards`, in first-seen order.
    public static SequencedSet<String> cardBackSlugs(List<DumpCard> cards) {
        var slugs = new LinkedHashSet<String>();
        cards.forEach(c -> slugs.add(SiteUrls.factionSlug(c.attributes().faction())));
        return slugs;
    }

    private static void add(SequencedMap<Path, Download> plan, Download download) {
        plan.putIfAbsent(download.target(), download);
    }
}
