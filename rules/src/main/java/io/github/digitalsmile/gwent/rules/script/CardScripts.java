package io.github.digitalsmile.gwent.rules.script;

import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// Card scripts by card id. `:cards` provides the registry; the engine only looks scripts up.
@FunctionalInterface
public interface CardScripts {

    /// No card has a script: every card is a vanilla body (M1 behaviour).
    CardScripts NONE = _ -> Optional.empty();

    Optional<CardScript> find(int cardId);

    /// Zones outside the board that some script reacts from ([CardScript#zoneReactions]); the engine
    /// only looks for listeners there. Every reaction zone unless a registry knows better.
    default Set<Zone> reactionZones() {
        return CardScript.REACTION_ZONES;
    }

    static CardScripts of(Map<Integer, CardScript> scripts) {
        var copy = Map.copyOf(scripts);
        var zones = reactionZones(copy.values());
        return new CardScripts() {
            @Override
            public Optional<CardScript> find(int cardId) {
                return Optional.ofNullable(copy.get(cardId));
            }

            @Override
            public Set<Zone> reactionZones() {
                return zones;
            }
        };
    }

    /// The zones the given scripts react from.
    static Set<Zone> reactionZones(Iterable<CardScript> scripts) {
        var zones = EnumSet.noneOf(Zone.class);
        for (var script : scripts) {
            zones.addAll(script.zoneReactions().keySet());
        }
        return Set.copyOf(zones);
    }
}
