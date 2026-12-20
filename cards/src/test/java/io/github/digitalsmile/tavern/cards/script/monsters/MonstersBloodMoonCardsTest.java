package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBloodMoonCards.DETTLAFF_VAN_DER_ERETEIN;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.EKIMMARA;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Dettlaff van der Eretein (ADR 0111). Ids: player 0's cards in the order added, then player 1's;
/// spawned cards follow.
@Tag("data")
class MonstersBloodMoonCardsTest {

    @Test
    void dettlaffSpawnsABloodMoonLongerForEachAdjacentVampire() {
        // p0: 0 ekimmara melee, 1 dettlaff, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(EKIMMARA)).hand(0, card(DETTLAFF_VAN_DER_ERETEIN), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        var events = choose(state, new RowRef(1, Row.MELEE).code());
        assertTrue(events.contains(new RowEffectSpawned(1, Row.MELEE, RowEffect.BLOOD_MOON, 3)), "2 + 1 adjacent Vampire");
        assertEquals(Optional.of(RowEffect.BLOOD_MOON), state.rowEffect(1, Row.MELEE));
        assertEquals(-2, state.vitality(3), "the Moon rose at the start of p1's turn");
    }

    @Test
    void dettlaffsOrderHitsABleedingEnemyAndHisDeathblowSpawnsAnEkimmara() {
        // p0: 0 dettlaff melee, 1 | p1: 2 (1) melee bleeding, 3 (5) melee, 4
        var state = Given.state().melee(0, card(DETTLAFF_VAN_DER_ERETEIN)).hand(0, unit(1, 1))
                .melee(1, unit(2, 1), unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setVitality(2, -2);
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(2), options(state), "an enemy with Bleeding");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        var ekimmaras = IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == EKIMMARA).boxed().toList();
        assertEquals(1, ekimmaras.size());
        assertEquals(Zone.MELEE, state.zoneOf(ekimmaras.getFirst()));
        assertEquals(0, state.sideOf(ekimmaras.getFirst()));
    }
}
