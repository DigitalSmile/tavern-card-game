package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.List;
import java.util.Objects;

/// One card of a pool and its premium video (ADR 0146).
///
/// @param card        the card's id
/// @param faction     its faction
/// @param name        its English name
/// @param state       where its video stands
/// @param placeholder whether its static art is a faction card back, so its still comes from the
///                    video's poster (ADR 0025)
/// @param missing     the files the bake names and the disk lacks, relative to the bake (for
///                    [PremiumState#INCOMPLETE])
public record CardPremium(int card, Faction faction, String name, PremiumState state, boolean placeholder,
                          List<String> missing) {

    public CardPremium {
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(state, "state");
        missing = List.copyOf(missing);
    }

    /// `id name`, as the report lists a card.
    public String line() {
        return card + " " + name;
    }
}
