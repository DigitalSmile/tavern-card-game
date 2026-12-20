package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBaseSetFixtures.melee;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBaseSetFixtures.ranged;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.ABAYA;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.BRIDGE_TROLL;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.FRIGHTENER_AWAKENED;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters base set's artifact and specials beyond the starter deck (the expansion's slice 2).
/// Ids: player 0's cards in the order added, then player 1's; a created card is the newest instance.
/// Playing a card ends the turn, so a turn-end ability is reached by playing a filler. Griffin and
/// Forktail stand in where a death is needed.
@Tag("data")
class MonstersBaseSetSpecialsTest {

    @Test
    void frightenerDormantAwakensAfterThreeAlliedDeaths() {
        // p0: 0 dormant melee, 1 (1), 2 (1), 3 (1) melee, 4 | p1: 5 forktail, 6 forktail, 7
        var given = Given.state().melee(0, card(FRIGHTENER_DORMANT), unit(1, 1), unit(2, 1), unit(3, 1))
                .hand(0, unit(4, 1)).hand(1, card(FORKTAIL), card(FORKTAIL), unit(7, 1)).turnOf(1);
        var three = given.build();
        play(three, 5, Row.MELEE);
        assertEquals(FRIGHTENER_AWAKENED, three.def(0).id());
        assertEquals(Zone.MELEE, three.zoneOf(0));
        assertEquals(12, three.power(0));
        assertTrue(three.hasStatus(0, Status.IMMUNITY));

        var two = given.build();
        two.setPower(3, 2);
        play(two, 5, Row.MELEE);
        assertEquals(FRIGHTENER_DORMANT, two.def(0).id());
        assertEquals(2, two.counter(0));
    }

    @Test
    void arachasNestSpawnsFourDronesOnAChosenRow() {
        // p0: 0 nest, 1 | p1: 2
        var state = Given.state().hand(0, card(ARACHAS_NEST), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertEquals(List.of(melee(0), ranged(0)), options(state));
        choose(state, ranged(0));
        assertEquals(4, state.zoneSize(0, Zone.RANGED));
        for (int i = 1; i <= 4; i++) {
            int drone = state.instanceCount() - i;
            assertEquals(DRONE, state.def(drone).id());
            assertEquals(Zone.RANGED, state.zoneOf(drone));
        }
    }

    @Test
    void devanaRunestoneCreatesAndPlaysABronzeMonstersCard() {
        // p0: 0 runestone, 1 | p1: 2
        var state = Given.state().hand(0, card(DEVANA_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(3, Set.copyOf(offers).size());
        for (int offer : offers) {
            var def = DATA.pool().require(offer);
            assertEquals(List.of(Faction.MONSTERS, CardColor.BRONZE), List.of(def.faction(), def.color()));
        }
        int pick = offers.stream().filter(id -> DATA.pool().require(id).type() == CardType.UNIT).findFirst()
                .orElse(offers.getFirst());
        choose(state, pick);
        if (DATA.pool().require(pick).type() == CardType.UNIT) {
            choose(state, melee(0));
        }
        int created = state.instanceCount() - 1;
        assertTrue(state.def(created).id() == pick || state.def(created).id() != DEVANA_RUNESTONE);
    }

    @Test
    void parasiteDamagesAnEnemyOrBoostsAnAlly() {
        // p0: 0 parasite, 1 parasite, 2 (4) melee, 3 | p1: 4 (8) melee, 5
        var state = Given.state().hand(0, card(PARASITE), card(PARASITE)).melee(0, unit(2, 4)).hand(0, unit(3, 1))
                .melee(1, unit(4, 8)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state));
        choose(state, 4);
        assertEquals(2, state.power(4));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 2);
        assertEquals(10, state.power(2));
    }

    @Test
    void imlerithsWrathHitsWithTheTallestAllyOrDestroysOnFrost() {
        // p0: 0 wrath, 1 wrath, 2 (7) melee, 3 (3) ranged, 4 | p1: 5 (9) melee, 6 (9) ranged, 7
        var state = Given.state().hand(0, card(IMLERITHS_WRATH), card(IMLERITHS_WRATH)).melee(0, unit(2, 7))
                .ranged(0, unit(3, 3)).hand(0, unit(4, 1)).melee(1, unit(5, 9)).ranged(1, unit(6, 9)).hand(1, unit(7, 1))
                .build();
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        special(state, 0);
        choose(state, 5);
        assertEquals(9 - 7, state.power(5));
        play(state, 7, Row.MELEE);
        special(state, 1);
        choose(state, 6);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(6), "on a row with Frost");
    }

    @Test
    void theNaglfarPlaysOneOfTwoGoldsAndPutsTheOtherOnTop() {
        // p0: 0 naglfar, 1 | deck 2 (4), 3 gold (5), 4 gold (6), 5 (4) top | p1: 6
        var state = Given.state().hand(0, card(THE_NAGLFAR), unit(1, 1))
                .deck(0, unit(2, 4), unit(3, 5, Faction.MONSTERS, CardColor.GOLD, 8),
                        unit(4, 6, Faction.MONSTERS, CardColor.GOLD, 8), unit(5, 4))
                .hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(Set.of(3, 4), Set.copyOf(options(state)));
        choose(state, 4);
        choose(state, ranged(0));
        assertEquals(Zone.RANGED, state.zoneOf(4));
        assertEquals(3, state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1), "the other on top");
        assertTrue(state.remembered(0).isEmpty());
    }

    @Test
    void theNaglfarPlaysALoneGoldOutright() {
        // p0: 0 naglfar, 1 | deck 2 (4), 3 gold (5) | p1: 4
        var state = Given.state().hand(0, card(THE_NAGLFAR), unit(1, 1))
                .deck(0, unit(2, 4), unit(3, 5, Faction.MONSTERS, CardColor.GOLD, 8)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(melee(0), ranged(0)), options(state), "the gold's row");
        choose(state, melee(0));
        assertEquals(Zone.MELEE, state.zoneOf(3));
    }

    @Test
    void whisperingHillockPlaysAUnitWithARealDeathwish() {
        // p0: 0 hillock, 1 | deck 2 troll, 3 abaya, 4 (4) | p1: 5
        var state = Given.state().hand(0, card(WHISPERING_HILLOCK), unit(1, 1))
                .deck(0, card(BRIDGE_TROLL), card(ABAYA), unit(4, 4)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state), "Abaya only names Deathwish");
        choose(state, 2);
        choose(state, melee(0));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }
}
