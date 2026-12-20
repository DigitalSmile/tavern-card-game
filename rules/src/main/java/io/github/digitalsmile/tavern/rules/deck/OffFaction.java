package io.github.digitalsmile.tavern.rules.deck;

import java.util.Locale;

/// How a deck may mix factions (game-flow 3.2, ADR 0180): the `off-faction` rule setting. An Off-faction card
/// belongs to neither the deck's Home faction (its leader ability's) nor Neutral.
public enum OffFaction {
    /// Any card from any faction, at no cost: Modern's default.
    FREE,
    /// At most [#LIMIT] Off-faction cards, each costing [#COST] provision more.
    LIMITED,
    /// One faction plus Neutral, as in the original: Classic's.
    NONE;

    /// The most Off-faction cards `limited` allows.
    public static final int LIMIT = 6;
    /// What `limited` adds to each Off-faction card's provision cost.
    public static final int COST = 1;

    /// `FREE` → `free`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// The value of `word`.
    ///
    /// @throws IllegalArgumentException when no value has it
    public static OffFaction parse(String word) {
        for (var value : values()) {
            if (value.word().equals(word)) {
                return value;
            }
        }
        throw new IllegalArgumentException("no off-faction value '" + word + "'");
    }
}
