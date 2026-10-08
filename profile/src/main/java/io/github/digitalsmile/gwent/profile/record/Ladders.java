package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.EnumMap;
import java.util.Map;

/// The Record's ladders (game-flow 4.1): each Mode's total, Classic per faction, and each Mode's
/// Rating. The multiplayer rating and finished Runs come with their milestones.
///
/// @param modes   the total of each Mode
/// @param classic Classic per faction of the player's deck
/// @param ratings the Rating of each Mode
public record Ladders(Map<Mode, Standing> modes, Map<Faction, Standing> classic, Map<Mode, Rating> ratings) {

    /// Nothing booked: every Rating at its start.
    public static final Ladders EMPTY = new Ladders(Map.of(), Map.of(), Map.of());

    public Ladders {
        modes = modes.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(modes));
        classic = classic.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(classic));
        ratings = ratings.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(ratings));
    }

    public Standing of(Mode mode) {
        return modes.getOrDefault(mode, Standing.EMPTY);
    }

    public Standing classic(Faction faction) {
        return classic.getOrDefault(faction, Standing.EMPTY);
    }

    public Rating rating(Mode mode) {
        return ratings.getOrDefault(mode, Rating.START);
    }

    /// These ladders with a Match of `points` booked in `mode` with a deck of `faction`, the Mode's
    /// Rating now `rating`.
    public Ladders book(Mode mode, Faction faction, int points, boolean won, Rating rating) {
        var nextModes = new EnumMap<Mode, Standing>(Mode.class);
        nextModes.putAll(modes);
        nextModes.put(mode, of(mode).plus(points, won));
        var nextClassic = new EnumMap<Faction, Standing>(Faction.class);
        nextClassic.putAll(classic);
        if (mode == Mode.CLASSIC) {
            nextClassic.put(faction, classic(faction).plus(points, won));
        }
        var nextRatings = new EnumMap<Mode, Rating>(Mode.class);
        nextRatings.putAll(ratings);
        nextRatings.put(mode, rating);
        return new Ladders(nextModes, nextClassic, nextRatings);
    }
}
