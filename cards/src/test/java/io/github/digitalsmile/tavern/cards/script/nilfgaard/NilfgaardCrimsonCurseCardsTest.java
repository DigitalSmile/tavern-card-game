package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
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
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.SYANNA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.VIVIENNE_ORIOLE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.EMISSARY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardCrimsonCurseCards] (the Crimson Curse set, ADR 0024). Ids: player 0's cards in the order added,
/// then player 1's; created cards follow.
@Tag("data")
class NilfgaardCrimsonCurseCardsTest {

    @Test
    void duchessInformantCopiesALoyalBronzeEnemy() {
        // p0: 0 informant, 1 | p1: 2 commando, 3 emissary (Disloyal) melee, 4
        var state = Given.state().hand(0, card(DUCHESS_INFORMANT), unit(1, 1))
                .melee(1, card(BLUE_STRIPES_COMMANDO), card(EMISSARY)).hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.RANGED, 0));
        assertEquals(1, state.sideOf(0), "Disloyal");
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        int copy = state.cardAt(0, Zone.MELEE, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(copy).id());
    }

    @Test
    void miltonRemembersTheLastBoostHeGaveAnEnemyThisRound() {
        // p0: 0 milton, 1 | p1: 2 (4) melee, 3
        var state = Given.state().hand(0, card(MILTON_DE_PEYRAC_PEYRAN), unit(1, 1)).melee(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(7, state.power(2));
        assertEquals(8, state.power(0));
        apply(state, new Pass());
        order(state, 0);
        assertEquals(11, state.power(0));
    }

    @Test
    void palmerinPlaysTheTopCardAndBoostsAnUnboostedEnemyByItsCost() {
        // p0: 0 palmerin, 1, deck 2 (3), 3 commando top | p1: 4 (5), 5 (9, boosted) melee, 6
        var state = Given.state().hand(0, card(PALMERIN_DE_LAUNFAL), unit(1, 1))
                .deck(0, unit(2, 3), card(BLUE_STRIPES_COMMANDO)).melee(1, unit(4, 5), unit(5, 5)).hand(1, unit(6, 1))
                .build();
        state.setPower(5, 9);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(4), options(state), "unboosted only");
        choose(state, 4);
        assertEquals(5 + 6, state.power(4));
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(3));
    }

    @Test
    void palmerinChoosesFromTheTopThreeWithMilton() {
        // p0: 0 palmerin, 1 milton melee, deck 2 (3), 3 (3), 4 commando, 5 (3) top, 6 | p1: 7 (5) melee, 8
        var state = Given.state().hand(0, card(PALMERIN_DE_LAUNFAL)).melee(0, card(MILTON_DE_PEYRAC_PEYRAN))
                .deck(0, unit(2, 3), unit(3, 3), card(BLUE_STRIPES_COMMANDO), unit(5, 3)).hand(0, unit(6, 1))
                .melee(1, unit(7, 5)).hand(1, unit(8, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 7);
        assertEquals(List.of(5, 4, 3), options(state), "the top 3, top first");
        choose(state, 4);
        assertEquals(5 + 6, state.power(7));
    }

    @Test
    void roderickPlaysOneOfTwoRandomGoldsFromTheDeck() {
        // p0: 0 roderick, 1, deck 2 syanna, 3 vivienne, 4 (bronze) | p1: 5
        var state = Given.state().hand(0, card(RODERICK_OF_DUN_TYNNE), unit(1, 1))
                .deck(0, card(SYANNA), card(VIVIENNE_ORIOLE), unit(4, 1)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(2, 3), options(state).stream().sorted().toList());
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertTrue(state.zoneOf(2).isRow());
        assertEquals(0, state.sideOf(2));
    }

    @Test
    void tourneyShaelmaarHuntsNilfgaardOrCountsForeignAllies() {
        // p0: 0 shaelmaar, 1 | p1: 2 emissary (Nilfgaard), 3 (5) melee, 4
        var melee = Given.state().hand(0, card(TOURNEY_SHAELMAAR), unit(1, 1)).melee(1, card(EMISSARY), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2), options(melee));

        // p0: 0 shaelmaar, 1 emissary (Nilfgaard), 2 (3) melee, 3 | p1: 4 (the leader is Northern Realms)
        var ranged = Given.state().hand(0, card(TOURNEY_SHAELMAAR)).melee(0, card(EMISSARY), unit(2, 3))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(5 + 2, ranged.power(0), "one foreign ally besides itself");
    }

    @Test
    void fangsOfTheEmpirePoisons() {
        var state = Given.state().hand(0, card(FANGS_OF_THE_EMPIRE), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.POISON);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void imperialDivinerPurifies() {
        var state = Given.state().hand(0, card(IMPERIAL_DIVINER), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void tourneyJoustHurtsEnemiesAndShieldsAllies() {
        // p0: 0 joust, 1 joust, 2 (2) melee | p1: 3 (9) shielded, 4, 5
        var state = Given.state().hand(0, card(TOURNEY_JOUST), card(TOURNEY_JOUST)).melee(0, unit(2, 2))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.addStatus(3, Status.SHIELD);
        special(state, 0);
        choose(state, 3);
        assertEquals(5, state.power(3));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 2);
        assertEquals(6, state.power(2));
        assertTrue(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void toussaintoisKnightErrantHitsBigUnitsForFour() {
        var state = Given.state().hand(0, card(TOUSSAINTOIS_KNIGHT_ERRANT), unit(1, 1)).melee(1, unit(2, 6), unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(2, state.power(2));
    }

    @Test
    void vivienneSetsPowerToProvisionCost() {
        var state = Given.state().hand(0, card(VIVIENNE_DE_TABRIS), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(4, state.power(2));
    }
}
