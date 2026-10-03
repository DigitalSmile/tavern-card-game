package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.tools.dump.DumpCard;
import io.github.digitalsmile.gwent.tools.dump.LocalizedText;

import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/// Faction filter of plan section 5: Syndicate goes, together with any card whose text refers to
/// coins or other Syndicate-only mechanics. In the 14.x dump every such keyword occurs on
/// Syndicate cards only; the keyword and text checks are a safety net for future dumps.
public final class ExclusionRules {

    /// Keywords that only Syndicate cards use.
    public static final Set<String> EXCLUDED_KEYWORDS = Set.of(
            "coin", "tribute", "profit", "bounty", "fee", "gang", "intimidate", "insanity", "hoard", "vice");

    private static final Pattern COIN_TEXT = Pattern.compile("\\bcoins?\\b", Pattern.CASE_INSENSITIVE);

    private ExclusionRules() {
    }

    /// Why `card` is dropped, or empty if it stays.
    public static Optional<String> reason(DumpCard card) {
        if (DumpMapping.faction(card.attributes().faction()).isEmpty()) {
            return Optional.of("faction " + card.attributes().faction());
        }
        var secondary = card.attributes().factionSecondary();
        if (!secondary.isEmpty() && DumpMapping.faction(secondary).isEmpty()) {
            return Optional.of("secondary faction " + secondary);
        }
        var english = card.text("en").orElse(new LocalizedText("", "", "", "", "", ""));
        for (var keyword : DumpMapping.keywords(english.abilityHtml())) {
            if (EXCLUDED_KEYWORDS.contains(keyword)) {
                return Optional.of("keyword " + keyword);
            }
        }
        if (COIN_TEXT.matcher(english.ability()).find()) {
            return Optional.of("refers to coins");
        }
        return Optional.empty();
    }
}
