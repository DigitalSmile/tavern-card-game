package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VESEMIR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.SELECTIVE_MUTATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.SIEGE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralPriceOfPowerCards] (the Price of Power set, ADR 0029). Ids: player 0's cards in the order added,
/// then player 1's; created cards follow.
@Tag("data")
class NeutralPriceOfPowerCardsTest {

    @Test
    void teleportationResetsAGoldAndReplaysABronze() {
        // p0: 0 teleportation, 1, 2 vesemir melee, 3 falcon melee | p1: 4
        var state = Given.state().hand(0, card(TELEPORTATION), unit(1, 1)).melee(0, card(VESEMIR), card(IRON_FALCON_INFANTRY))
                .hand(1, unit(4, 1)).build();
        state.setPower(2, 12);
        special(state, 0);
        choose(state, 2);
        assertEquals(state.def(2).power(), state.power(2));

        // p0: 0 teleportation, 1, 2 falcon melee | p1: 3
        var bronze = Given.state().hand(0, card(TELEPORTATION), unit(1, 1)).melee(0, card(IRON_FALCON_INFANTRY))
                .hand(1, unit(3, 1)).build();
        bronze.setPower(2, 9);
        special(bronze, 0);
        choose(bronze, 2);
        choose(bronze, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, bronze.zoneOf(2));
        assertEquals(4 + 1, bronze.power(2), "replayed at base power, then its own turn-end boost alone on the row");
    }

    @Test
    void megascopeCopiesTheChosenBronzeAfterTwoTurns() {
        // p0: 0 megascope, 1 falcon melee, 2, 3 | p1: 4
        var state = Given.state().hand(0, card(MEGASCOPE)).melee(0, card(IRON_FALCON_INFANTRY)).hand(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        apply(state, new Pass());
        play(state, 2, Row.MELEE);
        assertEquals(2, state.zoneSize(0, Zone.RANGED), "the second turn end fires the Timer");
        assertEquals(IRON_FALCON_INFANTRY, state.def(state.cardAt(0, Zone.RANGED, 1)).id());
    }

    @Test
    void bearificationTurnsAnArtifactIntoAnElderBear() {
        // p0: 0 bearification, 1, 2 megascope ranged | p1: 3 megascope ranged, 4
        var state = Given.state().hand(0, card(BEARIFICATION), unit(1, 1)).ranged(0, card(MEGASCOPE))
                .ranged(1, card(MEGASCOPE)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 3);
        assertEquals(ELDER_BEAR, state.def(3).id());
        assertEquals(state.def(3).power(), state.power(3), "an enemy bear gets no boost");

        var own = Given.state().hand(0, card(BEARIFICATION), unit(1, 1)).ranged(0, card(MEGASCOPE)).hand(1, unit(3, 1))
                .build();
        special(own, 0);
        choose(own, 2);
        assertEquals(own.def(2).power() + 4, own.power(2));
    }

    @Test
    void theMushyTrufflePlaysABondedCopyAndPoursGoldenFroth() {
        // p0: 0 truffle, 1 falcon, 2 | p1: 3
        var state = Given.state().hand(0, card(THE_MUSHY_TRUFFLE), card(IRON_FALCON_INFANTRY), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(IRON_FALCON_INFANTRY), options(state));
        choose(state, IRON_FALCON_INFANTRY);
        choose(state, Row.MELEE.ordinal());
        assertEquals(IRON_FALCON_INFANTRY, state.def(state.cardAt(0, Zone.MELEE, 0)).id());

        // p0: 0 truffle ranged, 1 (3) melee, 2 | p1: 3
        var froth = Given.state().ranged(0, card(THE_MUSHY_TRUFFLE)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        froth.setCharges(0, 1);
        order(froth, 0);
        choose(froth, 1);
        assertEquals(5, froth.power(1));
    }

    @Test
    void alissaShufflesASpecialBackTwiceIfBronze() {
        // p0: 0 alissa, 1, graveyard 2 bomb, 3 mutation | p1: 4
        var state = Given.state().hand(0, card(ALISSA_HENSON), unit(1, 1)).graveyard(0, card(DIMERITIUM_BOMB), card(SELECTIVE_MUTATION))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 2);
        assertEquals(2, state.zoneSize(0, Zone.DECK), "the bomb and a copy");

        var gold = Given.state().hand(0, card(ALISSA_HENSON), unit(1, 1)).graveyard(0, card(SELECTIVE_MUTATION))
                .hand(1, unit(3, 1)).build();
        play(gold, 0, Row.MELEE);
        choose(gold, 2);
        assertEquals(1, gold.zoneSize(0, Zone.DECK));
        assertTrue(gold.pendingChoice().isEmpty());
    }

    @Test
    void dwimveandraTurnsAnAlliedScenarioToItsLastChapter() {
        // p0: 0 siege (melee), 1 dwimveandra | p1: 2
        var state = Given.state().melee(0, card(SIEGE)).hand(0, card(DWIMVEANDRA)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(1, state.counter(0));

        var noLocation = Given.state().hand(0, card(DWIMVEANDRA)).hand(1, unit(2, 1)).build();
        play(noLocation, 0, Row.RANGED);
        assertTrue(noLocation.pendingChoice().isEmpty(), "no allied Location: no question");
    }
}
