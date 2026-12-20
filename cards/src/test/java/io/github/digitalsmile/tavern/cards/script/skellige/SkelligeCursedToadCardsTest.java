package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.PRIMAL_SAVAGERY;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.SVALBLOD_FANATIC;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeLeaderCards.BATTLE_TRANCE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.AN_CRAITE_RAIDERS;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BJORNS_DRAKKAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.SKELLIGE_WOLVES;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.TYR_MASTER_OF_AN_SKELLIG;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeUroborosCards.SEA_SERPENT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Cursed Toad set's Skellige cards (slice 3e). Ids: player 0's cards in the order added, then player 1's, then
/// the four command-zone cards; created cards follow.
@Tag("data")
class SkelligeCursedToadCardsTest {

    private static final int MELEE_1 = new RowRef(1, Row.MELEE).code();

    @Test
    void endlessVoyageSailsWithBjornsDrakkarCursesEnemyPlaysThenRefitsTheDrakkar() {
        // p0: 0 voyage, 1 raiders, 2 raiders, 3 | p1: 4, 5, 6, 7
        var state = Given.state().hand(0, card(ENDLESS_VOYAGE), card(AN_CRAITE_RAIDERS), card(AN_CRAITE_RAIDERS), unit(3, 1))
                .hand(1, unit(4, 5), unit(5, 5), unit(6, 5), unit(7, 5)).build();
        int drakkar = state.instanceCount();
        play(state, 0, Row.RANGED);
        assertEquals(BJORNS_DRAKKAR, state.def(drakkar).id());
        assertEquals(Zone.RANGED, state.zoneOf(drakkar));
        assertTrue(state.hasStatus(drakkar, Status.DOOMED));
        play(state, 4, Row.MELEE);
        assertEquals(0, state.infusions(4), "no chapter yet");
        play(state, 1, Row.MELEE);
        assertEquals(1, state.counter(0), "a Pirate: Chapter 1");
        apply(state, new EndTurn());
        play(state, 5, Row.MELEE);
        assertEquals(1 << Infusions.CATACLYSM_WAKE, state.infusions(5));
        play(state, 2, Row.MELEE);
        assertEquals(List.of(drakkar), options(state));
        choose(state, drakkar);
        assertEquals(card(BJORNS_DRAKKAR).power() + 5, state.basePower(drakkar));
        assertEquals(state.basePower(drakkar), state.power(drakkar));
        assertEquals(2, state.charges(drakkar));
        assertFalse(state.hasStatus(drakkar, Status.DOOMED), "Purified");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story ends");

        // p0: 0 voyage melee at Chapter 1, 1 raiders | p1: 2
        var lost = Given.state().melee(0, card(ENDLESS_VOYAGE)).hand(0, card(AN_CRAITE_RAIDERS)).hand(1, unit(2, 1)).build();
        lost.setCounter(0, 1);
        int spawned = lost.instanceCount();
        play(lost, 1, Row.RANGED);
        assertEquals(BJORNS_DRAKKAR, lost.def(spawned).id());
        assertEquals(Zone.MELEE, lost.zoneOf(spawned), "no Drakkar: one is spawned on the Scenario's row");
    }

    @Test
    void bjornStormurssonClashesAndWithBloodthirstDiscardsAndReturnsToHand() {
        // p0: 0 bjorn, 1 | p1: 2 (3) melee, 3
        var played = Given.state().hand(0, card(BJORN_STORMURSSON), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        var bjorn = card(BJORN_STORMURSSON);
        play(played, 0, Row.MELEE);
        choose(played, 2);
        assertEquals(Zone.GRAVEYARD, played.zoneOf(2));
        assertEquals(bjorn.power() - (3 - bjorn.armor()), played.power(0), "his armor took 1 of the 3");

        // p0: 0 bjorn melee, 1, 2 | p1: 3 (5) melee, 4 (5) melee, 5
        var thirsty = Given.state().melee(0, card(BJORN_STORMURSSON)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        thirsty.setCharges(0, 1);
        thirsty.setPower(3, 4);
        assertFalse(canUseOrder(thirsty, 0), "one damaged enemy");
        thirsty.setPower(4, 4);
        order(thirsty, 0);
        assertEquals(List.of(1, 2), options(thirsty));
        choose(thirsty, 2);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.HAND), List.of(thirsty.zoneOf(2), thirsty.zoneOf(0)));
    }

    @Test
    void derangedCorsairCursesAnEnemyAndItsDeathBringsALongerCataclysm() {
        // p0: 0 corsair, 1 slash, 2 | p1 passed: 3 (3) melee, 4
        var state = Given.state().hand(0, card(DERANGED_CORSAIR), card(GUTTING_SLASH), unit(2, 1)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).passed(1).build();
        play(state, 0, Row.RANGED);
        choose(state, 3);
        assertEquals(1 << Infusions.LONG_CATACLYSM_WAKE, state.infusions(3));
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.MELEE));
        assertEquals(1, state.rowEffectTurns(1, Row.MELEE));
        special(state, 1);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(2, state.rowEffectTurns(1, Row.MELEE), "its Deathwish: Cataclysm on its row for 2 turns");
    }

    @Test
    void seagullBreedsInTheGraveyardAndFliesBackWhenAnEnemyDies() {
        // p0: 0 seagull, 1 slash, 2 (5) melee, 3 | p1 passed: 4 (1) melee, 5 (5) melee, 6 (3) melee, 7
        var state = Given.state().hand(0, card(SEAGULL), card(GUTTING_SLASH)).melee(0, unit(2, 5)).hand(0, unit(3, 1))
                .melee(1, unit(4, 1), unit(5, 5), unit(6, 3)).hand(1, unit(7, 1)).passed(1).build();
        state.setPower(2, 6);
        int first = state.instanceCount();
        play(state, 0, Row.RANGED);
        choose(state, 4);
        choose(state, 5);
        choose(state, 2);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(first), state.zoneOf(first + 1)),
                "one for the dead, one for the damaged; the boosted ally is not damaged");
        assertEquals(first + 2, state.instanceCount());
        special(state, 1);
        choose(state, 6);
        for (int gull : List.of(first, first + 1)) {
            assertEquals(Zone.RANGED, state.zoneOf(gull));
            assertTrue(state.hasStatus(gull, Status.DOOMED));
        }
    }

    @Test
    void magicCompassPlaysOneOfTheTopThreeAndBuriesTheRest() {
        // p0: 0 compass, 1, deck 2, 3, 4, 5 (top) | p1: 6
        var state = Given.state().hand(0, card(MAGIC_COMPASS), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(List.of(5, 4, 3), options(state));
        choose(state, 4);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(Zone.MELEE, Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.DECK),
                List.of(state.zoneOf(4), state.zoneOf(5), state.zoneOf(3), state.zoneOf(2)));

        // p0: 0 compass, 1, deck 2, 3 | p1: 4
        var thin = Given.state().leader(0, card(BATTLE_TRANCE)).hand(0, card(MAGIC_COMPASS), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1)).hand(1, unit(4, 1)).build();
        int created = thin.instanceCount();
        special(thin, 0);
        var legend = thin.def(created);
        assertEquals(List.of(Faction.SKELLIGE, Rarity.LEGENDARY), List.of(legend.faction(), legend.rarity()));
        assertEquals(List.of(Zone.DECK, Zone.DECK), List.of(thin.zoneOf(2), thin.zoneOf(3)));
    }

    @Test
    void feralBondLoosesWolvesOnAnEnemyRowThenCreatesAWarrior() {
        // p0: 0 bond, 1, deck 2 an craite warrior | p1: 3, 4
        var state = Given.state().hand(0, card(FERAL_BOND), unit(1, 1)).deck(0, card(AN_CRAITE_WARRIOR))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        int wolves = state.instanceCount();
        special(state, 0);
        choose(state, MELEE_1);
        assertEquals(SKELLIGE_WOLVES, state.def(wolves).id());
        assertEquals(List.of(1, Zone.MELEE), List.of(state.sideOf(wolves), state.zoneOf(wolves)));
        assertEquals(card(SKELLIGE_WOLVES).power() - 1, state.power(wolves));
        var offers = options(state);
        assertEquals(3, offers.size());
        for (int offer : offers) {
            var def = card(offer);
            assertEquals(List.of(CardColor.BRONZE, Faction.SKELLIGE), List.of(def.color(), def.faction()));
            assertTrue(def.categories().contains("Warrior"));
            assertNotEquals(AN_CRAITE_WARRIOR, offer, "it was in the starting deck");
        }

        // p0: 0 bond, 1 | p1: 2 (5) melee, 3 (5) melee, 4
        var thirsty = Given.state().hand(0, card(FERAL_BOND), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        thirsty.setPower(2, 4);
        thirsty.setPower(3, 4);
        special(thirsty, 0);
        choose(thirsty, MELEE_1);
        assertEquals(EffectContext.YES_NO, options(thirsty), "the Wolves make 3 damaged enemies");
        choose(thirsty, 1);
        assertTrue(options(thirsty).size() > 3, "any of them");
    }

    @Test
    void highlandWarlordSharpensYourRaidsForTheRestOfTheGame() {
        // p0: 0 warlord, 1 slash, 2 | p1 passed: 3 (10) melee, 4
        var state = Given.state().hand(0, card(HIGHLAND_WARLORD), card(GUTTING_SLASH), unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, unit(4, 1)).passed(1).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.counter(0));
        special(state, 1);
        choose(state, 3);
        assertEquals(10 - 4 - 1, state.power(3));
    }

    @Test
    void brokvarWarriorChainsWeakerBlowsWhileTheTargetsStayDamaged() {
        // p0: 0 brokvar, 1 | p1: 2 (10) melee, 3 (10) melee, 4 (1) melee, 5
        var state = Given.state().hand(0, card(BROKVAR_WARRIOR), unit(1, 1)).melee(1, unit(2, 10), unit(3, 10), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 2);
        assertEquals(List.of(3, 4), options(state), "a different target");
        choose(state, 3);
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(List.of(7, 8, Zone.GRAVEYARD), List.of(state.power(2), state.power(3), state.zoneOf(4)));
        assertEquals(List.of(), state.remembered(0));
    }

    @Test
    void soveSummonsABeastOppositeWhoseDeathFeedsHer() {
        // p0: 0 sove, 1, deck 2 serpent | p1: 3 (5) melee, 4 (5) melee, 5
        var state = Given.state().hand(0, card(SOVE), unit(1, 1)).deck(0, card(SEA_SERPENT))
                .melee(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setPower(3, 4);
        state.setPower(4, 4);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "summoned opposite, then 2 damage for the 2 damaged enemies");
        assertEquals(card(SOVE).power() + 2 * card(SEA_SERPENT).power(), state.power(0), "boosted twice by its base");
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void ululaPingsEnemiesHitByYourWarriorsThroughArmor() {
        // p0: 0 ulula melee, 1 slash, 2 | p1: 3 (10) melee, 4
        var state = Given.state().melee(0, card(ULULA)).hand(0, card(GUTTING_SLASH), unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setArmor(3, 5);
        order(state, 0);
        choose(state, 3);
        assertEquals(List.of(3, 9), List.of(state.armor(3), state.power(3)), "2 to the armor, then 1 past it");
        assertEquals(List.of(), state.remembered(0));
        special(state, 1);
        choose(state, 3);
        assertEquals(List.of(0, 8), List.of(state.armor(3), state.power(3)), "a Raid is no Warrior");
    }

    @Test
    void svalbladQuakesFor8DamageAndAgainWhenABearArrives() {
        // p0: 0 svalblod, 1 (5) melee, 2 (5) melee, 3 (5) melee | p1: 4..7 (5) melee, 8
        var state = Given.state().hand(0, card(SVALBLOD)).melee(0, unit(1, 5), unit(2, 5), unit(3, 5))
                .melee(1, unit(4, 5), unit(5, 5), unit(6, 5), unit(7, 5)).hand(1, unit(8, 1)).build();
        int fanatic = state.instanceCount();
        play(state, 0, Row.RANGED);
        assertEquals(card(SVALBLOD).power() - 1, state.power(0), "all units, Svalblod too");
        assertEquals(List.of(4, 4), List.of(state.power(1), state.power(7)));
        assertEquals(SVALBLOD_FANATIC, state.def(fanatic).id(), "8 damage dealt");
        assertEquals(Zone.RANGED, state.zoneOf(fanatic));
        assertEquals(fanatic + 1, state.instanceCount(), "once a turn");

        // p0: 0 svalblod ranged, 1 fanatic melee, 2 slash, 3 savagery, 4 | p1 passed: 5 (10) melee, 6 (2) melee, 7
        var bears = Given.state().ranged(0, card(SVALBLOD)).melee(0, card(SVALBLOD_FANATIC))
                .hand(0, card(GUTTING_SLASH), card(PRIMAL_SAVAGERY), unit(4, 1)).melee(1, unit(5, 10), unit(6, 2))
                .hand(1, unit(7, 1)).passed(1).build();
        bears.setPower(1, 5);
        special(bears, 2);
        choose(bears, 1);
        assertEquals(BEAR_ABOMINATION, bears.def(1).id(), "Berserk");
        assertEquals(9, bears.power(5), "a Bear transformed into: the Deploy again");
        int before = bears.instanceCount();
        special(bears, 3);
        choose(bears, 6);
        assertTrue(IntStream.range(before, bears.instanceCount()).anyMatch(id -> bears.def(id).id() == BEAR_ABOMINATION
                && bears.zoneOf(id).isRow()), "Primal Savagery's Bear");
        assertEquals(8, bears.power(5), "a Bear spawned: the Deploy again");
    }

    @Test
    void tyrSlayerOfYngvarStrikesByTheDifferenceAndEvolvesAfterAWin() {
        // p0: 0 tyr, 1 | p1: 2 (5) melee, 3
        var boosted = Given.state().hand(0, card(TYR_SLAYER_OF_YNGVAR), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        boosted.setPower(2, 8);
        play(boosted, 0, Row.MELEE);
        choose(boosted, 2);
        assertEquals(5, boosted.power(2));
        assertFalse(boosted.hasStatus(0, Status.RESILIENCE));

        var wounded = Given.state().hand(0, card(TYR_SLAYER_OF_YNGVAR), unit(1, 1)).melee(1, unit(2, 6))
                .hand(1, unit(3, 1)).build();
        wounded.setPower(2, 3);
        play(wounded, 0, Row.MELEE);
        choose(wounded, 2);
        assertEquals(Zone.GRAVEYARD, wounded.zoneOf(2));
        assertTrue(wounded.hasStatus(0, Status.RESILIENCE), "Deathblow");

        // p0: 0 tyr, 1, 2 (5) melee | p1: 3 (3) melee, 4 (passed)
        var won = Given.state().hand(0, card(TYR_SLAYER_OF_YNGVAR), unit(1, 1)).melee(0, unit(2, 5))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
        apply(won, new Pass());
        assertEquals(TYR_MASTER_OF_AN_SKELLIG, won.def(0).id());
    }
}
