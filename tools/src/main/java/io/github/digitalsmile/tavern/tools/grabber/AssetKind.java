package io.github.digitalsmile.tavern.tools.grabber;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/// What the grabber can collect; selected with `--kinds`.
public enum AssetKind {
    /// Card pages per locale, written as `cards/{id}.json` with current attributes and texts.
    ATTRIBUTES,
    /// Card art at the largest size (`max`) in every requested format.
    ART,
    /// Animated premium art videos.
    PREMIUM,
    /// Voice lines per locale (file names come from the card pages).
    AUDIO,
    /// Frame set, icons and fonts referenced by the site stylesheets.
    UI,
    /// Faction card backs, one per faction of the selected cards.
    CARDBACK;

    public String cliName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static AssetKind fromCli(String name) {
        return valueOf(name.strip().toUpperCase(Locale.ROOT));
    }

    public static Set<String> cliNames() {
        return Arrays.stream(values()).map(AssetKind::cliName).collect(Collectors.toUnmodifiableSet());
    }

    /// Whether this kind needs the HTML card pages.
    public boolean needsPages() {
        return this == ATTRIBUTES || this == AUDIO || this == UI;
    }
}
