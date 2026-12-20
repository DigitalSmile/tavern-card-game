package io.github.digitalsmile.tavern.tools.grabber.layout;

import io.github.digitalsmile.tavern.tools.common.GrabberIndex;

import java.net.URI;
import java.nio.file.Path;
import java.util.regex.Pattern;

/// Where each grabbed file lives below the output directory. The layout is a contract for the
/// asset baker and card-import, so it is fixed here and documented in `docs/tools/grabber.md`:
///
/// ```
/// index.json                     card → art, premium, voice lines (the card → lines table)
/// manifest.json                  every file: url, path, size, sha256, status
/// cards/{cardId}.json            dump record + page attributes/texts per locale + voice lines
/// pages/{locale}/{cardId}.html   cached card pages (resume without re-fetching)
/// art/{size}/{artId}.{format}    max; high | medium | low only where max is missing
/// premium/{cardId}.{format}      mp4 | webm
/// audio/{locale}/{lineId}.mp3    voice lines
/// ui/{url path}                  frame set, icons, fonts referenced by the site CSS
/// ui/css/{file}.css              the stylesheets themselves, for frame layout reference
/// cardbacks/{factionSlug}.png    faction card backs
/// ```
public final class AssetLayout {

    private static final Pattern SAFE_SEGMENT = Pattern.compile("[A-Za-z0-9._-]+");

    private final Path root;

    public AssetLayout(Path root) {
        this.root = root;
    }

    public Path root() {
        return root;
    }

    public Path index() {
        return root.resolve(GrabberIndex.FILE);
    }

    public Path manifest() {
        return root.resolve("manifest.json");
    }

    public Path card(int cardId) {
        return root.resolve("cards").resolve(cardId + ".json");
    }

    public Path page(String locale, int cardId) {
        return root.resolve("pages").resolve(segment(locale)).resolve(cardId + ".html");
    }

    public Path art(String size, int artId, String format) {
        return root.resolve("art").resolve(segment(size)).resolve(artId + "." + segment(format));
    }

    public Path premium(int cardId, String format) {
        return root.resolve("premium").resolve(cardId + "." + segment(format));
    }

    public Path audio(String locale, String lineId) {
        return root.resolve("audio").resolve(segment(locale)).resolve(segment(lineId) + ".mp3");
    }

    public Path cardBack(String factionSlug) {
        return root.resolve("cardbacks").resolve(segment(factionSlug) + ".png");
    }

    public Path stylesheet(URI url) {
        return root.resolve("ui").resolve("css").resolve(segment(fileName(url)));
    }

    /// Mirrors the URL path below `ui/`, dropping `..` and unsafe characters so a hostile
    /// stylesheet can never write outside the output directory.
    public Path ui(URI url) {
        var target = root.resolve("ui");
        for (var part : url.getPath().split("/")) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                continue;
            }
            target = target.resolve(segment(part));
        }
        return target;
    }

    /// Path relative to the output root with `/` separators, as stored in JSON.
    public String relative(Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static String fileName(URI url) {
        var path = url.getPath();
        var name = path.substring(path.lastIndexOf('/') + 1);
        return name.isEmpty() ? "index.css" : name;
    }

    static String segment(String text) {
        if (SAFE_SEGMENT.matcher(text).matches() && !text.equals(".") && !text.equals("..")) {
            return text;
        }
        var cleaned = text.replaceAll("[^A-Za-z0-9._-]", "_").replace("..", "_");
        return cleaned.isEmpty() ? "_" : cleaned;
    }
}
