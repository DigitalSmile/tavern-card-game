package io.github.digitalsmile.tavern.net.lobby.series;

import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;

/// A deck of a Lineup as the Series shows it once the Deck phase is over (ADR 0200): its id, which the
/// Bans and picks name, its name and its Home faction. The cards stay hidden until it is played.
public record DeckLabel(String id, String name, Faction faction) {

    public DeckLabel {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(faction, "faction");
    }

    public static DeckLabel of(PredefinedDeck deck) {
        return new DeckLabel(deck.id(), deck.name(PredefinedDeck.ENGLISH), deck.faction());
    }
}
