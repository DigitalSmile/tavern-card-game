package io.github.digitalsmile.tavern.cards.dump;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.regex.Pattern;

/// Maps the dump's spelling of attributes onto the rules vocabulary.
public final class DumpMapping {

    /// The dump's set of tokens: cards created by other cards, never collected.
    public static final String TOKEN_SET = "NonOwnable";

    private static final Pattern KEYWORD_SPAN = Pattern.compile("class=\"keyword ([\\w-]+)\"");

    private DumpMapping() {
    }

    /// Empty for Syndicate, which is out of scope (plan section 1).
    public static Optional<Faction> faction(String dump) {
        return switch (dump) {
            case "Northern Realms" -> Optional.of(Faction.NORTHERN_REALMS);
            case "Nilfgaard" -> Optional.of(Faction.NILFGAARD);
            case "Monster" -> Optional.of(Faction.MONSTERS);
            case "Skellige" -> Optional.of(Faction.SKELLIGE);
            case "Scoiatael" -> Optional.of(Faction.SCOIATAEL);
            case "Neutral" -> Optional.of(Faction.NEUTRAL);
            case "Syndicate" -> Optional.empty();
            default -> throw new IllegalArgumentException("unknown faction '" + dump + "'");
        };
    }

    public static CardType type(String dump) {
        return switch (dump) {
            case "Unit" -> CardType.UNIT;
            case "Special" -> CardType.SPECIAL;
            case "Artifact" -> CardType.ARTIFACT;
            case "Stratagem" -> CardType.STRATAGEM;
            case "Ability" -> CardType.LEADER_ABILITY;
            default -> throw new IllegalArgumentException("unknown card type '" + dump + "'");
        };
    }

    public static CardColor color(String dump) {
        return CardColor.valueOf(dump.strip().toUpperCase(Locale.ROOT));
    }

    public static Rarity rarity(String dump) {
        return Rarity.valueOf(dump.strip().toUpperCase(Locale.ROOT));
    }

    /// Categories from the English text, e.g. `"Soldier, Cintra"` → `[Soldier, Cintra]`.
    public static List<String> categories(String english) {
        return Arrays.stream(english.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /// Keyword keys from the ability markup, lower-cased (the dump mixes `Deploy` and `deploy`).
    public static SequencedSet<String> keywords(String abilityHtml) {
        var keywords = new LinkedHashSet<String>();
        var m = KEYWORD_SPAN.matcher(abilityHtml);
        while (m.find()) {
            keywords.add(m.group(1).toLowerCase(Locale.ROOT));
        }
        return keywords;
    }
}
