package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// Card scripts by card id. `:cards` provides the registry; the engine only looks scripts up,
/// through a [ScriptTable] it builds from [#byCardId()] once.
public interface CardScripts {

    /// No card has a script: every unit is a vanilla body and no special is playable.
    CardScripts NONE = of(Map.of());

    /// Every script, by card id. Must not change after the engine is built.
    Map<Integer, CardScript> byCardId();

    default Optional<CardScript> find(int cardId) {
        return Optional.ofNullable(byCardId().get(cardId));
    }

    /// Most infusions a match can know: a card's infusions are a bit mask (`GameState.infusions`).
    int MAX_INFUSIONS = Integer.SIZE;

    /// Infused abilities by infusion id (`0 ..< MAX_INFUSIONS`): what an `Infuse` effect adds to a
    /// card. Their abilities run with the infused card as `ctx.self()`; they may react, act at turn
    /// end, on Deathwish, after the card is played or summoned and after its Order (a leader
    /// ability's blessing, ADR 0020), but ask no questions. None by default.
    default Map<Integer, CardScript> infusions() {
        return Map.of();
    }

    /// Zones outside the board that some script reacts from ([CardScript#zoneReactions]); the engine
    /// only looks for listeners there.
    default Set<Zone> reactionZones() {
        return reactionZones(byCardId().values());
    }

    static CardScripts of(Map<Integer, CardScript> scripts) {
        return of(scripts, Map.of());
    }

    /// Scripts and infusions.
    ///
    /// @throws IllegalArgumentException if an infusion id is outside `0 ..< MAX_INFUSIONS`
    static CardScripts of(Map<Integer, CardScript> scripts, Map<Integer, CardScript> infusions) {
        var copy = Map.copyOf(scripts);
        var infused = Map.copyOf(infusions);
        infused.keySet().forEach(CardScripts::checkInfusion);
        var zones = reactionZones(copy.values());
        return new CardScripts() {
            @Override
            public Map<Integer, CardScript> byCardId() {
                return copy;
            }

            @Override
            public Map<Integer, CardScript> infusions() {
                return infused;
            }

            @Override
            public Set<Zone> reactionZones() {
                return zones;
            }
        };
    }

    /// @throws IllegalArgumentException if `id` is not a valid infusion id
    static void checkInfusion(int id) {
        if (id < 0 || id >= MAX_INFUSIONS) {
            throw new IllegalArgumentException("infusion id " + id + " outside 0.." + (MAX_INFUSIONS - 1));
        }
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
