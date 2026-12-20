package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.SVALBLOD_RAVAGER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeThronebreakerCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Thronebreaker set's Skellige cards (ADR 0112). Ids: player 0's cards in the order added, then
/// player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeThronebreakerCardsTest {

    @Test
    void lippyGudmundSwapsTheGraveyardWithTheDeck() {
        // p0: 0 lippy, 1; deck 2, 3; graveyard 4, 5, 6 | p1: 7
        var given = Given.state().hand(0, card(LIPPY_GUDMUND), unit(1, 1)).deck(0, unit(2, 2), unit(3, 3))
                .graveyard(0, unit(4, 4), unit(5, 5), unit(6, 6)).hand(1, unit(7, 1));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(3)));
        assertEquals(List.of(Zone.DECK, Zone.DECK, Zone.DECK), List.of(state.zoneOf(4), state.zoneOf(5), state.zoneOf(6)));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(Zone.DECK, melee.zoneOf(2), "Deploy (Ranged) only");
    }

    @Test
    void dagurTwoBladesGrowsWheneverAnEnemyTakesDamageWhileOnMelee() {
        // p0: 0 dagur melee, 1 ravager, 2 | p1: 3 (5) melee, 4
        var given = Given.state().melee(0, card(DAGUR_TWO_BLADES)).hand(0, card(SVALBLOD_RAVAGER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(5, state.power(0));

        var ranged = Given.state().ranged(0, card(DAGUR_TWO_BLADES)).hand(0, card(SVALBLOD_RAVAGER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(ranged, 1, Row.MELEE);
        choose(ranged, 3);
        assertEquals(4, ranged.power(0), "Melee only");
    }
}
