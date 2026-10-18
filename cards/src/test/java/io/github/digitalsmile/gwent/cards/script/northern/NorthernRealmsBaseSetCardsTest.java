package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.React;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.DATA;
import static io.github.digitalsmile.gwent.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.KAEDWENI_REVENANT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 slice 13 (the base set, ADR 0023). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow. Blue Stripes Commando stands in for a bronze
/// Human Soldier without a Deploy.
@Tag("data")
class NorthernRealmsBaseSetCardsTest {

    @Test
    void banArdTutorGrowsOnUniqueSpecialsOnly() {
        for (boolean unique : new boolean[]{true, false}) {
            // p0: 0 tutor melee, 1 swallow, 2, (deck 3 swallow) | p1: 3 or 4
            var given = Given.state().melee(0, card(BAN_ARD_TUTOR)).hand(0, card(SWALLOW), unit(2, 1));
            var state = (unique ? given : given.deck(0, card(SWALLOW))).hand(1, unit(9, 1)).build();
            special(state, 1);
            choose(state, 0);
            assertEquals(4 + 6 + (unique ? 2 : 0), state.power(0), "unique: " + unique);
        }
    }

    @Test
    void bloodyFlailTradesBleedingForDamagePerSoldier() {
        // p0: 0 flail, 1, 2 commandos melee | p1: 3 (20) melee, 4
        var state = Given.state().hand(0, card(BLOODY_FLAIL)).melee(0, card(BLUE_STRIPES_COMMANDO),
                card(BLUE_STRIPES_COMMANDO)).melee(1, unit(3, 20)).hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(18, state.power(3));
        assertEquals(-6, state.vitality(3), "Bleeding (6)");
    }

    @Test
    void draugTurnsTheHumansOfARowIntoRevenantsKeepingTheirPower() {
        // p0: 0 draug melee, 1 commando (9), 2 (3) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(DRAUG)).ranged(0, card(BLUE_STRIPES_COMMANDO), unit(2, 3))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(1, 9);
        order(state, 0);
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(KAEDWENI_REVENANT, state.def(1).id());
        assertEquals(9, state.power(1));
        assertEquals(2, state.def(2).id(), "not a Human");
    }

    @Test
    void kingFoltestCopiesABoostedBronzeIntoTheDeckAndBoostsToHisRight() {
        // p0: 0 foltest, 1 commando melee, 2 swallow, 3 | p1: 4
        var state = Given.state().melee(0, card(KING_FOLTEST), card(BLUE_STRIPES_COMMANDO))
                .hand(0, card(SWALLOW), unit(3, 1)).hand(1, unit(4, 1)).build();
        special(state, 2);
        choose(state, 1);
        assertEquals(5 + 6 + 1, state.power(1), "Swallow, then Foltest's turn end");
        int copy = state.cardAt(0, Zone.DECK, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(copy).id());
        assertEquals(1, state.zoneSize(0, Zone.DECK), "once per turn: the turn-end boost made no second copy");
        assertEquals(5, state.power(copy), "Swallow is Neutral: no Devotion");
    }

    @Test
    void madKiyanHitsByItsBoostAndResetsOnAKill() {
        // p0: 0 kiyan (9) melee, 1 | p1: 2 (3) melee, 3
        var state = Given.state().melee(0, card(MAD_KIYAN)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 9);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(6, state.power(0), "Deathblow: reset");
    }

    @Test
    void pavettaShufflesABronzeAndItsCopiesBack() {
        // p0: 0 pavetta, 1, graveyard 2, 3 commandos, 4 swallow | p1: 5
        var state = Given.state().hand(0, card(PRINCESS_PAVETTA), unit(1, 1))
                .graveyard(0, card(BLUE_STRIPES_COMMANDO), card(BLUE_STRIPES_COMMANDO), card(SWALLOW))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "bronze non-Neutral units");
        choose(state, 2);
        assertEquals(List.of(Zone.DECK, Zone.DECK, Zone.GRAVEYARD),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void priscillaHealsByFourOrBoostsWhenInspiredAndResetsTheCooldown() {
        // p0: 0 priscilla, 1 (5) melee, 2 | p1: 3
        var given = Given.state().melee(0, card(PRISCILLA), unit(1, 5)).hand(0, unit(2, 1)).hand(1, unit(3, 1));
        var heal = given.build();
        heal.setCharges(0, 1);
        heal.setPower(1, 2);
        heal.setCooldown(1, 3);
        order(heal, 0);
        choose(heal, 1);
        assertEquals(5, heal.power(1), "healed up to its base power");
        assertEquals(0, heal.cooldown(1));

        var inspired = given.build();
        inspired.setCharges(0, 1);
        inspired.setPower(0, 7);
        inspired.setPower(1, 2);
        order(inspired, 0);
        choose(inspired, 1);
        assertEquals(6, inspired.power(1), "boosted");
    }

    @Test
    void rocheMercilessGainsZealOnAKillAndSpawnsACommando() {
        // p0: 0 roche, 1 | p1: 2 (2) melee, 3
        var state = Given.state().hand(0, card(ROCHE_MERCILESS), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        order(state, 0);
        int spawned = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(spawned).id());
    }

    @Test
    void sabrinasInfernoRepeatsOnceAfterAKillAndSparesSpecters() {
        // p0: 0 inferno, 1, 2 (1), 3 (3) melee | p1: 4 (1), 5 (5), 6 revenant melee, 7
        var state = Given.state().hand(0, card(SABRINAS_INFERNO), unit(1, 1)).melee(0, unit(2, 1), unit(3, 3))
                .melee(1, unit(4, 1), unit(5, 5), card(KAEDWENI_REVENANT)).hand(1, unit(7, 1)).build();
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(4)));
        assertEquals(List.of(1, 3, 4), List.of(state.power(3), state.power(5), state.power(6)), "two passes");

        // p0: 0 inferno, 1, 2 (3) melee | p1: 3 (5) melee, 4
        var noKill = Given.state().hand(0, card(SABRINAS_INFERNO), unit(1, 1)).melee(0, unit(2, 3))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(noKill, 0);
        assertEquals(List.of(2, 4), List.of(noKill.power(2), noKill.power(3)), "one pass");
    }

    @Test
    void vandergriftsBladeStoresTheVictimsPowerForTheNextUnit() {
        // p0: 0 blade, 1 (2), 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(VANDERGRIFTS_BLADE), unit(1, 2), unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(5, state.counter(0), "stored");
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        assertEquals(2 + 5, state.power(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "destroyed itself");
    }

    @Test
    void vandergriftsBladeWaitsWhenThePlayedUnitIsAlreadyGone() {
        // p0: 0 blade ranged, 1 (2) graveyard, 2 (1) | p1: 3
        var state = Given.state().ranged(0, card(VANDERGRIFTS_BLADE)).graveyard(0, unit(1, 2)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCounter(0, 5);
        var resolver = new EffectResolver(REGISTRY, DATA.pool());
        var produced = new ArrayList<Effect>();
        resolver.resolve(state, new React(0, Reaction.UNIT_PLAYED, 0, 1, 0), 0, produced, new ArrayList<Event>());
        assertTrue(produced.isEmpty(), "the unit played was killed before the Blade reacted: no boost, no destruction");
        play(state, 2, Row.MELEE);
        assertEquals(1 + 5, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }
}
