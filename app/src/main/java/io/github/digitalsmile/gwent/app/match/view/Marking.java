package io.github.digitalsmile.gwent.app.match.view;

import io.github.digitalsmile.gwent.render.card.CardMarks;
import io.github.digitalsmile.gwent.render.face.NumberSheet;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/// Puts what play has done to each card on its look (ADR 0053): the Shield status always, and the
/// power and armor in gwent.one's digits when the faces draw numbers (the artwork style with a number
/// sheet), at their values in the views shown now, so they change on the presenter's beats.
public final class Marking {

    private Marking() {
    }

    /// `cards` with marks from `views`; `numbers` when the faces draw the power and armor.
    public static List<SceneCard> of(List<SceneCard> cards, Map<Integer, CardView> views, boolean numbers) {
        var out = new ArrayList<SceneCard>(cards.size());
        for (var card : cards) {
            var view = views.get(card.key());
            var marks = view == null ? CardMarks.PLAIN : marks(view, numbers);
            out.add(marks.equals(card.look().marks()) ? card
                    : new SceneCard(card.key(), card.placement(), card.look().marks(marks)));
        }
        return out;
    }

    /// The marks of `view`: hidden cards have none.
    public static CardMarks marks(CardView view, boolean numbers) {
        if (view.hidden()) {
            return CardMarks.PLAIN;
        }
        var card = view.card().orElseThrow();
        boolean shield = card.statuses().contains(Status.SHIELD);
        if (!numbers) {
            return new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, shield);
        }
        int power = card.def().type() == CardType.UNIT && card.power() <= NumberSheet.LARGEST ? card.power() : CardMarks.NONE;
        int armor = card.armor() <= NumberSheet.LARGEST ? card.armor() : 0;
        return new CardMarks(power, CardMarks.Tone.of(card.powerDelta()), armor, shield);
    }

    /// Whether the face draws a power of `power`, so the overlay leaves it out.
    public static boolean powerOnFace(int power, boolean numbers) {
        return numbers && power <= NumberSheet.LARGEST;
    }

    /// Whether the face draws an armor of `armor`, so the overlay leaves it out.
    public static boolean armorOnFace(int armor, boolean numbers) {
        return numbers && armor <= NumberSheet.LARGEST;
    }
}
