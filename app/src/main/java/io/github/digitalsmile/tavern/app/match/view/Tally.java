package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.EnumMap;
import java.util.Map;

/// The numbers the cards on the table add up to (ADR 0046): each row's power, as the rules score it
/// (the units' power on the row), and each hand's size. Summed from the views a keyframe shows, so
/// a total changes on the beat its card's number does.
///
/// @param rows  power per row lane; every row is present
/// @param hands cards per hand lane; both hands are present
public record Tally(Map<Lane, Integer> rows, Map<Lane, Integer> hands) {

    public Tally {
        rows = Map.copyOf(rows);
        hands = Map.copyOf(hands);
    }

    /// The tally of `views`, seen from `viewer`.
    public static Tally of(Map<Integer, CardView> views, int viewer) {
        var rows = new EnumMap<Lane, Integer>(Lane.class);
        var hands = new EnumMap<Lane, Integer>(Lane.class);
        for (var lane : Lane.values()) {
            (lane.isRow() ? rows : hands).put(lane, 0);
        }
        for (var view : views.values()) {
            MatchProjection.lane(view.zone(), view.side(), viewer).ifPresent(lane -> {
                if (!lane.isRow()) {
                    hands.merge(lane, 1, Integer::sum);
                } else if (view.card().isPresent() && view.card().get().def().type() == CardType.UNIT) {
                    rows.merge(lane, view.card().get().power(), Integer::sum);
                }
            });
        }
        return new Tally(rows, hands);
    }

    /// A row's power.
    public int row(Lane lane) {
        return rows.getOrDefault(lane, 0);
    }

    /// A seat's score: the power of both its rows.
    public int total(TableSide seat) {
        return seat == TableSide.PLAYER
                ? row(Lane.PLAYER_MELEE) + row(Lane.PLAYER_RANGED)
                : row(Lane.OPPONENT_MELEE) + row(Lane.OPPONENT_RANGED);
    }

    /// A seat's hand size.
    public int hand(TableSide seat) {
        return hands.getOrDefault(seat == TableSide.PLAYER ? Lane.PLAYER_HAND : Lane.OPPONENT_HAND, 0);
    }
}
