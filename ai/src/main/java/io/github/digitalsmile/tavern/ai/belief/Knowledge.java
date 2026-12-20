package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/// The decks a Character knows of, by faction (game-flow 2.3: a belief samples from them): in
/// Classic, the Predefined decks of the deck pool.
public final class Knowledge {

    /// Knows no deck: a belief that needs one deals what is really left instead.
    public static final Knowledge NONE = new Knowledge(Map.of());

    private final Map<Faction, List<Archetype>> decks;
    private final Map<Faction, List<CardDef>> pools;

    private Knowledge(Map<Faction, List<Archetype>> decks) {
        this.decks = new EnumMap<>(Faction.class);
        this.pools = new EnumMap<>(Faction.class);
        decks.forEach((faction, list) -> {
            this.decks.put(faction, List.copyOf(list));
            var pool = new ArrayList<CardDef>();
            list.forEach(deck -> pool.addAll(deck.cards()));
            this.pools.put(faction, List.copyOf(pool));
        });
    }

    /// Knows `decks`.
    public static Knowledge of(Map<Faction, List<Archetype>> decks) {
        return new Knowledge(decks);
    }

    /// The decks of `faction`; none for a faction it does not know.
    public List<Archetype> decks(Faction faction) {
        return decks.getOrDefault(faction, List.of());
    }

    /// Every card of `faction`'s decks, one entry per copy in each deck: a card most decks play
    /// weighs most.
    public List<CardDef> pool(Faction faction) {
        return pools.getOrDefault(faction, List.of());
    }
}
