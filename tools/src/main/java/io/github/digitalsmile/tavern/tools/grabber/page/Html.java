package io.github.digitalsmile.tavern.tools.grabber.page;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// Just enough HTML text handling for the card database card pages: entity decoding and tag stripping.
public final class Html {

    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z]+);");
    private static final Pattern BREAK = Pattern.compile("<br\\s*/?>[ \\t]*\\r?\\n?", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("<[^>]*>");
    private static final Pattern LINE_PADDING = Pattern.compile("[ \\t]*\\n[ \\t]*");
    private static final Pattern BLANK_RUN = Pattern.compile("[ \\t]{2,}");

    private static final Map<String, String> NAMED = Map.of(
            "amp", "&",
            "lt", "<",
            "gt", ">",
            "quot", "\"",
            "apos", "'",
            "nbsp", " ",
            "hellip", "…",
            "mdash", "—",
            "ndash", "–");

    private Html() {
    }

    public static String decodeEntities(String text) {
        if (text.indexOf('&') < 0) {
            return text;
        }
        return ENTITY.matcher(text).replaceAll(m -> {
            var body = m.group(1);
            String decoded;
            if (body.startsWith("#x") || body.startsWith("#X")) {
                decoded = codePoint(body.substring(2), 16, m.group());
            } else if (body.startsWith("#")) {
                decoded = codePoint(body.substring(1), 10, m.group());
            } else {
                decoded = NAMED.getOrDefault(body, m.group());
            }
            return Matcher.quoteReplacement(decoded);
        });
    }

    private static String codePoint(String digits, int radix, String original) {
        try {
            return Character.toString(Integer.parseInt(digits, radix));
        } catch (IllegalArgumentException _) {
            // Out-of-range or overflowing reference: keep the source text untouched.
            return original;
        }
    }

    /// Converts an HTML fragment to plain text: `<br>` becomes a newline, tags are dropped,
    /// entities decoded, and line padding from the page template removed.
    public static String toText(String fragment) {
        var text = BREAK.matcher(fragment).replaceAll("\n");
        text = TAG.matcher(text).replaceAll("");
        text = decodeEntities(text);
        text = LINE_PADDING.matcher(text).replaceAll("\n");
        text = BLANK_RUN.matcher(text).replaceAll(" ");
        return text.strip();
    }

    /// Inner HTML trimmed of the template's indentation, with markup kept.
    public static String trimFragment(String fragment) {
        return LINE_PADDING.matcher(fragment.strip()).replaceAll("\n");
    }
}
