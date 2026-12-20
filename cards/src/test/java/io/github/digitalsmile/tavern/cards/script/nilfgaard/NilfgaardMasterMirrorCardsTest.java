package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.KING_COBRA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.EMISSARY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardMasterMirrorCards] (the Master Mirror set, ADR 0033). Ids: player 0's cards in the order added,
/// then player 1's.
@Tag("data")
class NilfgaardMasterMirrorCardsTest {

    @Test
    void urcheonBecomesDunyWhoGrowsWithTheSpyingEnemies() {
        // p0: 0 urcheon melee, 1 | p1: 2 (Spying), 3 melee, 4
        var state = Given.state().melee(0, card(URCHEON_OF_ERLENWALD)).hand(0, unit(1, 1)).melee(1, unit(2, 3), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.SPYING);
        order(state, 0);
        assertEquals(DUNY, state.def(0).id());
        assertEquals(6 + 1, state.power(0));
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void urcheonTransformsOnlyFromTheMeleeRow() {
        // p0: 0 urcheon ranged, 1 | p1: 2
        var state = Given.state().ranged(0, card(URCHEON_OF_ERLENWALD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void urcheonBoostsARandomAllyAtTheEndOfTheTurn() {
        // p0: 0 urcheon, 1 (3) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(URCHEON_OF_ERLENWALD), unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(3 + 1 + 1, state.power(1) + state.power(2));
        assertEquals(5, state.power(0));
    }

    @Test
    void dunyPlayedGrowsWithTheSpyingEnemies() {
        // p0: 0 duny, 1 | p1: 2, 3 (Spying) melee, 4
        var state = Given.state().hand(0, card(DUNY), unit(1, 1)).melee(1, unit(2, 3), unit(3, 3)).hand(1, unit(4, 1))
                .build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(3, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(6 + 2, state.power(0));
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
    void usurperSpawnsSpyingOperativesAndSeizesThem() {
        // p0: 0 officer, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(USURPER_OFFICER), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, new RowRef(1, Row.RANGED).code());
        int operative = state.cardAt(1, Zone.RANGED, 0);
        assertEquals(OPERATIVE, state.def(operative).id());
        assertTrue(state.hasStatus(operative, Status.SPYING));
        order(state, 0);
        assertEquals(List.of(0, Zone.RANGED), List.of(state.sideOf(operative), state.zoneOf(operative)), "Seized");
        assertFalse(state.hasStatus(operative, Status.SPYING));
        assertTrue(state.hasStatus(operative, Status.DOOMED));
    }

    @Test
    void theEmperorGrowsWithEnemySpies() {
        // p0: 0 emperor, 1 | p1: 2
        var state = Given.state().hand(0, card(USURPER_EMPEROR), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.VEIL));
        assertEquals(7, state.power(0), "two Operatives gained Spying");
        assertEquals(2, state.zoneSize(1, Zone.MELEE) + state.zoneSize(1, Zone.RANGED));
    }

    @Test
    void theUsurperEvolvesFromTheDeck() {
        var state = Given.state().deck(0, card(USURPER_OFFICER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(USURPER_GENERAL, state.def(0).id());
    }

    @Test
    void seditiousAristocratsCountSpies() {
        // p0: 0 aristocrats, 1 emissary, 2 | p1: 3 spy (board), 4 (board), 5
        var state = Given.state().hand(0, card(SEDITIOUS_ARISTOCRATS), card(EMISSARY), unit(2, 1))
                .melee(1, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.addStatus(3, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(0));
        play(state, 5, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(6, state.power(0), "the Emissary gained Spying on the enemy side");
    }
}
