package io.github.digitalsmile.tavern.app.match.inspect;

import java.util.List;
import java.util.Objects;

/// Everything the inspect view says about one card on the table (ADR 0050), in the current language.
///
/// @param instanceId the card on the table
/// @param cardId     its card id, for its face
/// @param name       its name
/// @param kind       type, colour, faction and rarity in one line (`Unit · Gold · Neutral · legendary`)
/// @param categories its categories as the dump writes them (`Witcher`), empty without any
/// @param where      whose it is and where (`your melee`)
/// @param stats      the numbers drawn on its face
/// @param ability    its ability text, plain
/// @param abilityHtml its ability text with the dump's keyword spans, empty when the dump has none
///                   (the plain text stands in, ADR 0108)
/// @param keywords   what the keywords of its ability mean
/// @param effects    what is on it now: statuses, timers, boosts and damage, armor, charges
/// @param flavor     its flavour text, empty without any
public record CardDetails(int instanceId, int cardId, String name, String kind, String categories, String where,
                          Stats stats, String ability, String abilityHtml, List<Explained> keywords,
                          List<Explained> effects, String flavor) {

    /// The numbers on the face: a unit's power against its base, armor, the provision cost, and
    /// whether the Shield status is on it (ADR 0055).
    ///
    /// @param unit     whether it has power at all
    /// @param shielded whether it is shielded
    public record Stats(boolean unit, int power, int basePower, int armor, int provision, boolean shielded) {

        /// Above the printed value is positive (boosted), below negative (damaged).
        public int powerDelta() {
            return power - basePower;
        }
    }

    /// A title and what it means; either may be empty.
    public record Explained(String title, String text) {

        public Explained {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(text, "text");
        }
    }

    public CardDetails {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(categories, "categories");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(abilityHtml, "abilityHtml");
        keywords = List.copyOf(keywords);
        effects = List.copyOf(effects);
        Objects.requireNonNull(flavor, "flavor");
    }

    /// Details whose ability has no markup: shown from its plain text.
    public CardDetails(int instanceId, int cardId, String name, String kind, String categories, String where,
                       Stats stats, String ability, List<Explained> keywords, List<Explained> effects, String flavor) {
        this(instanceId, cardId, name, kind, categories, where, stats, ability, "", keywords, effects, flavor);
    }

    /// The ability in the parts the inspect view styles: the markup's when the dump has it, else the
    /// plain text's.
    public List<AbilityMarkup.Part> abilityParts() {
        return abilityHtml.isBlank() ? AbilityMarkup.plain(ability) : AbilityMarkup.parse(abilityHtml);
    }
}
