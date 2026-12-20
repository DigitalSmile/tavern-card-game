package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.EnumMap;
import java.util.List;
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

    /// These ladders with `mode`'s Rating now `rating`, nothing booked.
    public Ladders withRating(Mode mode, Rating rating) {
        var nextRatings = new EnumMap<Mode, Rating>(Mode.class);
        nextRatings.putAll(ratings);
        nextRatings.put(mode, rating);
        return new Ladders(modes, classic, nextRatings);
    }

    /// These ladders with a finished Tournament Run of `mode` booked (game-flow 4.1, ADR 0168): each of its
    /// Matches on the Mode's total and, in Classic, on its deck's faction, and its Cup bonuses on the total.
    /// The Rating moved with each Match already.
    public Ladders bookRun(Mode mode, List<RunMatch> matches, int bonus) {
        var nextModes = new EnumMap<Mode, Standing>(Mode.class);
        nextModes.putAll(modes);
        var nextClassic = new EnumMap<Faction, Standing>(Faction.class);
        nextClassic.putAll(classic);
        var total = of(mode);
        for (var match : matches) {
            total = total.plus(match.points(), match.won());
            if (mode == Mode.CLASSIC) {
                nextClassic.put(match.faction(), nextClassic.getOrDefault(match.faction(), Standing.EMPTY)
                        .plus(match.points(), match.won()));
            }
        }
        nextModes.put(mode, total.plusBonus(bonus));
        return new Ladders(nextModes, nextClassic, ratings);
    }
}
