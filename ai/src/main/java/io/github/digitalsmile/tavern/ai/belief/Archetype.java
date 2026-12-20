package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.List;
import java.util.Objects;

/// A deck a Character knows of: its faction, its leader ability and its cards, one entry per copy.
///
/// @param faction its leader ability's faction
/// @param leader  the leader ability's card id
/// @param cards   the main cards
public record Archetype(Faction faction, int leader, List<CardDef> cards) {

    public Archetype {
        Objects.requireNonNull(faction, "faction");
        cards = List.copyOf(cards);
    }
}
