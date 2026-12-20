package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.sim.demo.DemoDecks;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardViewTest {

    @Test
    void showsOwnHandAndBothBoardsButNotTheOpponentsHand() {
        // given: both players keep their hands and the first player plays a card
        var engine = new Engine();
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 4, DemoDecks.northernRealms(),
                DemoDecks.nilfgaard())).state();
        engine.apply(state, new EndMulligan());
        engine.apply(state, new EndMulligan());
        int player = state.activePlayer();
        int card = state.cardAt(player, Zone.HAND, 0);
        engine.apply(state, new PlayCard(card, Row.RANGED, 0));
        var view = new BoardView(DemoDecks::name, List.of("You", "Opponent"));
        // when
        var text = view.render(state, 0);
        // then
        String played = DemoDecks.name(state.def(card).id()) + " " + state.power(card);
        assertTrue(text.contains("1:" + played), text);
        assertTrue(text.contains("Hand:  1) "), text);
        String ownHand = text.substring(text.indexOf("Hand:"));
        assertTrue(ownHand.contains(DemoDecks.name(state.def(state.cardAt(0, Zone.HAND, 0)).id())));
        for (int id : state.cards(1, Zone.HAND)) {
            // Nilfgaard names never occur on the Northern Realms side, so any hit would be a leak
            String name = DemoDecks.name(state.def(id).id());
            boolean onBoard = Arrays.stream(state.cards(1, Zone.MELEE))
                    .anyMatch(b -> DemoDecks.name(state.def(b).id()).equals(name))
                    || Arrays.stream(state.cards(1, Zone.RANGED))
                    .anyMatch(b -> DemoDecks.name(state.def(b).id()).equals(name));
            assertTrue(onBoard || !text.contains(name), "opponent hand card revealed: " + name);
        }
        assertFalse(text.contains("[passed]"), text);
    }

    @Test
    void showsTheCounterOfABoardCard() {
        var state = Given.state().melee(0, TestCards.unit(1, 3)).hand(1, TestCards.unit(2, 1)).build();
        var view = new BoardView(id -> "Mage" + id, List.of("You", "Opponent"));
        assertEquals("Mage1 3", view.card(state, 0));
        state.setCounter(0, 2);
        assertEquals("Mage1 3 [Counter 2]", view.card(state, 0));
        state.addCategory(0, "Cultist");
        state.setInfusions(0, 1);
        assertEquals("Mage1 3 [Infused +Cultist,Counter 2]", view.card(state, 0));
    }

    @Test
    void showsTheLeaderAbilitysChargesCooldownAndBlessing() {
        var state = Given.state().hand(0, TestCards.unit(1, 3)).hand(1, TestCards.unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        var view = new BoardView(id -> "Card" + id, List.of("You", "Opponent"));
        assertTrue(view.render(state, 0).contains("leader Card100 (1)\n"), view.render(state, 0));
        state.setCooldown(leader, 8);
        state.setInfusions(leader, 1);
        assertTrue(view.render(state, 0).contains("leader Card100 (1) [Cooldown 8,Infused]"), view.render(state, 0));
    }
}
