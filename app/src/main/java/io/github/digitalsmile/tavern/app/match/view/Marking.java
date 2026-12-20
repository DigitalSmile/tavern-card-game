package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.render.card.CardMarks;
import io.github.digitalsmile.tavern.render.card.CardStatus;
import io.github.digitalsmile.tavern.render.face.NumberSheet;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// Puts what play has done to each card on its look (ADR 0053): its statuses that show on its surface
/// always (ADR 0068), and the power and armor in the card database's digits when the faces draw numbers (the
/// artwork style with a number sheet), at their values in the views shown now, so they change on the
/// presenter's beats.
public final class Marking {

    /// The largest power a face draws: the number sheet's cells up to 20, the digit sheet's three
    /// digits above them (ADR 0120).
    public static final int WRITTEN = 999;

    private Marking() {
    }

    /// `cards` with marks from `views`; `numbers` when the faces draw the power and armor.
    public static List<SceneCard> of(List<SceneCard> cards, Map<Integer, CardView> views, boolean numbers) {
        var out = new ArrayList<SceneCard>(cards.size());
        for (var card : cards) {
            var view = views.get(card.key());
            var marks = view == null ? CardMarks.PLAIN : marks(view, numbers);
            out.add(marks.equals(card.look().marks()) ? card
                    : card.withLook(card.look().marks(marks)));
        }
        return out;
    }

    /// The marks of `view`: hidden cards have none.
    public static CardMarks marks(CardView view, boolean numbers) {
        if (view.hidden()) {
            return CardMarks.PLAIN;
        }
        var card = view.card().orElseThrow();
        var statuses = statuses(card.statuses());
        if (!numbers) {
            return new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, statuses);
        }
        int power = card.def().type() == CardType.UNIT && card.power() <= WRITTEN ? card.power() : CardMarks.NONE;
        int armor = card.armor() <= NumberSheet.LARGEST ? card.armor() : 0;
        return new CardMarks(power, CardMarks.Tone.of(card.powerDelta()), armor, statuses);
    }

    /// The statuses of `statuses` that show on a card's surface (design system 6.3); Zeal, Immunity
    /// and Defender have no look.
    public static Set<CardStatus> statuses(Collection<Status> statuses) {
        var out = EnumSet.noneOf(CardStatus.class);
        for (var status : statuses) {
            look(status).ifPresent(out::add);
        }
        return out;
    }

    /// How `status` shows on a card, if it does.
    static Optional<CardStatus> look(Status status) {
        return Optional.ofNullable(switch (status) {
            case SHIELD -> CardStatus.SHIELD;
            case LOCK -> CardStatus.LOCK;
            case POISON -> CardStatus.POISON;
            case VEIL -> CardStatus.VEIL;
            case DOOMED -> CardStatus.DOOMED;
            case SPYING -> CardStatus.SPYING;
            case RESILIENCE -> CardStatus.RESILIENCE;
            case ZEAL, IMMUNITY, DEFENDER, RUPTURE -> null;
        });
    }

    /// Whether the face draws a power of `power`, so the overlay leaves it out.
    public static boolean powerOnFace(int power, boolean numbers) {
        return numbers && power <= WRITTEN;
    }

    /// Whether the face draws an armor of `armor`, so the overlay leaves it out.
    public static boolean armorOnFace(int armor, boolean numbers) {
        return numbers && armor <= NumberSheet.LARGEST;
    }
}
