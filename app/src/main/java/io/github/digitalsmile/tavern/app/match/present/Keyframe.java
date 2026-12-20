package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/// The table as it is shown from `at` seconds into a [Timeline] on (ADR 0044): the scene's cards,
/// the numbers over them, and where the cards that appear or go now come from or go to; the board's
/// numbers, and what it announces now (ADR 0046).
///
/// @param at        seconds from the timeline's start
/// @param cards     the scene cards from this keyframe on
/// @param views     what the HUD and the card numbers show of them
/// @param entrances cards that appear now and come from a pile (a draw)
/// @param exits     cards that go now and go to a pile (destroyed, back into the deck)
/// @param board     the scoreboard from this keyframe on: crowns, plaques, the coin, the piles
/// @param cues      what fires now, in order
/// @param effects   what plays on its cards now (ADR 0063), in order
public record Keyframe(double at, List<SceneCard> cards, Map<Integer, CardView> views, Map<Integer, Pile> entrances,
                       Map<Integer, Pile> exits, Scoreboard board, List<Cue> cues, List<VfxCue> effects) {

    public Keyframe {
        cards = List.copyOf(cards);
        views = Map.copyOf(views);
        entrances = Map.copyOf(entrances);
        exits = Map.copyOf(exits);
        Objects.requireNonNull(board, "board");
        cues = List.copyOf(cues);
        effects = List.copyOf(effects);
    }

    /// A keyframe that plays no effect.
    public Keyframe(double at, List<SceneCard> cards, Map<Integer, CardView> views, Map<Integer, Pile> entrances,
                    Map<Integer, Pile> exits, Scoreboard board, List<Cue> cues) {
        this(at, cards, views, entrances, exits, board, cues, List.of());
    }
}
