package io.github.digitalsmile.gwent.app.match.present;

import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.scene.SceneCard;

import java.util.List;
import java.util.Map;

/// The table as it is shown from `at` seconds into a [Timeline] on (ADR 0044): the scene's cards,
/// the numbers over them, and where the cards that appear or go now come from or go to.
///
/// @param at        seconds from the timeline's start
/// @param cards     the scene cards from this keyframe on
/// @param views     what the HUD and the card numbers show of them
/// @param entrances cards that appear now and come from a pile (a draw)
/// @param exits     cards that go now and go to a pile (destroyed, back into the deck)
public record Keyframe(double at, List<SceneCard> cards, Map<Integer, CardView> views, Map<Integer, Pile> entrances,
                       Map<Integer, Pile> exits) {

    public Keyframe {
        cards = List.copyOf(cards);
        views = Map.copyOf(views);
        entrances = Map.copyOf(entrances);
        exits = Map.copyOf(exits);
    }
}
