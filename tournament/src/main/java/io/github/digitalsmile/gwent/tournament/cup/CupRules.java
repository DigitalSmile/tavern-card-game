package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.util.Objects;
import java.util.Set;

/// How a Cup is played (game-flow 7.3): its field's size and who fills it, knockout or league, and its
/// Series. A field is 4, 8 or 16 entrants, the player among them; a league is at most 8.
///
/// @param field   the entrants, the player included
/// @param rule    who the other entrants are
/// @param bracket knockout or league
/// @param format  every Series of the Cup
public record CupRules(int field, FieldRule rule, BracketKind bracket, SeriesFormat format) {

    /// The fields a Cup may have.
    public static final Set<Integer> FIELDS = Set.of(4, 8, 16);
    /// The largest league.
    public static final int MAX_LEAGUE = 8;

    public CupRules {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(bracket, "bracket");
        Objects.requireNonNull(format, "format");
        if (!FIELDS.contains(field)) {
            throw new IllegalArgumentException("a field of 4, 8 or 16, not " + field);
        }
        if (bracket == BracketKind.LEAGUE && field > MAX_LEAGUE) {
            throw new IllegalArgumentException("a league of at most " + MAX_LEAGUE + ", not " + field);
        }
        if (rule instanceof FieldRule.HandPicked(var characters) && characters.size() != field - 1) {
            throw new IllegalArgumentException("a field of " + field + " needs " + (field - 1) + " Characters, not "
                    + characters.size());
        }
    }
}
