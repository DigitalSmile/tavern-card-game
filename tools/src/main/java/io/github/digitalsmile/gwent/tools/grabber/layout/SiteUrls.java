package io.github.digitalsmile.gwent.tools.grabber.layout;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/// URL scheme of gwent.one, observed on the card pages (October 2026).
///
/// Every URL is built against a configurable base so tests can point the grabber at a local
/// server. Absolute links found in pages (they always name `https://gwent.one`) are re-based.
public final class SiteUrls {

    public static final URI CANONICAL = URI.create("https://gwent.one");

    private final URI base;

    public SiteUrls(URI base) {
        Objects.requireNonNull(base, "base");
        var text = base.toString();
        this.base = URI.create(text.endsWith("/") ? text.substring(0, text.length() - 1) : text);
    }

    public URI base() {
        return base;
    }

    public String host() {
        return base.getHost();
    }

    /// Hosts whose assets belong to the site: the configured base and the canonical gwent.one
    /// (pages and stylesheets link the latter absolutely even when served from a mirror).
    public Set<String> hosts() {
        return Stream.of(base.getHost(), CANONICAL.getHost())
                .map(h -> h.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    /// Card page; carries current attributes, texts and the voice line list.
    public URI cardPage(String locale, int cardId) {
        return at("/" + locale + "/card/" + cardId);
    }

    /// Raw card art; `size` is one of `low`, `medium`, `high`, `max`.
    public URI art(String size, int artId, String format) {
        return at("/image/gwent/assets/card/art/" + size + "/" + artId + "." + format);
    }

    /// Animated premium art; `format` is `mp4` or `webm`. Answers 404 for cards without one.
    public URI premium(int cardId, String format) {
        return at("/video/card/premium/" + cardId + "." + format);
    }

    /// Faction card back, e.g. `/image/assets/cardback/default-northern_realms.png`.
    public URI cardBack(String factionSlug) {
        return at("/image/assets/cardback/default-" + factionSlug + ".png");
    }

    /// Card back slug of a faction as the dump spells it: `Northern Realms` → `northern_realms`,
    /// `Monster` → `monster`.
    public static String factionSlug(String dumpFaction) {
        return dumpFaction.strip().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    /// Maps a URL taken from a page onto the configured base, keeping path and query.
    public URI rebase(URI url) {
        if (!url.isAbsolute()) {
            return base.resolve(url);
        }
        var host = url.getHost();
        if (host == null || !(host.equalsIgnoreCase(CANONICAL.getHost()) || host.equalsIgnoreCase(base.getHost()))) {
            return url;
        }
        var rest = url.getRawPath() + (url.getRawQuery() == null ? "" : "?" + url.getRawQuery());
        return at(rest);
    }

    private URI at(String path) {
        return URI.create(base + path);
    }
}
