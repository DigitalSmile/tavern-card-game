package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BALLISTA;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsPriceOfPowerCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 17 (the Price of Power set, ADR 0029). Ids: player 0's cards in
/// the order added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsPriceOfPowerCardsTest {

    @Test
    void castingContestBoostsAndRearmsABronzeOrder() {
        // p0: 0 contest, 1, 2 ballista melee | p1: 3 (9) melee, 4
        var state = Given.state().hand(0, card(CASTING_CONTEST), unit(1, 1)).melee(0, card(BALLISTA))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setCharges(2, 0);
        special(state, 0);
        choose(state, 2);
        assertEquals(state.def(2).power() + 5, state.power(2));
        assertTrue(state.hasStatus(2, Status.ZEAL));
        assertTrue(canUseOrder(state, 2), "its Order is back");
    }

    @Test
    void chapterOfWizardsRemembersTheRunewordMageAndCopiesIt() {
        // p0: 0 chapter, 1, 2 | p1: 3
        var state = Given.state().hand(0, card(CHAPTER_OF_WIZARDS), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        int mage = options(state).getFirst();
        choose(state, mage);
        choose(state, Row.MELEE.ordinal());
        assertEquals(mage, state.counter(0), "the Runeword Mage was a bronze allied Mage play");
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        order(state, 0);
        assertEquals(mage, state.def(state.cardAt(0, Zone.RANGED, 1)).id());
    }

    @Test
    void raffardsVengeanceFiresWhenItsCrewGrows() {
        // p0: 0 commando melee, 1 raffard melee, 2 commando, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(BLUE_STRIPES_COMMANDO), card(RAFFARDS_VENGEANCE))
                .hand(0, card(BLUE_STRIPES_COMMANDO), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(3, state.power(4), "two Soldiers around it: Crew");
    }

    @Test
    void raffardsVengeancePlaysABronzeFromTheHandAndDraws() {
        // p0: 0 raffard melee, 1 commando, 2, deck 3 | p1: 4
        var state = Given.state().melee(0, card(RAFFARDS_VENGEANCE)).hand(0, card(BLUE_STRIPES_COMMANDO), unit(2, 1))
                .deck(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(Zone.HAND, state.zoneOf(3));
        assertEquals(5, state.cooldown(0));
    }
}
