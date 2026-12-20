package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.card.CardMarks;
import io.github.digitalsmile.tavern.render.card.CardStatus;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkingTest {

    private static final CardLook LOOK = new CardLook(0x354A66, false, 1);

    @Test
    void theFacesGetThePowerItsToneTheArmorAndTheShield() {
        var boosted = view(1, 6, 2, List.of(Status.SHIELD));
        assertEquals(new CardMarks(6, CardMarks.Tone.BOOSTED, 2, true), Marking.marks(boosted, true));
        var damaged = view(2, 1, 0, List.of());
        assertEquals(new CardMarks(1, CardMarks.Tone.DAMAGED, 0, false), Marking.marks(damaged, true));
        assertEquals(new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, true), Marking.marks(boosted, false),
                "the simple style keeps the shield, the overlay paints the numbers");
        assertEquals(CardMarks.PLAIN, Marking.marks(new CardView(3, 1, Zone.HAND, Optional.empty()), true));
        var huge = view(4, 25, 0, List.of());
        assertEquals(25, Marking.marks(huge, true).power(), "past 20, the digit sheet writes it (ADR 0120)");
        var beyond = view(6, 1000, 0, List.of());
        assertEquals(CardMarks.NONE, Marking.marks(beyond, true).power(), "past 999, the overlay paints it");
        var special = new CardView(5, 0, Zone.MELEE, Optional.of(new CardView.Known("S", TestCards.special(9), 0, 0,
                List.of(), "")));
        assertEquals(CardMarks.NONE, Marking.marks(special, true).power());
    }

    @Test
    void theStatusesWithALookGoOnTheMarksAndTheOthersDoNot() {
        var cursed = view(1, 4, 0, List.of(Status.LOCK, Status.POISON, Status.ZEAL, Status.SPYING, Status.IMMUNITY));
        assertEquals(Set.of(CardStatus.LOCK, CardStatus.POISON, CardStatus.SPYING), Marking.marks(cursed, true).statuses());
        assertEquals(Set.of(CardStatus.LOCK, CardStatus.POISON, CardStatus.SPYING), Marking.marks(cursed, false).statuses(),
                "in either style");
        for (var status : Status.values()) {
            boolean looks = Marking.look(status).isPresent();
            assertEquals(!Set.of(Status.ZEAL, Status.IMMUNITY, Status.DEFENDER, Status.RUPTURE).contains(status), looks, status.name());
        }
    }

    @Test
    void cardsKeepTheirLookWhenNothingChanged() {
        var card = new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK);
        var plain = Marking.of(List.of(card), Map.of(), true);
        assertSame(card, plain.getFirst(), "no view, no marks");
        var marked = Marking.of(List.of(card), Map.of(1, view(1, 6, 0, List.of())), true).getFirst();
        assertEquals(6, marked.look().marks().power());
        assertEquals(card.placement(), marked.placement());
        var known = new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK, 777);
        assertEquals(777, Marking.of(List.of(known), Map.of(2, view(2, 6, 0, List.of())), true).getFirst().card(),
                "the card it is stays");
        assertTrue(Marking.powerOnFace(20, true));
        assertTrue(Marking.powerOnFace(21, true), "written from the digit sheet");
        assertFalse(Marking.powerOnFace(1000, true));
        assertFalse(Marking.armorOnFace(21, true));
        assertFalse(Marking.armorOnFace(3, false));
    }

    /// A unit of printed power 4 on the player's melee row.
    private static CardView view(int id, int power, int armor, List<Status> statuses) {
        return new CardView(id, 0, Zone.MELEE, Optional.of(new CardView.Known("C", TestCards.unit(10 + id, 4), power, armor,
                statuses, "")));
    }
}
