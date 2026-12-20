package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.HARALD_HOUNDSNOUT;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.PRIMAL_SAVAGERY;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeLeaderCards.RAGE_OF_THE_SEA;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligePriceOfPowerCards.OFFERING_TO_THE_SEA;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMerchantsOfOfirCards.CROWS_EYE_RHIZOME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BJORNS_DRAKKAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.CHAMPION_OF_SVALBLOD;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.CROW;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_CONDENSE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_SPREAD;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.HARALDS_PAL;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.HARALD_THE_CRIPPLE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.HARALD_WARMONGER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.SKELLIGE_WOLVES;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.TYR_MASTER_OF_AN_SKELLIG;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.DRUMMOND_VILLAGER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.TUIRSEACH_INVADER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige tokens, made by the cards that spawn them. Ids: player 0's cards in the order added,
/// then player 1's, then the leaders; created cards follow.
@Tag("data")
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

    @Test
    void crowIsDoomed() {
        // p0: 0 rhizome, 1 slash | p1: 2, 3; the Crows follow the command-zone cards
        var state = Given.state().hand(0, card(CROWS_EYE_RHIZOME), card(GUTTING_SLASH)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        special(state, 0);
        choose(state, new RowRef(0, Row.MELEE).code());
        int crow = state.instanceCount() - 1;
        assertEquals(CROW, state.def(crow).id());
        assertTrue(state.hasStatus(crow, Status.DOOMED));
    }

    @Test
    void gigascorpionDecoctionCondenseHitsOneUnitSixTimes() {
        // p0: 0 condense, 1 | p1: 2 (10) melee, 3
        var state = Given.state().hand(0, card(GIGASCORPION_DECOCTION_CONDENSE), unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        state.setArmor(2, 2);
        special(state, 0);
        choose(state, 2);
        assertEquals(0, state.armor(2));
        assertEquals(6, state.power(2), "six hits of 1, two into the armor");
    }

    @Test
    void gigascorpionDecoctionSpreadSplitsSixDamageOverAnEnemyRow() {
        // p0: 0 spread, 1 | p1: 2 (10) ranged, 3 (10) ranged, 4 (10) melee, 5
        var state = Given.state().hand(0, card(GIGASCORPION_DECOCTION_SPREAD), unit(1, 1))
                .ranged(1, unit(2, 10), unit(3, 10)).melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, new RowRef(1, Row.RANGED).code());
        assertEquals(14, state.power(2) + state.power(3));
        assertEquals(10, state.power(4), "another row");
    }

    @Test
    void haraldWarmongerRaisesABronzeWarriorAndEvolvesWithDevotion() {
        // p0: 0 warmonger, 1, graveyard 2 villager | p1: 3 (5) melee, 4
        var state = Given.state().home(0, Faction.SKELLIGE).hand(0, card(HARALD_WARMONGER), unit(1, 1)).graveyard(0, card(DRUMMOND_VILLAGER))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(card(HARALD_WARMONGER).power(), state.power(0), "no self-damage");

        // round 2, which player 0 wins: p0: 0 (5) melee, 1 warmonger | p1: 2
        var devoted = Given.state().home(0, Faction.SKELLIGE).round(2, 0).roundWins(0, 1).melee(0, unit(0, 5)).hand(0, card(HARALD_WARMONGER))
                .hand(1, unit(2, 1)).build();
        passBoth(devoted);
        assertEquals(HARALD_THE_CRIPPLE, devoted.def(1).id());

        // the same with a Neutral card: 0 (5) melee, 1 warmonger, 2 (Neutral) | p1: 3
        var neutral = Given.state().home(0, Faction.SKELLIGE).round(2, 0).roundWins(0, 1).melee(0, unit(0, 5))
                .hand(0, card(HARALD_WARMONGER), unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4)).hand(1, unit(3, 1))
                .build();
        passBoth(neutral);
        assertEquals(HARALD_WARMONGER, neutral.def(1).id(), "no Devotion");
    }

    @Test
    void haraldTheCrippleIsVeiledAndStrikesWheneverAWarriorIsPlayed() {
        // p0: 0 cripple, 1 invader, 2, graveyard 3 invader | p1: 4 (10) melee, 5, 6
        var state = Given.state().hand(0, card(HARALD_THE_CRIPPLE), card(TUIRSEACH_INVADER), unit(2, 1))
                .graveyard(0, card(TUIRSEACH_INVADER)).melee(1, unit(4, 10)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.VEIL));
        choose(state, 3);
        choose(state, Row.MELEE.ordinal());
        assertTrue(state.hasStatus(3, Status.DOOMED), "a Veiled Warrior is Doomed too");
        assertEquals(9, state.power(4), "the raised Warrior counts");
        play(state, 5, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(8, state.power(4));
    }

    @Test
    void bjornsDrakkarWoundsAnEnemyThatThenSuffersEveryBlowTwice() {
        // p0: 0 drakkar melee, 1 slash, 2 | p1: 3 (10) melee, 4
        var state = Given.state().melee(0, card(BJORNS_DRAKKAR)).hand(0, card(GUTTING_SLASH), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 3);
        assertEquals(9, state.power(3));
        assertEquals(1 << Infusions.DRAKKAR_GRAPPLE, state.infusions(3));
        special(state, 1);
        choose(state, 3);
        assertEquals(9 - 4 - 4, state.power(3), "the slash, then as much from itself");
    }

    @Test
    void skelligeWolvesAreImmuneAndComeBackOnTheOtherSide() {
        // p0: 0 offering, 1 | p1: 2 wolves melee, 3
        var state = Given.state().hand(0, card(OFFERING_TO_THE_SEA), unit(1, 1)).melee(1, card(SKELLIGE_WOLVES))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 1);
        int copy = state.instanceCount();
        special(state, 0);
        assertFalse(state.zoneOf(2).isRow());
        assertEquals(SKELLIGE_WOLVES, state.def(copy).id());
        assertEquals(List.of(0, Zone.MELEE, card(SKELLIGE_WOLVES).power()),
                List.of(state.sideOf(copy), state.zoneOf(copy), state.power(copy)), "a base copy on the opposite row");
        assertTrue(state.hasStatus(copy, Status.IMMUNITY) && state.hasStatus(copy, Status.DOOMED));
    }

    @Test
    void tyrMasterOfAnSkelligRaisesABronzeToHandBoostedThenDiscards() {
        // p0: 0 tyr, 1, graveyard 2 an craite warrior, 3 (Neutral), 4 harald | p1: 5
        var state = Given.state().hand(0, card(TYR_MASTER_OF_AN_SKELLIG), unit(1, 1))
                .graveyard(0, card(AN_CRAITE_WARRIOR), unit(3, 4, Faction.NEUTRAL, CardColor.BRONZE, 4),
                        card(HARALD_HOUNDSNOUT)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DOOMED));
        assertEquals(List.of(2), options(state), "bronze non-Neutral units");
        choose(state, 2);
        assertEquals(Zone.HAND, state.zoneOf(2));
        assertEquals(2 * card(AN_CRAITE_WARRIOR).power(), state.power(2), "it left the graveyard: boosted by its base");
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
    }

    /// Both players pass; player 0, with a unit on the board, wins the round.
    private static void passBoth(GameState state) {
        apply(state, new Pass());
        apply(state, new Pass());
    }
}
