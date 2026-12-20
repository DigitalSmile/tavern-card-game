package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.CHAMPIONS_CHARGE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.RAGING_BEAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.SAVAGE_BEAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.CHAMPION_OF_SVALBLOD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Crimson Curse set's Skellige cards (ADR 0112). Ids: player 0's cards in the order added, then
/// player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeCrimsonCurseCardsTest {

    /// Ends player 0's turn if a usable Order kept it open.
    private static void endTurn(GameState state) {
        if (state.activePlayer() == 0 && state.pendingChoice().isEmpty()) {
            apply(state, new EndTurn());
        }
    }

    @Test
    void primalSavageryDamagesByTwoAndSpawnsABearOnAKill() {
        // p0: 0 savagery, 1 | p1: 2 (2) melee, 3 (5) melee, 4
        var given = Given.state().hand(0, card(PRIMAL_SAVAGERY), unit(1, 1)).melee(1, unit(2, 2), unit(3, 5))
                .hand(1, unit(4, 1));
        var state = given.build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        int bear = state.instanceCount() - 1;
        assertEquals(BEAR_ABOMINATION, state.def(bear).id(), "Deathblow");
        assertEquals(0, state.sideOf(bear));
        assertTrue(state.hasStatus(bear, Status.DOOMED));

        var survives = given.build();
        int before = survives.instanceCount();
        special(survives, 0);
        choose(survives, 3);
        assertEquals(3, survives.power(3));
        assertEquals(before, survives.instanceCount(), "no kill, no Bear");
    }

    @Test
    void svalbloodRavagerAlsoMakesItsTargetBleedWithBloodthirstTwo() {
        // p0: 0 ravager, 1 | p1: 2 (5) melee, 3 (5) melee, 4
        var given = Given.state().hand(0, card(SVALBLOD_RAVAGER), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1));
        var thirsty = given.build();
        thirsty.setPower(2, 4);
        thirsty.setPower(3, 4);
        play(thirsty, 0, Row.MELEE);
        choose(thirsty, 2);
        assertEquals(2, thirsty.power(2));
        assertEquals(-2, thirsty.vitality(2), "Bleeding (2)");

        var plain = given.build();
        plain.setPower(2, 4);
        play(plain, 0, Row.MELEE);
        choose(plain, 3);
        assertEquals(3, plain.power(3));
        assertEquals(0, plain.vitality(3), "one damaged enemy: no Bleeding");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void svalbloodButcherWoundsAnAllyThenMakesAnEnemyBleed() {
        // p0: 0 (5) melee, 1 butcher, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, card(SVALBLOD_BUTCHER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(0), options(state), "an allied unit");
        choose(state, 0);
        assertEquals(3, state.power(0));
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(-3, state.vitality(3));

        var alone = Given.state().hand(0, card(SVALBLOD_BUTCHER), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(alone, 0, Row.MELEE);
        assertTrue(alone.pendingChoice().isEmpty(), "no ally to damage: no Bleeding");
    }

    @Test
    void svalbloodPriestWoundsTheUnitToItsRightThenGrows() {
        // p0: 0 priest melee, 1 (5) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(SVALBLOD_PRIEST), unit(1, 5)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(4, state.power(1));
        assertEquals(5, state.power(0));

        var alone = Given.state().melee(0, card(SVALBLOD_PRIEST)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 1, Row.RANGED);
        assertEquals(3, alone.power(0), "nothing to the right: no boost");
    }

    @Test
    void svalbloodCultistHealsLeftAndWoundsRight() {
        // p0: 0 (5) melee, 1 cultist melee, 2 (5) melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 5), card(SVALBLOD_CULTIST), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(0, 3);
        play(state, 3, Row.RANGED);
        assertEquals(4, state.power(0));
        assertEquals(4, state.power(2));
    }

    @Test
    void svalbloodFanaticBecomesABearAbominationAtTwoPower() {
        // p0: 0 fanatic melee, 1 butcher, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(SVALBLOD_FANATIC)).hand(0, card(SVALBLOD_BUTCHER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(BEAR_ABOMINATION, state.def(0).id(), "Berserk 2");
        assertEquals(6, state.power(0));
        assertTrue(state.hasStatus(0, Status.DOOMED));
    }

    @Test
    void disgracedBrawlerLocksItselfWithBloodthirstOrDiesAtThreePower() {
        // p0: 0 brawler, 1 charge, 2 | p1: 3 (5) melee, 4
        var given = Given.state().hand(0, card(DISGRACED_BRAWLER), card(CHAMPIONS_CHARGE), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var unlocked = given.build();
        play(unlocked, 0, Row.MELEE);
        assertFalse(unlocked.hasStatus(0, Status.LOCK));
        play(unlocked, 4, Row.MELEE);
        special(unlocked, 1);
        choose(unlocked, 0);
        assertEquals(Zone.GRAVEYARD, unlocked.zoneOf(0), "Berserk 3: destroyed");

        var locked = given.build();
        locked.setPower(3, 4);
        play(locked, 0, Row.MELEE);
        assertTrue(locked.hasStatus(0, Status.LOCK), "Bloodthirst 1");
        play(locked, 4, Row.MELEE);
        special(locked, 1);
        choose(locked, 0);
        assertEquals(2, locked.power(0), "Locked: no Berserk");
    }

    @Test
    void knutTheCallousHalvesAnAllyIntoAnEnemyAndRefreshesWhileBerserk() {
        // p0: 0 (8) melee, 1 knut, 2 | p1: 3 (10) melee, 4, 5
        var given = Given.state().melee(0, unit(0, 8)).hand(0, card(KNUT_THE_CALLOUS), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1));
        var state = given.build();
        play(state, 1, Row.MELEE);
        assertTrue(canUseOrder(state, 1), "Zeal");
        order(state, 1);
        assertEquals(List.of(0), options(state), "an allied unit, not Knut");
        choose(state, 0);
        assertEquals(4, state.power(0));
        choose(state, 3);
        assertEquals(6, state.power(3), "the same amount");
        endTurn(state);
        play(state, 4, Row.MELEE);
        assertFalse(canUseOrder(state, 1), "7 power: no refresh");

        var berserk = given.build();
        play(berserk, 1, Row.MELEE);
        berserk.setPower(1, 5);
        order(berserk, 1);
        choose(berserk, 0);
        choose(berserk, 3);
        endTurn(berserk);
        play(berserk, 4, Row.MELEE);
        assertTrue(canUseOrder(berserk, 1), "Berserk 5: refreshed at the end of the turn");
    }

    @Test
    void svalbloodTotemFlanksItselfWithFanaticsAndWoundsAnAllyOnCooldown() {
        // p0: 0 (5) melee, 1 totem, 2 | p1: 3, 4; the Fanatics follow the leaders
        var state = Given.state().melee(0, unit(0, 5)).hand(0, card(SVALBLOD_TOTEM), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        int first = state.instanceCount();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(0, first, 1, first + 1),
                Arrays.stream(state.cards(0, Zone.MELEE)).boxed().toList(), "a Fanatic on each side");
        assertEquals(SVALBLOD_FANATIC, state.def(first).id());
        assertTrue(state.hasStatus(1, Status.RESILIENCE));
        assertFalse(canUseOrder(state, 1), "no Zeal");
        endTurn(state);
        play(state, 3, Row.MELEE);
        assertTrue(canUseOrder(state, 1));
        order(state, 1);
        assertEquals(List.of(0, first, first + 1), options(state));
        choose(state, first);
        assertEquals(BEAR_ABOMINATION, state.def(first).id(), "4 - 2: Berserk 2");
        assertFalse(canUseOrder(state, 1), "Cooldown: 1");
    }

    @Test
    void artisPlaysAFourProvisionCultistAndHalvesEveryUnitPlayed() {
        // p0: 0 artis, 1; deck 2 fanatic, 3 priest (5 provisions) | p1: 4 (8)
        var state = Given.state().hand(0, card(ARTIS), unit(1, 1)).deck(0, card(SVALBLOD_FANATIC), card(SVALBLOD_PRIEST))
                .hand(1, unit(4, 8)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state), "4-provision Cultists only");
        choose(state, 2);
        choose(state, options(state).getFirst());
        assertEquals(BEAR_ABOMINATION, state.def(2).id(), "halved to 2: Berserk");
        endTurn(state);
        play(state, 4, Row.MELEE);
        assertEquals(4, state.power(4), "an enemy unit too");
    }

    @Test
    void vildkaarlBecomesAChampionOfSvalblodAtTwoPower() {
        // p0: 0 vildkaarl melee, 1 butcher, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(VILDKAARL)).hand(0, card(SVALBLOD_BUTCHER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(CHAMPION_OF_SVALBLOD, state.def(0).id());
        assertEquals(12, state.power(0));
    }

    @Test
    void arnvaldTurnsADamagedAllyIntoABearAbomination() {
        // p0: 0 (5) melee, 1 (5) melee, 2 arnvald | p1: 3
        var state = Given.state().melee(0, unit(0, 5), unit(1, 5)).hand(0, card(ARNVALD)).hand(1, unit(3, 1)).build();
        state.setPower(0, 3);
        play(state, 2, Row.MELEE);
        assertEquals(List.of(0), options(state), "a damaged allied unit");
        choose(state, 0);
        assertEquals(BEAR_ABOMINATION, state.def(0).id());
    }

    @Test
    void sigvaldBleedsInsteadAndSpendsHisBleedingOnAUnit() {
        // p0: 0 sigvald melee, 1 butcher, 2 | p1: 3 (10) melee, 4, 5
        var given = Given.state().melee(0, card(SIGVALD)).hand(0, card(SVALBLOD_BUTCHER), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1));
        var state = given.build();
        state.setCharges(0, 1);
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(7, state.power(0), "another card's damage");
        assertEquals(-2, state.vitality(0), "becomes Bleeding (2)");
        choose(state, 3);
        endTurn(state);
        assertEquals(6, state.power(0), "the Bleeding bites as usual");
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(8, state.power(3), "9 after its own Bleeding, then 1");
        assertEquals(0, state.vitality(0), "Purified");
        assertEquals(5, state.power(0), "an enemy: damaged by the same amount");

        var ally = given.build();
        ally.setCharges(0, 1);
        play(ally, 1, Row.MELEE);
        choose(ally, 0);
        choose(ally, 3);
        endTurn(ally);
        play(ally, 4, Row.MELEE);
        order(ally, 0);
        choose(ally, 1);
        assertEquals(4, ally.power(1), "the Butcher, damaged by 1");
        assertEquals(7, ally.power(0), "an ally: boosted by the same amount");
    }

    @Test
    void corruptedFlaminicaGrowsByTwoPerUniqueBeastInTheGraveyard() {
        // p0: 0 flaminica, 1; graveyard 2 savage bear, 3 savage bear, 4 raging bear | p1: 5
        var state = Given.state().hand(0, card(CORRUPTED_FLAMINICA), unit(1, 1))
                .graveyard(0, card(SAVAGE_BEAR), card(SAVAGE_BEAR), card(RAGING_BEAR)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(0), "1 + 2 × 2");
    }
}
