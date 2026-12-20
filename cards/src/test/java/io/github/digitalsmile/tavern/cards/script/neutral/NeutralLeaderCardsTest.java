package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralLeaderCards] (Renfri, curses, blessings, the Neutral stratagems, ADR 0020). `Given` gives leader
/// abilities no charges; each test sets them. Ids: player 0's cards, player 1's cards, then player 0's leader ability
/// and stratagem, then player 1's.
@Tag("data")
class NeutralLeaderCardsTest {

    /// `count` vanilla units with ids from `firstId`.
    private static CardDef[] units(int firstId, int count) {
        var units = new ArrayList<CardDef>();
        for (int i = 0; i < count; i++) {
            units.add(unit(firstId + i, 1));
        }
        return units.toArray(CardDef[]::new);
    }

    private static int infusions(GameState state) {
        return state.infusions(state.leaderInstance(0));
    }

    // ---------------------------------------------------------------- Renfri

    @Test
    void renfriReplacesTheLeaderAbilityWithACurseAndBlessesItWith25Units() {
        // p0: 0 renfri, deck 1..24 | p1: 25; leader 26
        var state = Given.state().hand(0, card(RENFRI)).deck(0, units(1, 24)).hand(1, unit(25, 1)).build();
        int leader = state.leaderInstance(0);
        play(state, 0, Row.MELEE);
        var curses = options(state);
        assertEquals(3, curses.size());
        assertTrue(curses().containsAll(curses));
        choose(state, curses.getFirst());
        assertEquals(curses.getFirst(), state.def(leader).id());
        assertEquals(1, state.charges(leader), "a fresh curse");
        var blessings = options(state);
        assertTrue(Infusions.blessings().containsAll(blessings));
        choose(state, blessings.getFirst());
        assertEquals(1 << Infusions.blessing(blessings.getFirst()), state.infusions(leader));
        assertTrue(state.hasStatus(0, Status.DOOMED));
    }

    @Test
    void renfriAndHerGangNeed25UnitsInTheStartingDeck() {
        // p0: 0 renfri, 1 gang, deck 2..23 | p1: 24
        var few = Given.state().hand(0, card(RENFRI), card(RENFRIS_GANG)).deck(0, units(2, 22)).hand(1, unit(24, 1)).build();
        play(few, 0, Row.MELEE);
        assertTrue(few.pendingChoice().isEmpty(), "24 units: no curse");

        // p0: 0 gang, deck 1 gang, 2 gang, 3..24 | p1: 25
        var gang = Given.state().hand(0, card(RENFRIS_GANG)).deck(0, card(RENFRIS_GANG), card(RENFRIS_GANG))
                .deck(0, units(3, 22)).hand(1, unit(25, 1)).build();
        play(gang, 0, Row.RANGED);
        assertEquals(List.of(0, 1, 2), List.of(gang.cards(0, Zone.RANGED)[0], gang.cards(0, Zone.RANGED)[1],
                gang.cards(0, Zone.RANGED)[2]));
    }

    // ---------------------------------------------------------------- curses

    private static GameState cursed(int curse, Given given) {
        var state = given.leader(0, card(curse)).build();
        state.setCharges(state.leaderInstance(0), 1);
        return state;
    }

    @Test
    void curseOfLustSpawnsABaseCopyOfAnEnemyOnTheOppositeRow() {
        // p0: 0 | p1: 1 (6) ranged, 2
        var state = cursed(CURSE_OF_LUST, Given.state().hand(0, unit(0, 1)).ranged(1, unit(1, 6)).hand(1, unit(2, 1)));
        state.setPower(1, 9);
        leader(state);
        choose(state, 1);
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(List.of(1, 6), List.of(state.def(copy).id(), state.power(copy)));
    }

    @Test
    void curseOfGluttonyBoostsByTwoPlusTheBasePower() {
        // p0: 0 (4) melee, 1 | p1: 2
        var state = cursed(CURSE_OF_GLUTTONY, Given.state().melee(0, unit(0, 4)).hand(0, unit(1, 1)).hand(1, unit(2, 1)));
        leader(state);
        choose(state, 0);
        assertEquals(10, state.power(0));
    }

    @Test
    void curseOfGreedSpawnsTheStratagemAndACreatedNeutralOne() {
        // p0: 0 | p1: 1
        var state = cursed(CURSE_OF_GREED, Given.state().stratagem(0, card(TACTICAL_ADVANTAGE)).hand(0, unit(0, 1))
                .hand(1, unit(1, 1)));
        leader(state);
        assertEquals(TACTICAL_ADVANTAGE, state.def(state.cardAt(0, Zone.MELEE, 0)).id());
        var offers = options(state);
        assertEquals(3, offers.size());
        assertTrue(neutralStratagems().containsAll(offers));
        choose(state, offers.getFirst());
        assertEquals(offers.getFirst(), state.def(state.cardAt(0, Zone.RANGED, 0)).id());
    }

    @Test
    void curseOfSlothPlaysABronzeUnitThenDrawsOneOfTheTopThreeUnits() {
        // p0: 0 bronze, 1 gold, deck 2, 3, 4 buhurt, 5 (top) | p1: 6
        var state = cursed(CURSE_OF_SLOTH, Given.state()
                .hand(0, unit(0, 1), unit(1, 5, Faction.NORTHERN_REALMS, CardColor.GOLD, 9))
                .deck(0, unit(2, 2), unit(3, 3), card(BUHURT), unit(5, 5)).hand(1, unit(6, 1)));
        leader(state);
        assertEquals(List.of(0), options(state), "bronze units only");
        choose(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(List.of(5, 3, 2), options(state), "the top three units, top first");
        choose(state, 3);
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void curseOfEnvyDamagesAllEnemies() {
        // p0: 0 | p1: 1 (3), 2 (1) melee, 3
        var state = cursed(CURSE_OF_ENVY, Given.state().hand(0, unit(0, 1)).melee(1, unit(1, 3), unit(2, 1))
                .hand(1, unit(3, 1)));
        leader(state);
        assertEquals(2, state.power(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void curseOfWrathDealsTheExcessDamageToTheNeighbours() {
        // p0: 0 | p1: 1 (5), 2 (2), 3 (5) melee, 4
        var state = cursed(CURSE_OF_WRATH, Given.state().hand(0, unit(0, 1))
                .melee(1, unit(1, 5), unit(2, 2), unit(3, 5)).hand(1, unit(4, 1)));
        leader(state);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(List.of(1, 1), List.of(state.power(1), state.power(3)));
    }

    @Test
    void curseOfPrideDestroysAnEnemyWithEightOrLessPower() {
        // p0: 0 | p1: 1 (8), 2 (9) melee, 3
        var state = cursed(CURSE_OF_PRIDE, Given.state().hand(0, unit(0, 1)).melee(1, unit(1, 8), unit(2, 9))
                .hand(1, unit(3, 1)));
        leader(state);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
    }

    // ---------------------------------------------------------------- blessings

    /// A leader ability `leaderCard` blessed with `blessing`; one charge.
    private static GameState blessed(int leaderCard, int blessing, Given given) {
        var state = given.leader(0, card(leaderCard)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        state.setInfusions(leader, 1 << Infusions.blessing(blessing));
        return state;
    }

    @Test
    void aBlessingCardBlessesTheLeaderAbility() {
        // p0: 0 humility, 1 | p1: 2
        var state = Given.state().hand(0, card(BLESSING_OF_HUMILITY), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertEquals(1 << Infusions.HUMILITY, infusions(state));
    }

    @Test
    void chastityBoostsTheLowestAllyAtTheEndOfATurnWithoutTheLeaderAbility() {
        // p0: 0 (3), 1 (1) melee, 2, 3 | p1: 4 (5) melee, 5, 6
        var given = Given.state().melee(0, unit(0, 3), unit(1, 1)).hand(0, unit(2, 9), unit(3, 9))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1));
        var state = blessed(CURSE_OF_ENVY, BLESSING_OF_CHASTITY, given);
        var used = state.copy();
        play(state, 2, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(2, state.power(1));
        leader(used);
        play(used, 2, Row.RANGED);
        assertEquals(1, used.power(1), "the leader ability was used this turn");
    }

    @Test
    void temperanceSetsTheLowestAllyToTenAfterTheLeaderAbility() {
        // p0: 0 (1), 1 (2) melee, 2 | p1: 3
        var state = blessed(CURSE_OF_GLUTTONY, BLESSING_OF_TEMPERANCE,
                Given.state().melee(0, unit(0, 1), unit(1, 2)).hand(0, unit(2, 1)).hand(1, unit(3, 1)));
        leader(state);
        choose(state, 0);
        assertEquals(List.of(4, 10), List.of(state.power(0), state.power(1)), "Gluttony first (1 + 3), then 2 → 10");
    }

    @Test
    void charityPlaysTheLowestProvisionUnitFromTheDeck() {
        // p0: 0, deck 1 (gold, 9), 2 (bronze, 4), 3 (gold, 9) | p1: 4
        var state = blessed(CURSE_OF_ENVY, BLESSING_OF_CHARITY, Given.state().hand(0, unit(0, 1))
                .deck(0, unit(1, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 9), unit(2, 2),
                        unit(3, 3, Faction.NORTHERN_REALMS, CardColor.GOLD, 9))
                .hand(1, unit(4, 1)));
        leader(state);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void diligenceSplitsSixDamageAmongEnemiesAfterTheLeaderAbility() {
        // p0: 0 | p1: 1 (10), 2 (10) melee, 3
        var state = blessed(CURSE_OF_ENVY, BLESSING_OF_DILIGENCE, Given.state().hand(0, unit(0, 1))
                .melee(1, unit(1, 10), unit(2, 10)).hand(1, unit(3, 1)));
        leader(state);
        assertEquals(20 - 2 - 6, state.power(1) + state.power(2));
    }

    @Test
    void kindnessBoostsTheFirstUnitPlayedEachTurnByAdjacentUnitsOfTheOtherParity() {
        // p0: 0 (2), 1 (4) melee, hand 2 (3), 3 (5) | p1: 4
        var state = blessed(CURSE_OF_SLOTH, BLESSING_OF_KINDNESS, Given.state().melee(0, unit(0, 2), unit(1, 4))
                .hand(0, unit(2, 3), unit(3, 5)).hand(1, unit(4, 1)));
        leader(state);
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(4, state.power(2), "odd, placed at the right end next to the even 4: +1");
        assertEquals(state.turn(), state.counter(state.leaderInstance(0)));
        play(state, 3, Row.MELEE);
        assertEquals(5, state.power(3), "the second unit this turn");
    }

    @Test
    void patienceGivesTheLeaderAbilityAChargeBackOnAnEightTurnCooldown() {
        // p0: 0 | p1: 1
        var state = blessed(CURSE_OF_ENVY, BLESSING_OF_PATIENCE, Given.state().hand(0, unit(0, 1)).hand(1, unit(1, 1)));
        int leader = state.leaderInstance(0);
        leader(state);
        assertEquals(List.of(1, 8), List.of(state.charges(leader), state.cooldown(leader)));
    }

    @Test
    void humilityBoostsTheLowestAllyWhenPassing() {
        // p0: 0 (3), 1 (1) melee, 2 | p1: 3, 4
        var state = blessed(CURSE_OF_ENVY, BLESSING_OF_HUMILITY, Given.state().melee(0, unit(0, 3), unit(1, 1))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)));
        apply(state, new Pass());
        assertEquals(5, state.power(1));
    }

    // ---------------------------------------------------------------- stratagems

    @Test
    void enchantedArmorBoostsAndArmorsAHandUnit() {
        // p0: 0 stratagem (melee), 1 (2) | p1: 2
        var state = Given.state().melee(0, card(ENCHANTED_ARMOR)).hand(0, unit(1, 2)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(List.of(5, 2), List.of(state.power(1), state.armor(1)));
        play(state, 1, Row.MELEE);
        assertEquals(2, state.armor(1));
    }

    @Test
    void cursedScrollDrawsAChosenCardAndPutsOneAtTheBottom() {
        // p0: 0 stratagem (melee), 1, deck 2, 3 (top) | p1: 4
        var state = Given.state().melee(0, card(CURSED_SCROLL)).hand(0, unit(1, 1)).deck(0, unit(2, 2), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 2);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(List.of(1, 3), List.of(state.cardAt(0, Zone.DECK, 0), state.cardAt(0, Zone.DECK, 1)));
    }

    @Test
    void magicLampTurnsIntoADoomedLampDjinn() {
        // p0: 0 stratagem (melee), 1 | p1: 2
        var state = Given.state().melee(0, card(MAGIC_LAMP)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        assertEquals(LAMP_DJINN, state.def(0).id());
        assertEquals(5, state.power(0));
        assertTrue(state.hasStatus(0, Status.DOOMED));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void basiliskVenomPoisonsAnyUnit() {
        // p0: 0 venom (melee), 1 | p1: 2 (5) poisoned, 3
        var state = Given.state().melee(0, card(BASILISK_VENOM)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.POISON);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void stratagemsBoostShieldVeilOrHurt() {
        // p0: 0 advantage, 1 skull (melee), 2 (2) melee, 3 | p1: 4 dagger (melee), 5 (6) melee, 6
        var state = Given.state().melee(0, card(TACTICAL_ADVANTAGE), card(CRYSTAL_SKULL), unit(2, 2)).hand(0, unit(3, 1))
                .melee(1, card(CEREMONIAL_DAGGER), unit(5, 6)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        state.setCharges(4, 1);
        order(state, 0);
        choose(state, 2);
        order(state, 1);
        choose(state, 2);
        assertEquals(11, state.power(2));
        assertTrue(state.hasStatus(2, Status.VEIL));
        play(state, 3, Row.RANGED);
        order(state, 4);
        choose(state, 2);
        assertEquals(8, state.power(2));
        assertEquals(0, state.vitality(2), "Veil blocks the Bleeding");
    }
}
