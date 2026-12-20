package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CEALLACH_DYFFRYN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.TIBOR_EGGEBRACHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.VANHEMAR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPRISONMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.THIRSTY_DAME;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardCursedToadCards] (the Cursed Toad set, ADR 0031). Ids: player 0's cards in the order added, then
/// player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NilfgaardCursedToadCardsTest {

    @Test
    void obsidianMirrorSpawnsOnePowerCopiesOfThreeBronzeEnemiesFacingThem() {
        // p0: 0 mirror, 1 | p1: 2 (5), 3 ceallach (gold) melee, 4 (6) ranged, 5
        var state = Given.state().hand(0, card(OBSIDIAN_MIRROR), unit(1, 1)).melee(1, unit(2, 5), card(CEALLACH_DYFFRYN))
                .ranged(1, unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state), "bronze only");
        choose(state, 2);
        choose(state, 4);
        assertTrue(state.pendingChoice().isEmpty());
        int melee = state.cardAt(0, Zone.MELEE, 0);
        int ranged = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(List.of(2, 1, 4, 1), List.of(state.def(melee).id(), state.power(melee), state.def(ranged).id(),
                state.power(ranged)));
    }

    @Test
    void beauclairMatchesTheStrongestEnemyAndResetsAUnit() {
        // p0: 0 beauclair, 1, 2 (3) melee | p1: 3 (9), 4 (4) melee, 5
        var state = Given.state().hand(0, card(BEAUCLAIR), unit(1, 1)).melee(0, unit(2, 3)).melee(1, unit(3, 9), unit(4, 4))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(9, state.power(2));

        // p0: 0 beauclair ranged, 1 (8) melee, 2 | p1: 3
        var reset = Given.state().ranged(0, card(BEAUCLAIR)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        reset.setCharges(0, 1);
        reset.setPower(1, 8);
        order(reset, 0);
        choose(reset, 1);
        assertEquals(3, reset.power(1));
    }

    @Test
    void guillaumeCountsKnightsThenSharesHalfOfBothPowers() {
        // p0: 0 guillaume, 1, 2 knight challenger (6), 3 (2) melee | p1: 4 (10) melee, 5
        var state = Given.state().hand(0, card(GUILLAUME_DE_LAUNFAL), unit(1, 1)).melee(0, card(KNIGHT_CHALLENGER), unit(3, 2))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(2 + 1, state.power(0), "one allied Knight on the row");
        choose(state, 4);
        int half = (3 + 10) / 2;
        assertEquals(List.of(3 + half, 10 + half), List.of(state.power(0), state.power(4)));
    }

    @Test
    void guillaumeTakesTheStatusesOfAnEnemyOnceGraceful() {
        // p0: 0 guillaume melee, 1 | p1: 2 (Lock, Shield) melee, 3
        var state = Given.state().melee(0, card(GUILLAUME_DE_LAUNFAL)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.LOCK);
        state.addStatus(2, Status.SHIELD);
        assertFalse(canUseOrder(state, 0), "Grace 14");
        state.setPower(0, 14);
        state.setMarks(0, 1); // Grace 14 reached (graceOrder registers it as the first Grace)
        order(state, 0);
        choose(state, 2);
        assertEquals(0, state.statuses(2));
        assertTrue(state.hasStatus(0, Status.LOCK) && state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void ardFeainnSendsAnAgentOrAnAristocratDownAndPunishesAnEnemy() {
        // p0: 0 ard feainn melee, deck 1, 2 infiltrator, 3 thirsty dame (top), hand 4 ceallach, 5 | p1: 6 (5) melee, 7
        var state = Given.state().melee(0, card(ARD_FEAINN)).deck(0, unit(1, 1), card(INFILTRATOR), card(THIRSTY_DAME))
                .hand(0, card(CEALLACH_DYFFRYN), unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(3, 2), options(state), "the top 2, top first");
        choose(state, 2);
        assertEquals(0, state.indexOf(2), "moved to the bottom");
        choose(state, 6);
        assertTrue(state.hasStatus(6, Status.SPYING));
        assertFalse(canUseOrder(state, 0));
        play(state, 4, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "an Aristocrat refreshed the Order");
        order(state, 0);
        choose(state, 3);
        choose(state, 6);
        assertEquals(-2, state.vitality(6), "Bleeding (2)");
    }

    @Test
    void ardFeainnJoinsTheMeleeRowWhenAGoldAristocratIsPlayed() {
        // p0: deck 0 ard feainn, 1 ceallach, 2 thirsty dame | p1: 3
        var gold = Given.state().deck(0, card(ARD_FEAINN)).hand(0, card(CEALLACH_DYFFRYN), card(THIRSTY_DAME))
                .hand(1, unit(3, 1)).build();
        var bronze = gold.copy();
        play(gold, 1, Row.RANGED);
        assertEquals(Zone.MELEE, gold.zoneOf(0));
        play(bronze, 2, Row.RANGED);
        assertEquals(Zone.DECK, bronze.zoneOf(0));
    }

    @Test
    void knightChallengerTakesAnEnemysBoostAsVitality() {
        // p0: 0 challenger, 1 | p1: 2 (3, boosted to 7), 3
        var state = Given.state().hand(0, card(KNIGHT_CHALLENGER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 7);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        // Vitality (4), one tick at the end of the turn
        assertEquals(List.of(7, 3), List.of(state.power(0), state.vitality(0)));
    }

    @Test
    void knightChallengerBoostsEveryUnitAtEight() {
        // p0: 0 challenger (8 in hand), 1 (1) melee | p1: 2 (2) melee, 3
        var state = Given.state().hand(0, card(KNIGHT_CHALLENGER)).melee(0, unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        state.setPower(0, 8);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        // Grace 8 on entering boosts every unit (self 9, ally 2, enemy 3); the enemy's boost of 1
        // becomes Vitality (1), which ticks at the end of the turn
        assertEquals(List.of(10, 2, 3), List.of(state.power(0), state.power(1), state.power(2)));
    }

    @Test
    void buhurtBoostsAnEnemyThenAnAlly() {
        var state = Given.state().hand(0, card(BUHURT), unit(1, 1)).melee(0, unit(2, 1)).melee(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        choose(state, 2);
        assertEquals(List.of(10, 4), List.of(state.power(2), state.power(3)));
    }

    @Test
    void theEternalEclipseGathersItsCultists() {
        // p0: 0 eclipse, 1 master, 2 deacon, 3 | p1: 4, 5, 6
        var state = Given.state().hand(0, card(THE_ETERNAL_ECLIPSE), card(MASTER_OF_CEREMONIES),
                card(ETERNAL_ECLIPSE_DEACON), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        int initiate = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(ETERNAL_ECLIPSE_INITIATE, state.def(initiate).id(), "Prologue");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(1, state.counter(0), "a gold Cultist: Chapter 1");
        assertTrue(has(state, initiate, Infusions.CULTIST_FERVOR) && has(state, 1, Infusions.CULTIST_FERVOR)
                && has(state, 2, Infusions.CULTIST_FERVOR), "on the board and in the hand");
        assertFalse(has(state, 3, Infusions.CULTIST_FERVOR), "not a Cultist");
        play(state, 5, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, 3);
        assertTrue(state.hasCategory(3, Infusions.CULTIST), "the Deacon made a Cultist in the hand");
        assertEquals(List.of(4, 7, 1), List.of(state.power(initiate), state.power(1), state.counter(1)),
                "a bronze Cultist: boost 1, then the value grows");
    }

    @Test
    void masterOfCeremoniesPicksTwoGoldUnitsAtTheStartOfTheGame() {
        var cards = new ArrayList<CardDef>();
        cards.add(card(MASTER_OF_CEREMONIES));
        cards.add(card(CAHIR_DYFFRYN));
        cards.add(card(VANHEMAR));
        cards.add(card(TIBOR_EGGEBRACHT));
        IntStream.range(0, 21).forEach(i -> cards.add(unit(900 + i, 1)));
        var deck = new Deck(card(IMPRISONMENT), card(TACTICAL_ADVANTAGE), cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 7, deck, deck)).state();
        for (int player = 0; player < 2; player++) {
            int owner = player;
            var picked = IntStream.range(0, state.instanceCount())
                    .filter(id -> state.owner(id) == owner && has(state, id, Infusions.CEREMONY)).boxed().toList();
            assertEquals(2, picked.size());
            picked.forEach(id -> assertTrue(state.hasCategory(id, Infusions.CULTIST)));
            picked.forEach(id -> assertTrue(List.of(CAHIR_DYFFRYN, VANHEMAR, TIBOR_EGGEBRACHT).contains(state.def(id).id())));
        }
    }

    @Test
    void theCeremonyHitsTheWeakestInfusedEnemyWithThreeCultists() {
        // p0: 0 cahir (hand, ceremony), 1, 2 deacons (melee) | p1: 3 (6, infused) melee, 4 (2) melee, 5
        var state = Given.state().hand(0, card(CAHIR_DYFFRYN))
                .melee(0, card(ETERNAL_ECLIPSE_DEACON), card(ETERNAL_ECLIPSE_DEACON))
                .melee(1, unit(3, 6), unit(4, 2)).hand(1, unit(5, 1)).build();
        state.addCategory(0, Infusions.CULTIST);
        state.setInfusions(0, 1 << Infusions.CEREMONY);
        state.setInfusions(3, 1 << Infusions.TOXIN);
        play(state, 0, Row.RANGED);
        while (state.pendingChoice().isPresent()) {
            choose(state, state.pendingChoice().get().options().getFirst());
        }
        assertEquals(List.of(3, 2), List.of(state.power(3), state.power(4)), "the infused one, not the weakest");
    }

    @Test
    void theInitiatesMarkHurtsAndReturnsAsACultist() {
        // p0: 0 initiate (melee), 1 deacon, 2 | p1: 3 (4) melee, 4
        var state = Given.state().melee(0, card(ETERNAL_ECLIPSE_INITIATE)).hand(0, card(ETERNAL_ECLIPSE_DEACON), unit(2, 1))
                .melee(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 3);
        assertTrue(has(state, 3, Infusions.INITIATE_MARK));
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(3), "its opponent played a Cultist");
        state.setPower(3, 1);
        play(state, 4, Row.RANGED);
        play(state, 2, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        int copy = state.cardAt(0, Zone.MELEE, state.zoneSize(0, Zone.MELEE) - 1);
        assertEquals(state.def(3).id(), state.def(copy).id(), "a base copy on the opposite row");
        assertTrue(state.hasCategory(copy, Infusions.CULTIST));
        assertEquals(4, state.power(copy), "initiate, deacon, the new Cultist and the copy itself");
    }

    @Test
    void prophetLocksTheEnemyHandUntilTheFirstLockedPlay() {
        // p0: 0 prophet, 1, 2, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(PROPHET), unit(1, 1), unit(2, 1), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(7 - 2, state.power(0));
        assertEquals(List.of(Status.LOCK.bit(), Status.LOCK.bit()), List.of(state.pendingStatuses(4), state.pendingStatuses(5)));
        play(state, 4, Row.MELEE);
        assertTrue(state.hasStatus(4, Status.LOCK));
        assertEquals(0, state.pendingStatuses(5));

        // p0: 0 prophet, 1 | p1: 2
        var adrenaline = Given.state().hand(0, card(PROPHET), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(adrenaline, 0, Row.MELEE);
        assertTrue(adrenaline.hasStatus(0, Status.LOCK));
        assertEquals(0, adrenaline.pendingStatuses(2));
    }

    @Test
    void torresSpiesOnTheEnemyDeckAndCopiesIt() {
        // p0: 0 torres, 1 | p1: deck 2 (cost 4), 3 (cost 11), 4
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_FOUNDER), unit(1, 1))
                .deck(1, unit(2, 1), unit(3, 1, Faction.NILFGAARD, CardColor.GOLD, 11)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Status.SPYING.bit(), state.pendingStatuses(2));
        assertEquals(2, state.def(state.cardAt(0, Zone.DECK, 0)).id());
        assertEquals(1 + 6, state.power(0));
    }

    @Test
    void torresBanishesUpToThreeStartingCards() {
        // p0: 0 torres melee, 1, deck 2, 3 | p1: 4
        var state = Given.state().melee(0, card(TORRES_VAR_EMREIS_FOUNDER)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2, 3, PendingChoice.DECLINE), options(state));
        choose(state, 2);
        choose(state, PendingChoice.DECLINE);
        assertEquals(List.of(Zone.BANISHED, Zone.DECK), List.of(state.zoneOf(2), state.zoneOf(3)));
    }

    @Test
    void torresEvolvesAfterAWonRound() {
        // p0: 0 torres, 1, 2 (5) melee | p1: 3 (3) melee, 4 (passed)
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_FOUNDER), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(TORRES_VAR_EMREIS_HIGHEST_PRIEST, state.def(0).id());
    }

    @Test
    void theHighestPriestReturnsANewAllyAndPlaysACard() {
        // p0: 0 priest, 1, 2 | p1: 3; then 8, an ally not from the starting deck
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_HIGHEST_PRIEST), unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        int ally = state.addInstance(unit(9, 3), 0, Zone.MELEE);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(ally), options(state));
        choose(state, ally);
        assertEquals(List.of(Zone.HAND, 5), List.of(state.zoneOf(ally), state.power(ally)));
        assertTrue(state.doomedOffBoard(ally));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
    }

    @Test
    void theHighestPriestCreatesAnEnemyBronzeWithoutATarget() {
        // p0: 0 priest, 1 | p1: 2
        var state = Given.state().hand(0, card(TORRES_VAR_EMREIS_HIGHEST_PRIEST), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        int picked = options(state).getFirst();
        var def = DATA.pool().require(picked);
        assertEquals(List.of(Faction.NORTHERN_REALMS, CardColor.BRONZE, CardType.UNIT), List.of(def.faction(),
                def.color(), def.type()));
        choose(state, picked);
        choose(state, Row.RANGED.ordinal());
        int created = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(def.power() + 2, state.power(created));
    }

    private static boolean has(GameState state, int id, int infusion) {
        return (state.infusions(id) & 1 << infusion) != 0;
    }
}
