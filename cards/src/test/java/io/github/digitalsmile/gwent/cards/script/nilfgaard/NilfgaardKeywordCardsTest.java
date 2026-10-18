package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.DANCING_STAR;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.KING_COBRA;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards with Poison, Seize, Conspiracy, Deathblow, Grace, Exposed, Devotion and
/// Assimilate (M2 batch 4).
@Tag("data")
class NilfgaardKeywordCardsTest {

    @Test
    void fangsOfTheEmpirePoisons() {
        var state = Given.state().hand(0, card(FANGS_OF_THE_EMPIRE), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.POISON);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void cadaverinePoisonsAndCopiesTheUnitOntoTheOppositeRow() {
        // p0: 0 cadaverine, 1 | p1: 2 king cobra (ranged), 3
        var state = Given.state().hand(0, card(CADAVERINE), unit(1, 1)).ranged(1, card(KING_COBRA))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(KING_COBRA, state.def(copy).id());
        assertEquals(3, state.power(copy));
    }

    @Test
    void cupbearerPoisonsFromMeleeAndPurifiesFromRanged() {
        // p0: 0 cupbearer, 1 | p1: 2 (9) locked, 3
        var melee = Given.state().hand(0, card(VAN_MOORLEHEMS_CUPBEARER), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertTrue(melee.hasStatus(2, Status.POISON));
        var ranged = Given.state().hand(0, card(VAN_MOORLEHEMS_CUPBEARER), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertFalse(ranged.hasStatus(2, Status.LOCK));
    }

    @Test
    void assimilateBoostsForCardsFromOutsideTheStartingDeck() {
        // p0: 0 glynnis (melee), 1 (starting deck), then a created card | p1: 2, 3
        var state = Given.state().melee(0, card(GLYNNIS_AEP_LOERNACH)).hand(0, unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        int created = state.addInstance(unit(9, 1), 0, Zone.HAND);
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(0), "a starting-deck card does nothing");
        play(state, 2, Row.MELEE);
        play(state, created, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void imperaEnforcersArmorUpOnAKillAndRechargeWhenEnemiesGainSpying() {
        // p0: 0 enforcers (melee, armor 1), 1 torturer | p1: 2 (1), 3 (5), 4
        var state = Given.state().melee(0, card(IMPERA_ENFORCERS)).hand(0, card(MAGE_TORTURER))
                .melee(1, unit(2, 1), unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(2, state.armor(0));
        assertEquals(0, state.charges(0));
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(1, state.charges(0));
    }

    @Test
    void mageInfiltratorComesBackWhenItsDeployKills() {
        // p0: 0 infiltrator, 1 | p1: 2 (3), 3 (5) melee, 4
        var state = Given.state().hand(0, card(MAGE_INFILTRATOR), unit(1, 1)).melee(1, unit(2, 3), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(2, state.power(3));
        assertEquals(0, state.sideOf(0));
        assertFalse(state.hasStatus(0, Status.SPYING));
    }

    @Test
    void angryMobGrowsAgainstSpies() {
        // p0: 0 mob, 1 | p1: 2 (5) spy, 3
        var state = Given.state().hand(0, card(ANGRY_MOB), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.SPYING);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(5, 3), List.of(state.power(0), state.power(2)));
        var plain = Given.state().hand(0, card(ANGRY_MOB), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(plain, 0, Row.MELEE);
        choose(plain, 2);
        assertEquals(3, plain.power(0));
    }

    @Test
    void sweersSeizesAWeakUnitFromTheMeleeRow() {
        // p0: 0 sweers, 1 | p1: 2 (3), 3 (4), 4
        var state = Given.state().hand(0, card(SWEERS), unit(1, 1)).melee(1, unit(2, 3), unit(3, 4))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void amnestyBoostsTheSeizedSpyOrAnyUnitWithDevotion() {
        // p0: 0 amnesty, 1; deck 2 king cobra (Neutral: no Devotion) | p1: 3 (3) spy, 4
        var spy = Given.state().home(0, Faction.NILFGAARD).hand(0, card(AMNESTY), unit(1, 1)).deck(0, card(KING_COBRA)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        spy.addStatus(3, Status.SPYING);
        special(spy, 0);
        choose(spy, 3);
        assertEquals(0, spy.sideOf(3));
        assertFalse(spy.hasStatus(3, Status.SPYING), "a seized spy loses Spying");
        assertEquals(5, spy.power(3));
        var plain = Given.state().home(0, Faction.NILFGAARD).hand(0, card(AMNESTY), unit(1, 1)).deck(0, card(KING_COBRA)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        special(plain, 0);
        choose(plain, 3);
        assertEquals(3, plain.power(3));
        // without Neutral cards: Devotion
        var devoted = Given.state().home(0, Faction.NILFGAARD).hand(0, card(AMNESTY), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        special(devoted, 0);
        choose(devoted, 2);
        assertEquals(5, devoted.power(2));
    }

    @Test
    void vattierLocksOrSeizesASpy() {
        // p0: 0 vattier (melee), 1 | p1: 2 (5), 3 (4) spy, 4
        var state = Given.state().melee(0, card(VATTIER_DE_RIDEAUX)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 4)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(3, Status.SPYING);
        order(state, 0);
        choose(state, 3);
        assertEquals(0, state.sideOf(3));
        var plain = Given.state().melee(0, card(VATTIER_DE_RIDEAUX)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        plain.setCharges(0, 1);
        order(plain, 0);
        choose(plain, 2);
        assertTrue(plain.hasStatus(2, Status.LOCK));
        assertEquals(1, plain.sideOf(2));
    }

    @Test
    void knightChallengerTakesAnEnemysBoostAsVitality() {
        // p0: 0 challenger, 1 | p1: 2 (3, boosted to 7), 3
        var state = Given.state().hand(0, card(KNIGHT_CHALLENGER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 7);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        // Vitality (4), one tick at the end of the turn
        assertEquals(List.of(7, 3), List.of(state.power(0), state.vitality(0)));
    }

    @Test
    void knightChallengerBoostsEveryUnitAtEight() {
        // p0: 0 challenger (8 in hand), 1 (1) melee | p1: 2 (2) melee, 3
        var state = Given.state().hand(0, card(KNIGHT_CHALLENGER)).melee(0, unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        state.setPower(0, 8);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        // Grace 8 on entering boosts every unit (self 9, ally 2, enemy 3); the enemy's boost of 1
        // becomes Vitality (1), which ticks at the end of the turn
        assertEquals(List.of(10, 2, 3), List.of(state.power(0), state.power(1), state.power(2)));
    }

    @Test
    void ardFeainnTortoiseBoostsTheStrongestEnemyWhenExposed() {
        // p0: 0 tortoise (melee, armor 2), 1 | p1: 2 (6) melee, 3 dancing star, 4
        var state = Given.state().melee(0, card(ARD_FEAINN_TORTOISE)).hand(0, unit(1, 1)).melee(1, unit(2, 6))
                .hand(1, card(DANCING_STAR), unit(4, 1)).build();
        play(state, 1, Row.RANGED);
        special(state, 3);
        choose(state, 0);
        assertEquals(7 - 1, state.power(0));
        assertEquals(6 + 3, state.power(2), "a drawback: the opponent's strongest unit grows");
    }

    @Test
    void fergusGivesSpyingToThreeUnitsWithDevotion() {
        // p0: 0 fergus, 1 | p1: 2, 3, 4 melee, 5
        var state = Given.state().home(0, Faction.NILFGAARD).hand(0, card(FERGUS_VAR_EMREIS), unit(1, 1))
                .melee(1, unit(2, 2), unit(3, 3), unit(4, 4)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        choose(state, 4);
        assertTrue(List.of(2, 3, 4).stream().allMatch(id -> state.hasStatus(id, Status.SPYING)));
        var mixed = Given.state().home(0, Faction.NILFGAARD).hand(0, card(FERGUS_VAR_EMREIS), unit(1, 1)).deck(0, card(KING_COBRA))
                .melee(1, unit(3, 2), unit(4, 3)).hand(1, unit(5, 1)).build();
        play(mixed, 0, Row.MELEE);
        choose(mixed, 3);
        assertTrue(mixed.pendingChoice().isEmpty());
        assertFalse(mixed.hasStatus(4, Status.SPYING));
    }

    @Test
    void mageTorturerIsVeiledAndMakesASpy() {
        var state = Given.state().hand(0, card(MAGE_TORTURER), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(0, Status.VEIL));
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void imperialDivinerPurifies() {
        var state = Given.state().hand(0, card(IMPERIAL_DIVINER), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }
}
