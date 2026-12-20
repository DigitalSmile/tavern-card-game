package io.github.digitalsmile.tavern.tools.grabber.css;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.SequencedSet;
import java.util.Set;
import java.util.regex.Pattern;

/// Collects asset URLs from `url(…)` references in a stylesheet.
///
/// the card database composes card faces in CSS (`card_asset-border`, `-banner`, `-provision`, `-rarity`)
/// from images like `img/assets/{size}/other/border_gold.png`; those images are the frame set the
/// plan's asset baker turns into atlases (plan section 8, "Frame set").
public final class StylesheetHarvester {

    /// Images and fonts; the site's digit font (`gnum`) is a candidate for the MSDF digits.
    public static final Set<String> DEFAULT_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "gif", "svg", "ttf", "otf", "woff", "woff2");

    private static final Pattern URL = Pattern.compile("url\\(\\s*(['\"]?)(.*?)\\1\\s*\\)");
    /// `java.net.URI` keeps `..` segments that climb above the root; RFC 3986 (and browsers) drop them.
    private static final Pattern ABOVE_ROOT = Pattern.compile("^(/\\.\\.)+(?=/|$)");
    private static final Pattern COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);

    private final Set<String> extensions;

    public StylesheetHarvester(Set<String> extensions) {
        this.extensions = Set.copyOf(extensions);
    }

    /// @param css       stylesheet text
    /// @param sheetUrl  where the stylesheet was loaded from; relative references resolve against it
    /// @param hosts     only URLs on these hosts are kept (the card database also links third-party fonts)
    /// @return absolute URLs without query or fragment, in first-seen order
    public SequencedSet<URI> harvest(String css, URI sheetUrl, Set<String> hosts) {
        var found = new LinkedHashSet<URI>();
        var m = URL.matcher(COMMENT.matcher(css).replaceAll(""));
        while (m.find()) {
            var reference = m.group(2).strip();
            if (reference.isEmpty() || reference.startsWith("data:") || reference.startsWith("#")) {
                continue;
            }
            URI resolved;
            try {
                resolved = sheetUrl.resolve(reference.replace(" ", "%20"));
            } catch (IllegalArgumentException _) {
                continue;
            }
            var host = resolved.getHost();
            if (host == null || !hosts.contains(host.toLowerCase(Locale.ROOT))) {
                continue;
            }
            var path = ABOVE_ROOT.matcher(resolved.normalize().getRawPath()).replaceFirst("");
            if (path.isEmpty()) {
                path = "/";
            }
            var clean = URI.create(resolved.getScheme() + "://" + resolved.getRawAuthority() + path);
            if (extensions.contains(extension(clean.getPath()))) {
                found.add(clean);
            }
        }
        return found;
    }

    static String extension(String path) {
        var dot = path.lastIndexOf('.');
        var slash = path.lastIndexOf('/');
        return dot > slash ? path.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }
}
