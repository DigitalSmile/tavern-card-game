package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.util.Objects;
import java.util.Set;

/// How a Cup is played (game-flow 7.3): its field's size and who fills it, knockout or league, and its
/// Series. A knockout's field is 4, 8 or 16 entrants, the player among them; a league's is 4, 6 or 8 (ADR 0188:
/// game-flow's scenarios 3 and 5 play a league of six, and its multiplayer format a league of 3 to 8).
///
/// @param field   the entrants, the player included
/// @param rule    who the other entrants are
/// @param bracket knockout or league
/// @param format  every Series of the Cup
public record CupRules(int field, FieldRule rule, BracketKind bracket, SeriesFormat format) {

    /// The fields a knockout may have.
    public static final Set<Integer> FIELDS = Set.of(4, 8, 16);
    /// The fields a league may have: an even number, so nobody sits a round out (the circle method without byes).
    public static final Set<Integer> LEAGUE_FIELDS = Set.of(4, 6, 8);

    public CupRules {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(bracket, "bracket");
        Objects.requireNonNull(format, "format");
        check(field, bracket);
        if (rule instanceof FieldRule.HandPicked(var characters) && characters.size() != field - 1) {
            throw new IllegalArgumentException("a field of " + field + " needs " + (field - 1) + " Characters, not "
                    + characters.size());
        }
    }

    /// Whether a Cup of `bracket` may have a field of `field`.
    public static boolean fits(int field, BracketKind bracket) {
        return (bracket == BracketKind.LEAGUE ? LEAGUE_FIELDS : FIELDS).contains(field);
    }

    /// Checks that a Cup of `bracket` may have a field of `field`.
    ///
    /// @throws IllegalArgumentException when it may not
    static void check(int field, BracketKind bracket) {
        if (!fits(field, bracket)) {
            throw new IllegalArgumentException(bracket == BracketKind.LEAGUE ? "a league of 4, 6 or 8, not " + field
                    : "a knockout of 4, 8 or 16, not " + field);
        }
    }
}
