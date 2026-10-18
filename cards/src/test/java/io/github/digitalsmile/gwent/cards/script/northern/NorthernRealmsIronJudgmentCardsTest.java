package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_KNIFE_JUGGLER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BALLISTA;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsIronJudgmentCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 16 (the Iron Judgment set, ADR 0028). Ids: player 0's cards in
/// the order added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsIronJudgmentCardsTest {

    @Test
    void shaniBringsBackABronzeHumanDoomed() {
        // p0: 0 shani, 1, graveyard 2 commando, 3 ballista | p1: 4
        var state = Given.state().hand(0, card(SHANI), unit(1, 1)).graveyard(0, card(BLUE_STRIPES_COMMANDO), card(BALLISTA))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        order(state, 0);
        assertEquals(List.of(2), options(state), "bronze Humans only");
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(7, state.cooldown(0));
    }

    @Test
    void trollololoArmsUpOnAlliedOrdersAndTurnsArmorIntoPower() {
        // p0: 0 troll melee, 1 juggler, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(TROLLOLOLO)).hand(0, card(IRON_FALCON_KNIFE_JUGGLER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setArmor(0, 2);
        state.setCharges(0, 1);
        play(state, 1, Row.MELEE);
        order(state, 1);
        choose(state, 3);
        assertEquals(3, state.armor(0), "an allied Order");
        order(state, 0);
        assertEquals(0, state.armor(0));
        assertEquals(5 + 3, state.power(0));
    }

    @Test
    void donimirComesWithDefenderAndShield() {
        // p0: 0 donimir, 1 | p1: 2
        var state = Given.state().hand(0, card(DONIMIR_OF_TROY), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }
}
