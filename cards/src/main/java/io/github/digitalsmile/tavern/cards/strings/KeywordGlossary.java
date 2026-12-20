package io.github.digitalsmile.tavern.cards.strings;

import io.github.digitalsmile.tavern.cards.dump.Dump;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/// The keywords of one locale with their explanations, from the dump (ADR 0050): what a card's
/// tooltip says about `Shield`, `Vitality` or `Deploy`, keyed by the markup's class (`shield`,
/// `vitality`, `deploy`), so the game can explain a status in any language without knowing its title.
///
/// A card's `ability_html` marks each keyword with `<span class="keyword <key>">`, and its
/// `keyword_html` explains them one per line, in the order they first appear. The two are matched
/// only where their counts agree; the first explanation found for a key wins.
///
/// @param locale  `en`, `ru`, …
/// @param entries explanations by key, lower case
public record KeywordGlossary(String locale, Map<String, Keyword> entries) {

    private static final Pattern KEY = Pattern.compile("class=\"keyword ([^\"]+)\"");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");

    /// A keyword as a tooltip shows it.
    ///
    /// @param title what the card calls it (`Shield`, `Щит`), without the colon
    /// @param text  what it does
    public record Keyword(String title, String text) {
    }

    public KeywordGlossary {
        entries = Map.copyOf(entries);
    }

    /// The glossary of `locale`, from every card of `dump`.
    public static KeywordGlossary from(Dump dump, String locale) {
        var entries = new HashMap<String, Keyword>();
        for (var card : dump.cards()) {
            card.text(locale).ifPresent(text -> {
                var keys = keys(text.abilityHtml());
                var explained = parse(text.keywordHtml());
                if (keys.size() == explained.size()) {
                    for (int i = 0; i < keys.size(); i++) {
                        entries.putIfAbsent(keys.get(i), explained.get(i));
                    }
                }
            });
        }
        return new KeywordGlossary(locale, entries);
    }

    /// The explanation of the keyword `key` (`shield`), if any card explains it.
    public Optional<Keyword> find(String key) {
        return Optional.ofNullable(entries.get(key.toLowerCase(Locale.ROOT)));
    }

    /// The keyword keys of an ability's markup, in the order they first appear.
    public static List<String> keys(String abilityHtml) {
        var keys = new LinkedHashSet<String>();
        var matcher = KEY.matcher(abilityHtml == null ? "" : abilityHtml);
        while (matcher.find()) {
            keys.add(matcher.group(1).strip().toLowerCase(Locale.ROOT));
        }
        return List.copyOf(keys);
    }

    /// A card's `keyword_html` as explained keywords: one per line, tags and entities removed, the
    /// title up to the first colon. A line without a colon is all text.
    public static List<Keyword> parse(String keywordHtml) {
        var out = new ArrayList<Keyword>();
        if (keywordHtml == null) {
            return out;
        }
        for (var line : keywordHtml.split("\n")) {
            var plain = plain(line);
            if (plain.isEmpty()) {
                continue;
            }
            int colon = plain.indexOf(':');
            out.add(colon < 0 ? new Keyword("", plain)
                    : new Keyword(plain.substring(0, colon).strip(), plain.substring(colon + 1).strip()));
        }
        return out;
    }

    /// `html` as plain text: tags removed, the common entities decoded, spaces collapsed.
    public static String plain(String html) {
        return TAG.matcher(html).replaceAll("")
                .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
                .replaceAll("[ \\t]+", " ").strip();
    }
}
