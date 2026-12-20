package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;

import java.util.Map;
import java.util.Objects;

/// How the scene goes from its cards to new ones (ADR 0044), given to `BoardScene.cards(cards, motion)`:
///
/// - a card still there whose place changed travels to it: along `travel`, or with an arc and
///   `slam` when it leaves a hand for a row (a play);
/// - a new card enters from its pile in `entrances` (a draw), else pops in at its place (a spawn);
/// - a card gone flies to its pile in `exits` (to the graveyard, back into the deck), else
///   shrinks away (banished).
///
/// @param tokens     durations and easings
/// @param entrances  new cards that come from a pile
/// @param exits      gone cards that go to a pile
/// @param delays     seconds to wait before a card starts moving (a deal's stagger)
public record Motion(MotionTokens tokens, Map<Integer, Pile> entrances, Map<Integer, Pile> exits,
                     Map<Integer, Double> delays) {

    public Motion {
        Objects.requireNonNull(tokens, "tokens");
        entrances = Map.copyOf(entrances);
        exits = Map.copyOf(exits);
        delays = Map.copyOf(delays);
    }

    /// Plain moves: every new card pops in, every gone card shrinks away.
    public static Motion of(MotionTokens tokens) {
        return new Motion(tokens, Map.of(), Map.of(), Map.of());
    }

    public double delay(int key) {
        return delays.getOrDefault(key, 0.0);
    }

}
