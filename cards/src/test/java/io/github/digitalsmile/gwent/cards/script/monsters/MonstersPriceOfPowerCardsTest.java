package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.NATURAL_SELECTION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersPriceOfPowerCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.GERNICHORA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.GERNICHORAS_FRUIT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Price of Power set and Gernichora (slice 3d). Sabbath: a row of 25 or more points.
/// Ids: player 0's cards in the order added, then player 1's; a spawned card is the newest instance. Playing a
/// card ends the turn, so a turn-end ability is reached by playing a filler.
@Tag("data")
class MonstersPriceOfPowerCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void sheWhoKnowsKeepsTheHighestBasePowerUnitIntoTheNextRound() {
        // p0: 0 she who knows melee, 1 (15) melee, 2 | p1: 3 (5) melee, 4
        var sabbath = Given.state().melee(0, card(SHE_WHO_KNOWS), unit(1, 15)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).passed(1).build();
        apply(sabbath, new Pass());
        assertEquals(2, sabbath.round());
        assertEquals(Zone.MELEE, sabbath.zoneOf(1), "Resilience");
        assertEquals(Zone.GRAVEYARD, sabbath.zoneOf(0));

        // p0: 0 she who knows melee, 1 (5) melee, 2 | p1: 3 (5) melee, 4
        var none = Given.state().melee(0, card(SHE_WHO_KNOWS), unit(1, 5)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).passed(1).build();
        apply(none, new Pass());
        assertEquals(Zone.GRAVEYARD, none.zoneOf(0), "10 and 5: no Sabbath");
        assertEquals(Zone.GRAVEYARD, none.zoneOf(1));
    }

    @Test
    void ratCatcheressShrinksWhenDamagedUnlessSabbathAndGrowsOnRelicts() {
        // p0: 0 rat catcheress melee, 1 gan ceann | p1: 2 natural selection, 3
        var state = Given.state().melee(0, card(RAT_CATCHERESS)).hand(0, card(GAN_CEANN))
                .hand(1, card(NATURAL_SELECTION), unit(3, 1)).turnOf(1).build();
        special(state, 2);
        choose(state, 0);
        assertEquals(power(RAT_CATCHERESS) - 1, state.basePower(0));
        assertEquals(power(RAT_CATCHERESS) - 4 - 1, state.power(0));
        play(state, 1, Row.RANGED);
        assertEquals(power(RAT_CATCHERESS), state.basePower(0), "a Relict played");
        assertEquals(power(RAT_CATCHERESS) - 4, state.power(0));

        // p0: 0 rat catcheress melee, 1 (20) melee, 2 | p1: 3 natural selection, 4
        var sabbath = Given.state().melee(0, card(RAT_CATCHERESS), unit(1, 20)).hand(0, unit(2, 1))
                .hand(1, card(NATURAL_SELECTION), unit(4, 1)).turnOf(1).build();
        special(sabbath, 3);
        choose(sabbath, 0);
        assertEquals(power(RAT_CATCHERESS), sabbath.basePower(0), "Sabbath cancels the shrinking");
    }

    @Test
    void ganCeannGrowsForEachAdjacentRelict() {
        // p0: 0 apprentice melee, 1 apprentice melee, 2 gan ceann | p1: 3
        var state = Given.state().melee(0, card(WITCH_APPRENTICE), card(WITCH_APPRENTICE)).hand(0, card(GAN_CEANN))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(power(GAN_CEANN) + 4, state.basePower(2));
        assertEquals(power(GAN_CEANN) + 4, state.power(2));
    }

    @Test
    void witchApprenticeGrowsWithSabbath() {
        // p0: 0 apprentice melee, 1 (21) melee, 2 | p1: 3
        var sabbath = Given.state().melee(0, card(WITCH_APPRENTICE), unit(1, 21)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(sabbath, 2, Row.RANGED);
        assertEquals(power(WITCH_APPRENTICE) + 2, sabbath.power(0));

        // p0: 0 apprentice melee, 1 (5) melee, 2 | p1: 3
        var none = Given.state().melee(0, card(WITCH_APPRENTICE), unit(1, 5)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(none, 2, Row.RANGED);
        assertEquals(power(WITCH_APPRENTICE), none.power(0));
    }

    @Test
    void bloodyMistressBecomesGernichoraBetweenTwoFruitsWhichGrowsOnThemAndTurnsBack() {
        // p0: 0 mistress melee, 1 (20) melee, 2, 3 | p1: 4, 5
        var state = Given.state().melee(0, card(BLOODY_MISTRESS), unit(1, 20)).hand(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setPower(0, 9);
        play(state, 2, Row.RANGED);
        assertEquals(GERNICHORA, state.def(0).id());
        assertEquals(9, state.power(0), "without changing power");
        var melee = state.cards(0, Zone.MELEE);
        assertEquals(List.of(GERNICHORAS_FRUIT, GERNICHORA, GERNICHORAS_FRUIT, 1),
                List.of(state.def(melee[0]).id(), state.def(melee[1]).id(), state.def(melee[2]).id(), melee[3]));
        play(state, 4, Row.MELEE);
        play(state, 3, Row.RANGED);
        assertEquals(9 + 2, state.power(0), "Sabbath: 1 for each allied Fruit");
        assertEquals(GERNICHORA, state.def(0).id());

        // p0: 0 gernichora melee, 1 | p1: 2
        var alone = Given.state().melee(0, card(GERNICHORA)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        alone.setPower(0, 3);
        play(alone, 1, Row.RANGED);
        assertEquals(BLOODY_MISTRESS, alone.def(0).id());
        assertEquals(3, alone.power(0));

        // p0: 0 mistress melee, 1 | p1: 2
        var weak = Given.state().melee(0, card(BLOODY_MISTRESS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(weak, 1, Row.RANGED);
        assertEquals(BLOODY_MISTRESS, weak.def(0).id(), "no Sabbath");
        assertEquals(List.of(), instancesOf(weak, GERNICHORAS_FRUIT));
    }

    @Test
    void mammunaBanishesAGraveyardUnitAndSummonsOrWithSabbathPlaysItsCopy() {
        // p0: 0 mammuna; graveyard 1 apprentice; deck 2 apprentice | p1: 3
        var state = Given.state().hand(0, card(MAMMUNA)).graveyard(0, card(WITCH_APPRENTICE))
                .deck(0, card(WITCH_APPRENTICE)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.BANISHED, state.zoneOf(1));
        assertEquals(power(MAMMUNA) + power(WITCH_APPRENTICE), state.power(0));
        assertEquals(Zone.MELEE, state.zoneOf(2), "Summoned to this row");

        // p0: 0 (20) melee, 1 mammuna; graveyard 2 apprentice; deck 3 apprentice | p1: 4
        var sabbath = Given.state().melee(0, unit(0, 20)).hand(0, card(MAMMUNA)).graveyard(0, card(WITCH_APPRENTICE))
                .deck(0, card(WITCH_APPRENTICE)).hand(1, unit(4, 1)).build();
        play(sabbath, 1, Row.MELEE);
        order(sabbath, 1);
        choose(sabbath, 2);
        choose(sabbath, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, sabbath.zoneOf(3), "20 + 2 + 4: Sabbath after the boost, the copy played");
    }

    @Test
    void selfeaterHalvesItsBasePowerIntoACopyAndGrowsOnRelicts() {
        // p0: 0 selfeater melee, 1 lesser witch | p1: 2
        var state = Given.state().melee(0, card(SELFEATER)).hand(0, card(LESSER_WITCH)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        int half = power(SELFEATER) / 2;
        assertEquals(List.of(half, half), List.of(state.basePower(0), state.power(0)));
        int copy = state.instanceCount() - 1;
        assertEquals(SELFEATER, state.def(copy).id());
        assertEquals(Zone.MELEE, state.zoneOf(copy));
        assertEquals(List.of(half, half), List.of(state.basePower(copy), state.power(copy)));
        play(state, 1, Row.RANGED);
        assertEquals(List.of(half + 1, half + 1), List.of(state.basePower(0), state.basePower(copy)), "a Relict");
    }

    @Test
    void bleedingEffigyBanishesAnEnemyGraveyardUnitToBoostAnAlly() {
        // p0: 0 effigy, 1 (1) melee | p1: graveyard 2 (6), 3 (8, gold); 4
        var state = Given.state().hand(0, card(BLEEDING_EFFIGY)).melee(0, unit(1, 1))
                .graveyard(1, unit(2, 6), unit(3, 8, Faction.MONSTERS, CardColor.GOLD, 9)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state), "bronze only");
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        choose(state, 1);
        assertEquals(7, state.power(1));

        // p0: 0 effigy, 1 mistress melee | p1: graveyard 2 (6), 3 (8, gold); 4
        var mistress = Given.state().hand(0, card(BLEEDING_EFFIGY)).melee(0, card(BLOODY_MISTRESS))
                .graveyard(1, unit(2, 6), unit(3, 8, Faction.MONSTERS, CardColor.GOLD, 9)).hand(1, unit(4, 1)).build();
        special(mistress, 0);
        assertEquals(List.of(2, 3), options(mistress), "gold too with Bloody Mistress");
    }

    @Test
    void yagaConsumesUnitsOfARisingProvisionCostWithZealOnSabbath() {
        // p0: 0 yaga, 1 (22, 6 provisions) melee | p1: 2 (3, 4 provisions) melee, 3
        var state = Given.state().hand(0, card(YAGA)).melee(0, unit(1, 22, Faction.NORTHERN_REALMS, CardColor.BRONZE, 6))
                .melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "Sabbath: Zeal");
        order(state, 0);
        assertEquals(List.of(2), options(state), "4 provisions");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(power(YAGA) + 3, state.power(0));
        assertEquals(1, state.counter(0), "now 5 provisions");

        // p0: 0 yaga, 1 (5) melee | p1: 2 (3) melee, 3
        var none = Given.state().hand(0, card(YAGA)).melee(0, unit(1, 5)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        play(none, 0, Row.MELEE);
        assertFalse(canUseOrder(none, 0));
    }

    @Test
    void witchesSabbathRaisesTheEnemyDeadAndAsManyOfYoursDoomed() {
        // p0: 0 sabbath; graveyard 1 (7), 2 (3), 3 (9, Neutral) | p1: graveyard 4 (8), 5 (2), 6 (6), 7 (5); 8
        var state = Given.state().hand(0, card(WITCHES_SABBATH))
                .graveyard(0, unit(1, 7), unit(2, 3), unit(3, 9, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .graveyard(1, unit(4, 8), unit(5, 2), unit(6, 6), unit(7, 5)).hand(1, unit(8, 1)).build();
        special(state, 0);
        choose(state, ENEMY_MELEE);
        assertEquals(List.of(4, 6, 7), Board.row(state, 1, Row.MELEE));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5));
        assertEquals(List.of(1, 2), Board.row(state, 0, Row.MELEE), "the non-Neutral ones, two of three");
        assertTrue(state.hasStatus(1, Status.DOOMED));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertFalse(state.hasStatus(4, Status.DOOMED));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void incubusRaisesAnEnemyBronzeAndOneOfYoursOfNoMoreProvisions() {
        // p0: 0 incubus; graveyard 1 (3), 2 (9, 6 provisions) | p1: graveyard 3 (5); 4
        var state = Given.state().hand(0, card(INCUBUS))
                .graveyard(0, unit(1, 3), unit(2, 9, Faction.NORTHERN_REALMS, CardColor.BRONZE, 6))
                .graveyard(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        assertEquals(1, state.sideOf(3), "the opposite row");
        assertEquals(List.of(1), options(state), "4 provisions or less");
        choose(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(0, state.sideOf(1));
    }

    @Test
    void lesserWitchSpawnsACopyInTheGraveyardOrBondedOnItsRow() {
        // p0: 0 lesser witch | p1: 1
        var alone = Given.state().hand(0, card(LESSER_WITCH)).hand(1, unit(1, 1)).build();
        play(alone, 0, Row.MELEE);
        var witches = instancesOf(alone, LESSER_WITCH);
        assertEquals(2, witches.size());
        assertEquals(Zone.GRAVEYARD, alone.zoneOf(witches.getLast()));

        // p0: 0 lesser witch melee, 1 lesser witch | p1: 2
        var bonded = Given.state().melee(0, card(LESSER_WITCH)).hand(0, card(LESSER_WITCH)).hand(1, unit(2, 1)).build();
        play(bonded, 1, Row.MELEE);
        var copies = instancesOf(bonded, LESSER_WITCH);
        assertEquals(3, copies.size());
        assertEquals(Zone.MELEE, bonded.zoneOf(copies.getLast()));
    }
}
