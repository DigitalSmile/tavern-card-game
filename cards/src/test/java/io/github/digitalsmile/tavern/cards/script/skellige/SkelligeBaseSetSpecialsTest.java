package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetFixtures.neutral;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.DJENGE_FRETT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige base set's specials beyond the starter deck.
/// Ids: player 0's cards in the order added, then player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeBaseSetSpecialsTest {

    private static final String BEAST = "Beast";
    private static final String HUMAN = "Human";

    @Test
    void freyasBlessingPlaysABronzeNonNeutralUnitFromTheGraveyardDoomed() {
        // p0: 0 blessing, 1, graveyard 2 warrior, 3 djenge, 4 neutral | p1: 5 (5) melee, 6
        var state = Given.state().hand(0, card(FREYAS_BLESSING), unit(1, 1))
                .graveyard(0, card(AN_CRAITE_WARRIOR), card(DJENGE_FRETT), neutral(4, 5)).melee(1, unit(5, 5))
                .hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state), "bronze and non-Neutral");
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        choose(state, 5);
        assertEquals(2, state.power(5), "played from the graveyard: damage instead of Bleeding");
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void restoreHealsThenBoostsByTheAmountHealed() {
        // p0: 0 restore, 1, 2 (8) melee, 3 (8) melee | p1: 4
        var given = Given.state().hand(0, card(RESTORE), unit(1, 1)).melee(0, unit(2, 8), unit(3, 8)).hand(1, unit(4, 1));
        var state = given.build();
        state.setPower(2, 5);
        special(state, 0);
        choose(state, 2);
        assertEquals(11, state.power(2), "healed by 3, boosted by 3");

        var whole = given.build();
        special(whole, 0);
        choose(whole, 3);
        assertEquals(8, whole.power(3), "nothing healed, nothing boosted");
    }

    @Test
    void stribogRunestoneCreatesABronzeSkelligeCard() {
        // p0: 0 runestone, 1 | p1: 2
        var state = Given.state().hand(0, card(STRIBOG_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(GameState.DEFAULT_CREATE_OFFERS, offers.size());
        for (int offer : offers) {
            var def = card(offer);
            assertEquals(Faction.SKELLIGE, def.faction());
            assertEquals(CardColor.BRONZE, def.color());
        }
        int picked = offers.getFirst();
        choose(state, picked);
        assertEquals(picked, state.def(state.instanceCount() - 1).id(), "created and played");
    }

    @Test
    void championsChargeHitsForFiveOrDestroysAtBloodthirstThree() {
        // p0: 0 charge, 1 | p1: 2 (10), 3 (5), 4 (5), 5 (5) melee, 6
        var given = Given.state().hand(0, card(CHAMPIONS_CHARGE), unit(1, 1))
                .melee(1, unit(2, 10), unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1));
        var plain = given.build();
        special(plain, 0);
        choose(plain, 2);
        assertEquals(5, plain.power(2));

        var bloodthirst = given.build();
        for (int id : List.of(3, 4, 5)) {
            bloodthirst.setPower(id, 4);
        }
        special(bloodthirst, 0);
        choose(bloodthirst, 2);
        assertEquals(Zone.GRAVEYARD, bloodthirst.zoneOf(2), "Bloodthirst 3: destroyed");
    }

    @Test
    void sigrdrifasRiteSummonsANonNeutralUnitFromTheGraveyardToAChosenRowDoomed() {
        // p0: 0 rite, 1, graveyard 2 djenge, 3 neutral, 4 special | p1: 5
        var state = Given.state().hand(0, card(SIGRDRIFAS_RITE), unit(1, 1))
                .graveyard(0, card(DJENGE_FRETT), neutral(3, 5), special(4)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code()), options(state));
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(List.of(2), options(state), "non-Neutral units");
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void deliriumOffersARandomBeastAndARandomHumanPlaysThePickAndBuriesTheOther() {
        // p0: 0 delirium, 1 | p1: 2; created cards follow the leaders
        var given = Given.state().hand(0, card(DELIRIUM), unit(1, 1)).hand(1, unit(2, 1));
        var state = given.build();
        special(state, 0);
        var offers = options(state);
        assertEquals(2, offers.size());
        int beast = -1;
        int human = -1;
        for (int offer : offers) {
            var def = card(offer);
            assertEquals(Faction.SKELLIGE, def.faction());
            assertEquals(CardColor.BRONZE, def.color());
            if (def.categories().contains(BEAST)) {
                beast = offer;
            } else {
                assertTrue(def.categories().contains(HUMAN));
                human = offer;
            }
        }
        assertTrue(beast > 0 && human > 0, "a Beast and a Human");
        int buried = state.instanceCount();
        choose(state, beast);
        var placed = choose(state, Row.MELEE.ordinal());
        assertEquals(human, state.def(buried).id());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(buried), "the other is spawned in the graveyard");
        assertEquals(beast, state.def(buried + 1).id(), "the pick is created and played, behind the queue (ADR 0035)");
        assertTrue(placed.stream().anyMatch(event -> event instanceof CardPlayed(_, int id, _, Row row, _)
                && id == buried + 1 && row == Row.MELEE), "on the melee row (an Anglerfish dives back at the turn end)");

        var doomed = given.build();
        doomed.setDoomedOffBoard(0, true);
        special(doomed, 0);
        for (int offer : options(doomed)) {
            assertEquals(CardColor.GOLD, card(offer).color(), "when Doomed, gold ones");
        }
    }
}
