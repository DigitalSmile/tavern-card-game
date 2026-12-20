package io.github.digitalsmile.tavern.host.clock;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeoutTest {

    private final Pcg32 random = Pcg32.seeded(1);

    @Test
    void theMulliganKeepsTheHand() {
        assertEquals(new EndMulligan(), Timeout.action(List.of(new Mulligan(3), new EndMulligan(), new Mulligan(4)), random));
    }

    @Test
    void aChoiceTakesARandomOption() {
        var options = List.<Action>of(new Choose(List.of(1)), new Choose(List.of(2)), new Choose(List.of(3)));
        var picked = new HashSet<Action>();
        for (int i = 0; i < 100; i++) {
            picked.add(Timeout.action(options, random));
        }
        assertEquals(new HashSet<>(options), picked);
    }

    @Test
    void afterTheCardTheTurnEnds() {
        assertEquals(new EndTurn(), Timeout.action(List.of(new UseOrder(5), new EndTurn()), random));
    }

    @Test
    void otherwiseARandomCardIsPlayed() {
        var legal = List.<Action>of(new UseOrder(5), new PlayCard(1, Row.MELEE, 0), new PlaySpecial(2), new Pass());
        var picked = new HashSet<Action>();
        for (int i = 0; i < 100; i++) {
            picked.add(Timeout.action(legal, random));
        }
        assertEquals(new HashSet<>(List.of(legal.get(1), legal.get(2))), picked);
    }

    @Test
    void withNoCardToPlayThePlayerPasses() {
        assertEquals(new Pass(), Timeout.action(List.of(new UseOrder(5), new Pass()), random));
        assertThrows(IllegalArgumentException.class, () -> Timeout.action(List.of(), random));
    }

    @Test
    void theSameRandomPicksTheSame() {
        var legal = List.<Action>of(new PlayCard(1, Row.MELEE, 0), new PlayCard(1, Row.RANGED, 0), new PlaySpecial(2));
        var one = Pcg32.seeded(9);
        var two = Pcg32.seeded(9);
        for (int i = 0; i < 20; i++) {
            assertEquals(Timeout.action(legal, one), Timeout.action(legal, two));
        }
        assertTrue(legal.contains(Timeout.action(legal, one)));
    }
}
