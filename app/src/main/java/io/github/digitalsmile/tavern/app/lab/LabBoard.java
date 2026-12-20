package io.github.digitalsmile.tavern.app.lab;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;

import java.util.ArrayList;
import java.util.List;

/// The VFX lab's test board (ADR 0071): the card it plays among plain cards, as at a match's middle.
/// The card lies in the middle of the player's melee row, or in the player's leader slot for a
/// leader's ability; plain cards fill both melee rows and the ranged rows.
public final class LabBoard {

    /// The scene key of the card the lab plays.
    public static final int SUBJECT = 0;
    /// The plain cards' tints: muted greys, so the card the lab plays stands out.
    private static final int[] TINTS = {0x4A4540, 0x3F3B36, 0x524B44, 0x45403A};

    private LabBoard() {
    }

    /// The board for `look`, the card the lab plays, at `moment`.
    public static List<SceneCard> cards(CardLook look, int card, CardMoment moment) {
        var out = new ArrayList<SceneCard>();
        int key = SUBJECT + 1;
        boolean leader = moment == CardMoment.LEADER;
        for (var lane : List.of(Lane.OPPONENT_RANGED, Lane.OPPONENT_MELEE, Lane.PLAYER_MELEE, Lane.PLAYER_RANGED)) {
            int count = lane == Lane.PLAYER_MELEE ? 4 : lane == Lane.OPPONENT_MELEE ? 3 : 2;
            for (int i = 0; i < count; i++) {
                if (lane == Lane.PLAYER_MELEE && i == count / 2 && !leader) {
                    out.add(new SceneCard(SUBJECT, Placement.in(lane), look, card));
                }
                out.add(new SceneCard(key, Placement.in(lane), new CardLook(TINTS[key % TINTS.length], false, key)));
                key++;
            }
        }
        if (leader) {
            out.add(new SceneCard(SUBJECT, Placement.at(BoardLayout.leader(true)), look, card));
        }
        return out;
    }
}
