package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.THIRSTY_DAME;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCursedToadCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.KNIGHT_CHALLENGER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.CEALLACH_DYFFRYN;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 19 (the Cursed Toad set, ADR 0031). Ids: player 0's cards in the order
/// added, then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NilfgaardCursedToadCardsTest {

    @Test
    void obsidianMirrorSpawnsOnePowerCopiesOfThreeBronzeEnemiesFacingThem() {
        // p0: 0 mirror, 1 | p1: 2 (5), 3 ceallach (gold) melee, 4 (6) ranged, 5
        var state = Given.state().hand(0, card(OBSIDIAN_MIRROR), unit(1, 1)).melee(1, unit(2, 5), card(CEALLACH_DYFFRYN))
                .ranged(1, unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state), "bronze only");
        choose(state, 2);
        choose(state, 4);
        assertTrue(state.pendingChoice().isEmpty());
        int melee = state.cardAt(0, Zone.MELEE, 0);
        int ranged = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(List.of(2, 1, 4, 1), List.of(state.def(melee).id(), state.power(melee), state.def(ranged).id(),
                state.power(ranged)));
    }

    @Test
    void beauclairMatchesTheStrongestEnemyAndResetsAUnit() {
        // p0: 0 beauclair, 1, 2 (3) melee | p1: 3 (9), 4 (4) melee, 5
        var state = Given.state().hand(0, card(BEAUCLAIR), unit(1, 1)).melee(0, unit(2, 3)).melee(1, unit(3, 9), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(9, state.power(2));

        // p0: 0 beauclair ranged, 1 (8) melee, 2 | p1: 3
        var reset = Given.state().ranged(0, card(BEAUCLAIR)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        reset.setCharges(0, 1);
        reset.setPower(1, 8);
        order(reset, 0);
        choose(reset, 1);
        assertEquals(3, reset.power(1));
    }

    @Test
    void guillaumeCountsKnightsThenSharesHalfOfBothPowers() {
        // p0: 0 guillaume, 1, 2 knight challenger (6), 3 (2) melee | p1: 4 (10) melee, 5
        var state = Given.state().hand(0, card(GUILLAUME_DE_LAUNFAL), unit(1, 1)).melee(0, card(KNIGHT_CHALLENGER), unit(3, 2))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(2 + 1, state.power(0), "one allied Knight on the row");
        choose(state, 4);
        int half = (3 + 10) / 2;
        assertEquals(List.of(3 + half, 10 + half), List.of(state.power(0), state.power(4)));
    }

    @Test
    void guillaumeTakesTheStatusesOfAnEnemyOnceGraceful() {
        // p0: 0 guillaume melee, 1 | p1: 2 (Lock, Shield) melee, 3
        var state = Given.state().melee(0, card(GUILLAUME_DE_LAUNFAL)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.LOCK);
        state.addStatus(2, Status.SHIELD);
        assertFalse(canUseOrder(state, 0), "Grace 14");
        state.setPower(0, 14);
        state.setMarks(0, 1); // Grace 14 reached (graceOrder registers it as the first Grace)
        order(state, 0);
        choose(state, 2);
        assertEquals(0, state.statuses(2));
        assertTrue(state.hasStatus(0, Status.LOCK) && state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void ardFeainnSendsAnAgentOrAnAristocratDownAndPunishesAnEnemy() {
        // p0: 0 ard feainn melee, deck 1, 2 infiltrator, 3 thirsty dame (top), hand 4 ceallach, 5 | p1: 6 (5) melee, 7
        var state = Given.state().melee(0, card(ARD_FEAINN)).deck(0, unit(1, 1), card(INFILTRATOR), card(THIRSTY_DAME))
                .hand(0, card(CEALLACH_DYFFRYN), unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(3, 2), options(state), "the top 2, top first");
        choose(state, 2);
        assertEquals(0, state.indexOf(2), "moved to the bottom");
        choose(state, 6);
        assertTrue(state.hasStatus(6, Status.SPYING));
        assertFalse(canUseOrder(state, 0));
        play(state, 4, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "an Aristocrat refreshed the Order");
        order(state, 0);
        choose(state, 3);
        choose(state, 6);
        assertEquals(-2, state.vitality(6), "Bleeding (2)");
    }

    @Test
    void ardFeainnJoinsTheMeleeRowWhenAGoldAristocratIsPlayed() {
        // p0: deck 0 ard feainn, 1 ceallach, 2 thirsty dame | p1: 3
        var gold = Given.state().deck(0, card(ARD_FEAINN)).hand(0, card(CEALLACH_DYFFRYN), card(THIRSTY_DAME))
                .hand(1, unit(3, 1)).build();
        var bronze = gold.copy();
        play(gold, 1, Row.RANGED);
        assertEquals(Zone.MELEE, gold.zoneOf(0));
        play(bronze, 2, Row.RANGED);
        assertEquals(Zone.DECK, bronze.zoneOf(0));
    }
}
