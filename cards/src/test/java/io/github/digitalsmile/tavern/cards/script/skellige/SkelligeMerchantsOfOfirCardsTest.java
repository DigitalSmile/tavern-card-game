package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.RADEYAH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeLeaderCards.RAGE_OF_THE_SEA;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.CROW;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_CONDENSE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_SPREAD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Merchants of Ofir set's Skellige cards (slice 3c). Ids: player 0's cards in the order added, then
/// player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class SkelligeMerchantsOfOfirCardsTest {

    @Test
    void maskOfUroborosDrawsDiscardsAndSpawnsTwoCrowsOnMelee() {
        // p0: 0 mask melee, 1, 2, deck 3 | p1: 4
        var state = Given.state().melee(0, card(MASK_OF_UROBOROS)).hand(0, unit(1, 1), unit(2, 1)).deck(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1, 2, 3), options(state), "the drawn card too");
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        var crows = crows(state, 0, Row.MELEE);
        assertEquals(2, crows.size());
        assertTrue(crows.stream().allMatch(id -> state.hasStatus(id, Status.DOOMED)));
    }

    @Test
    void radeyahSpawnsMaskOfUroborosForSkellige() {
        // p0: 0 radeyah, 1 | p1: 2
        var state = Given.state().leader(0, card(RAGE_OF_THE_SEA)).hand(0, card(RADEYAH), unit(1, 1))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(MASK_OF_UROBOROS, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
    }

    @Test
    void inGedyneithsShadowTellsItsStoryAsDruidsArePlayed() {
        // p0: 0 shadow, 1 preacher, 2 preacher, 3 | p1: 4 (10) melee, 5, 6, 7
        var state = Given.state().hand(0, card(IN_GEDYNEITHS_SHADOW), card(CROW_CLAN_PREACHER),
                        card(CROW_CLAN_PREACHER), unit(3, 1)).melee(1, unit(4, 10))
                .hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        int spawned = state.instanceCount() - 1;
        assertEquals(CROW_CLAN_PREACHER, state.def(spawned).id(), "Prologue");
        assertEquals(Zone.MELEE, state.zoneOf(spawned));
        play(state, 5, Row.MELEE);
        play(state, 1, Row.RANGED);
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(3, crows(state, 0, Row.RANGED).size(), "Chapter 1: Rhizome, with a Druid");
        play(state, 6, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, 4);
        assertEquals(16, state.power(4), "Chapter 2: Mardroeme");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "Doomed, the story told");
    }

    @Test
    void crowmotherBringsTwoCrowsAndReturnsFromTheGraveyardOnAlchemy() {
        // p0: 0 crowmother, 1 | p1: 2
        var deploy = Given.state().hand(0, card(CROWMOTHER), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(deploy, 0, Row.MELEE);
        assertEquals(2, crows(deploy, 0, Row.MELEE).size());

        // p0: graveyard 0 crowmother, 1 mardroeme, 2 | p1: 3 (5) melee, 4
        var summon = Given.state().graveyard(0, card(CROWMOTHER)).hand(0, card(MARDROEME), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(summon, 1);
        choose(summon, 3);
        assertTrue(summon.zoneOf(0).isRow(), "summoned to a random allied row");
        assertEquals(0, summon.sideOf(0));
    }

    @Test
    void gigascorpionDecoctionCondensesOnOneUnitOrSpreadsOverAnEnemyRow() {
        // p0: 0 preacher melee, 1 decoction, 2 | p1: 3 (10) melee, 4 (10) melee, 5
        var given = Given.state().melee(0, card(CROW_CLAN_PREACHER)).hand(0, card(GIGASCORPION_DECOCTION), unit(2, 1))
                .melee(1, unit(3, 10), unit(4, 10)).hand(1, unit(5, 1));
        var condense = given.build();
        special(condense, 1);
        assertEquals(List.of(GIGASCORPION_DECOCTION_CONDENSE, GIGASCORPION_DECOCTION_SPREAD), options(condense));
        choose(condense, GIGASCORPION_DECOCTION_CONDENSE);
        assertEquals(List.of(0, 3, 4), options(condense));
        choose(condense, 3);
        assertEquals(4, condense.power(3));
        assertEquals(card(CROW_CLAN_PREACHER).power() + 1, condense.power(0), "one Alchemy card played");

        var spread = given.build();
        special(spread, 1);
        choose(spread, GIGASCORPION_DECOCTION_SPREAD);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(spread));
        choose(spread, new RowRef(1, Row.MELEE).code());
        assertEquals(14, spread.power(3) + spread.power(4));
    }

    @Test
    void crowsEyeRhizomeSpawnsTwoCrowsOrThreeWithADruid() {
        // p0: 0 rhizome, 1 | p1: 2
        var plain = Given.state().hand(0, card(CROWS_EYE_RHIZOME), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(plain, 0);
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code()), options(plain));
        choose(plain, new RowRef(0, Row.RANGED).code());
        assertEquals(2, crows(plain, 0, Row.RANGED).size());

        // p0: 0 preacher melee, 1 rhizome, 2 | p1: 3
        var druid = Given.state().melee(0, card(CROW_CLAN_PREACHER)).hand(0, card(CROWS_EYE_RHIZOME), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(druid, 1);
        choose(druid, new RowRef(0, Row.MELEE).code());
        assertEquals(3, crows(druid, 0, Row.MELEE).size());
    }

    @Test
    void crowClanDruidTradesACrowForADoomedAlchemyFromTheGraveyard() {
        // p0: 0 crow melee, graveyard 1 mardroeme, 2 druid, 3 | p1: 4 (10) melee, 5
        var state = Given.state().melee(0, card(CROW)).graveyard(0, card(MARDROEME)).hand(0, card(CROW_CLAN_DRUID),
                unit(3, 1)).melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 2, Row.MELEE);
        assertTrue(canUseOrder(state, 2), "Zeal");
        order(state, 2);
        assertEquals(List.of(0), options(state), "an allied Crow");
        choose(state, 0);
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, 4);
        assertEquals(16, state.power(4));
        assertEquals(Zone.BANISHED, state.zoneOf(1), "Doomed");
    }

    @Test
    void crowClanPreacherGrowsOnAlchemyByTwoWhenBonded() {
        // p0: 0 preacher melee, 1 rhizome, 2 | p1: 3
        var single = Given.state().melee(0, card(CROW_CLAN_PREACHER)).hand(0, card(CROWS_EYE_RHIZOME), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(single, 1);
        choose(single, new RowRef(0, Row.RANGED).code());
        assertEquals(card(CROW_CLAN_PREACHER).power() + 1, single.power(0));

        // p0: 0 preacher melee, 1 preacher melee, 2 rhizome, 3 | p1: 4
        var bonded = Given.state().melee(0, card(CROW_CLAN_PREACHER), card(CROW_CLAN_PREACHER))
                .hand(0, card(CROWS_EYE_RHIZOME), unit(3, 1)).hand(1, unit(4, 1)).build();
        special(bonded, 2);
        choose(bonded, new RowRef(0, Row.RANGED).code());
        assertEquals(card(CROW_CLAN_PREACHER).power() + 2, bonded.power(0));
        assertEquals(card(CROW_CLAN_PREACHER).power() + 2, bonded.power(1));
    }

    @Test
    void crowMessengerSummonsItsCopiesFromTheGraveyardAndWithAlchemyFromTheDeck() {
        // p0: graveyard 0, 1 messengers, deck 2 messenger, 3 messenger, 4 | p1: 5
        var plain = Given.state().graveyard(0, card(CROW_MESSENGER), card(CROW_MESSENGER)).deck(0, card(CROW_MESSENGER))
                .hand(0, card(CROW_MESSENGER), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(plain, 3, Row.MELEE);
        assertEquals(List.of(Zone.MELEE, Zone.MELEE, Zone.DECK), List.of(plain.zoneOf(0), plain.zoneOf(1),
                plain.zoneOf(2)));

        // p0: graveyard 0 messenger, deck 1 messenger, 2 messenger, 3 mardroeme | p1: 4
        var alchemy = Given.state().graveyard(0, card(CROW_MESSENGER)).deck(0, card(CROW_MESSENGER))
                .hand(0, card(CROW_MESSENGER), card(MARDROEME)).hand(1, unit(4, 1)).build();
        play(alchemy, 2, Row.RANGED);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(alchemy.zoneOf(0), alchemy.zoneOf(1)));
    }

    @Test
    void axelThreeEyesPlaysARhizomeOnMeleeAndTurnsCrowsIntoMessengersOnRanged() {
        // p0: 0 axel, 1 | p1: 2
        var melee = Given.state().hand(0, card(AXEL_THREE_EYES), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, new RowRef(0, Row.MELEE).code());
        assertEquals(3, crows(melee, 0, Row.MELEE).size(), "Axel is a Druid");

        // p0: 0 crow ranged, 1 (3) ranged, 2 crow ranged, 3 axel, 4 | p1: 5
        var ranged = Given.state().ranged(0, card(CROW), unit(1, 3), card(CROW)).hand(0, card(AXEL_THREE_EYES),
                unit(4, 1)).hand(1, unit(5, 1)).build();
        apply(ranged, new PlayCard(3, Row.RANGED, 1));
        assertEquals(CROW_MESSENGER, ranged.def(0).id(), "adjacent");
        assertEquals(CROW, ranged.def(2).id(), "not adjacent: still a Crow");
    }

    /// The Crows on `side`'s `row`.
    private static List<Integer> crows(GameState state, int side, Row row) {
        return Board.row(state, side, row).stream().filter(id -> state.def(id).id() == CROW).toList();
    }
}
