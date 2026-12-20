package io.github.digitalsmile.tavern.tools.grabber.layout;

import io.github.digitalsmile.tavern.tools.common.UsageException;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/// URL scheme of the card database. Requests go to the configured site or mirror, which can
/// also serve pages or stylesheets that link to the original site.
public final class SiteUrls {

    private final URI base;
    private final String canonicalHost;
    private final Optional<String> artRoot;

    public SiteUrls(String base, Optional<String> canonical, Optional<String> artRoot) {
        this.base = webUrl(withoutTrailingSlash(base), "--base-url");
        canonicalHost = canonical.map(SiteUrls::canonicalHost).orElseGet(this.base::getHost);
        this.artRoot = artRoot.map(SiteUrls::artPath);
    }

    public URI base() {
        return base;
    }

    public String host() {
        return base.getHost();
    }

    public Optional<String> artRoot() {
        return artRoot;
    }

    /// The configured site and the origin of absolute links in its pages and stylesheets.
    public Set<String> hosts() {
        return Stream.of(base.getHost(), canonicalHost)
                .map(h -> h.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    /// Card page; carries current attributes, texts and the voice line list.
    public URI cardPage(String locale, int cardId) {
        return at("/" + locale + "/card/" + cardId);
    }

    /// Raw card art; `size` is one of `low`, `medium`, `high`, `max`.
    public URI art(String size, int artId, String format) {
        var root = artRoot.orElseThrow(() -> new IllegalStateException("no card artwork root configured"));
        return at(root + "/" + size + "/" + artId + "." + format);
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
        if (host == null || !(host.equalsIgnoreCase(canonicalHost) || host.equalsIgnoreCase(base.getHost()))) {
            return url;
        }
        var path = url.getRawPath();
        var prefix = base.getRawPath();
        if (host.equalsIgnoreCase(base.getHost()) && (path.equals(prefix) || path.startsWith(prefix + "/"))) {
            path = path.substring(prefix.length());
        }
        return at(path + (url.getRawQuery() == null ? "" : "?" + url.getRawQuery()));
    }

    private URI at(String path) {
        return URI.create(base + path);
    }

    private static String canonicalHost(String value) {
        var url = webUrl(withoutTrailingSlash(value), "--canonical-url");
        if (!url.getRawPath().isEmpty()) {
            throw new UsageException("--canonical-url requires an HTTP(S) origin without a path");
        }
        return url.getHost();
    }

    private static URI webUrl(String value, String option) {
        var url = uri(value, option);
        if (url.getHost() == null || !("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()))
                || url.getRawUserInfo() != null || url.getRawQuery() != null || url.getRawFragment() != null) {
            throw new UsageException(option + " requires an HTTP(S) URL without credentials, a query or a fragment");
        }
        return url;
    }

    private static String artPath(String value) {
        var path = uri(value, "--art-root");
        if (!value.startsWith("/") || value.startsWith("//") || path.getRawQuery() != null || path.getRawFragment() != null) {
            throw new UsageException("--art-root requires a site-relative absolute path without a query or a fragment");
        }
        return withoutTrailingSlash(value);
    }

    private static URI uri(String value, String option) {
        try {
            return URI.create(value);
        } catch (IllegalArgumentException _) {
            throw new UsageException("invalid URI for " + option);
        }
    }

    private static String withoutTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
