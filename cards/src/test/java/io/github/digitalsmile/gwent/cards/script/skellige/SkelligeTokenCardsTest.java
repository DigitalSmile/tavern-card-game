package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.HARALD_HOUNDSNOUT;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeCrimsonCurseCards.PRIMAL_SAVAGERY;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeLeaderCards.RAGE_OF_THE_SEA;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.CHAMPION_OF_SVALBLOD;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.HARALDS_PAL;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige tokens, made by the cards that spawn them. Ids: player 0's cards in the order added,
/// then player 1's, then the leaders; created cards follow.
class SkelligeTokenCardsTest {

    @Test
    void haraldsPalIsDoomedAndStrikesARandomEnemyWhenItDies() {
        // p0: 0 harald, 1 slash | p1: 2 (10) melee, 3 (10), 4; the Pals follow the leaders
        var state = Given.state().hand(0, card(HARALD_HOUNDSNOUT), card(GUTTING_SLASH)).melee(1, unit(2, 10))
                .hand(1, unit(3, 10), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        int pal = state.instanceCount() - 1;
        assertEquals(HARALDS_PAL, state.def(pal).id());
        assertTrue(state.hasStatus(pal, Status.DOOMED));
        play(state, 3, Row.MELEE);
        special(state, 1);
        choose(state, pal);
        assertEquals(Zone.BANISHED, state.zoneOf(pal), "Doomed");
        assertEquals(18, state.power(2) + state.power(3), "Deathwish: a random enemy unit takes 2");
    }

    @Test
    void deafeningSirenIsDoomed() {
        // p0: 0 slash | p1: 1 (5) melee, 2, 3; the Siren follows the leaders
        var state = Given.state().leader(0, card(RAGE_OF_THE_SEA)).hand(0, card(GUTTING_SLASH)).melee(1, unit(1, 5))
                .hand(1, unit(2, 1), unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        choose(state, new RowRef(1, Row.MELEE).code());
        int siren = state.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, state.def(siren).id());
        assertEquals(2, state.power(siren));
        special(state, 0);
        choose(state, siren);
        assertEquals(Zone.BANISHED, state.zoneOf(siren), "Doomed");
    }

    @Test
    void bearAbominationIsDoomed() {
        // p0: 0 savagery, 1 slash | p1: 2 (2) melee, 3, 4; the Bear follows the leaders
        var state = Given.state().hand(0, card(PRIMAL_SAVAGERY), card(GUTTING_SLASH)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        int bear = state.instanceCount() - 1;
        assertEquals(BEAR_ABOMINATION, state.def(bear).id());
        assertTrue(state.hasStatus(bear, Status.DOOMED));
        play(state, 3, Row.MELEE);
        state.setPower(bear, 4);
        special(state, 1);
        choose(state, bear);
        assertEquals(Zone.BANISHED, state.zoneOf(bear), "Doomed");
    }

    @Test
    void championOfSvalbloodDestroysAnAllyThenHealsItself() {
        // p0: 0 champion melee, 1 (3) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(CHAMPION_OF_SVALBLOD), unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 5);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(12, state.power(0), "Healed");
    }
}
