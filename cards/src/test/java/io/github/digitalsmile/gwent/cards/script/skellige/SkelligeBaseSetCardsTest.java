package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARCRIER;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.DJENGE_FRETT;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.SAVAGE_BEAR;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.HARALDS_PAL;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The rest of the Skellige base set. Ids: player 0's cards in the order added, then player 1's,
/// then the leaders; created cards follow.
@Tag("data")
class SkelligeBaseSetCardsTest {

    private static final String BEAST = "Beast";
    private static final String HUMAN = "Human";

    /// A bronze Neutral unit.
    private static CardDef neutral(int id, int power) {
        return unit(id, power, Faction.NEUTRAL, CardColor.BRONZE, 4);
    }

    /// Player 1's score: the power of the units on their rows.
    private static int enemyPower(GameState state) {
        return Board.units(state, 1).stream().mapToInt(state::power).sum();
    }

    // ---------------------------------------------------------------- specials

    @Test
    void freyasBlessingPlaysABronzeNonNeutralUnitFromTheGraveyardDoomed() {
        // p0: 0 blessing, 1, graveyard 2 warrior, 3 djenge, 4 neutral | p1: 5 (5) melee, 6
        var state = Given.state().hand(0, card(FREYAS_BLESSING), unit(1, 1))
                .graveyard(0, card(AN_CRAITE_WARRIOR), card(DJENGE_FRETT), neutral(4, 5)).melee(1, unit(5, 5))
                .hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state), "bronze and non-Neutral");
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        choose(state, 5);
        assertEquals(2, state.power(5), "played from the graveyard: damage instead of Bleeding");
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void restoreHealsThenBoostsByTheAmountHealed() {
        // p0: 0 restore, 1, 2 (8) melee, 3 (8) melee | p1: 4
        var given = Given.state().hand(0, card(RESTORE), unit(1, 1)).melee(0, unit(2, 8), unit(3, 8)).hand(1, unit(4, 1));
        var state = given.build();
        state.setPower(2, 5);
        special(state, 0);
        choose(state, 2);
        assertEquals(11, state.power(2), "healed by 3, boosted by 3");

        var whole = given.build();
        special(whole, 0);
        choose(whole, 3);
        assertEquals(8, whole.power(3), "nothing healed, nothing boosted");
    }

    @Test
    void stribogRunestoneCreatesABronzeSkelligeCard() {
        // p0: 0 runestone, 1 | p1: 2
        var state = Given.state().hand(0, card(STRIBOG_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(EffectContext.CREATE_OFFERS, offers.size());
        for (int offer : offers) {
            var def = card(offer);
            assertEquals(Faction.SKELLIGE, def.faction());
            assertEquals(CardColor.BRONZE, def.color());
        }
        int picked = offers.getFirst();
        choose(state, picked);
        assertEquals(picked, state.def(state.instanceCount() - 1).id(), "created and played");
    }

    @Test
    void championsChargeHitsForFiveOrDestroysAtBloodthirstThree() {
        // p0: 0 charge, 1 | p1: 2 (10), 3 (5), 4 (5), 5 (5) melee, 6
        var given = Given.state().hand(0, card(CHAMPIONS_CHARGE), unit(1, 1))
                .melee(1, unit(2, 10), unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1));
        var plain = given.build();
        special(plain, 0);
        choose(plain, 2);
        assertEquals(5, plain.power(2));

        var bloodthirst = given.build();
        for (int id : List.of(3, 4, 5)) {
            bloodthirst.setPower(id, 4);
        }
        special(bloodthirst, 0);
        choose(bloodthirst, 2);
        assertEquals(Zone.GRAVEYARD, bloodthirst.zoneOf(2), "Bloodthirst 3: destroyed");
    }

    @Test
    void sigrdrifasRiteSummonsANonNeutralUnitFromTheGraveyardToAChosenRowDoomed() {
        // p0: 0 rite, 1, graveyard 2 djenge, 3 neutral, 4 special | p1: 5
        var state = Given.state().hand(0, card(SIGRDRIFAS_RITE), unit(1, 1))
                .graveyard(0, card(DJENGE_FRETT), neutral(3, 5), special(4)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code()), options(state));
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(List.of(2), options(state), "non-Neutral units");
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void deliriumOffersARandomBeastAndARandomHumanPlaysThePickAndBuriesTheOther() {
        // p0: 0 delirium, 1 | p1: 2; created cards follow the leaders
        var given = Given.state().hand(0, card(DELIRIUM), unit(1, 1)).hand(1, unit(2, 1));
        var state = given.build();
        special(state, 0);
        var offers = options(state);
        assertEquals(2, offers.size());
        int beast = -1;
        int human = -1;
        for (int offer : offers) {
            var def = card(offer);
            assertEquals(Faction.SKELLIGE, def.faction());
            assertEquals(CardColor.BRONZE, def.color());
            if (def.categories().contains(BEAST)) {
                beast = offer;
            } else {
                assertTrue(def.categories().contains(HUMAN));
                human = offer;
            }
        }
        assertTrue(beast > 0 && human > 0, "a Beast and a Human");
        int buried = state.instanceCount();
        choose(state, beast);
        var placed = choose(state, Row.MELEE.ordinal());
        assertEquals(human, state.def(buried).id());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(buried), "the other is spawned in the graveyard");
        assertEquals(beast, state.def(buried + 1).id(), "the pick is created and played, behind the queue (ADR 0035)");
        assertTrue(placed.stream().anyMatch(event -> event instanceof CardPlayed(_, int id, _, Row row, _)
                && id == buried + 1 && row == Row.MELEE), "on the melee row (an Anglerfish dives back at the turn end)");

        var doomed = given.build();
        doomed.setDoomedOffBoard(0, true);
        special(doomed, 0);
        for (int offer : options(doomed)) {
            assertEquals(CardColor.GOLD, card(offer).color(), "when Doomed, gold ones");
        }
    }

    // ---------------------------------------------------------------- bronzes

    @Test
    void brokvarHunterShootsFromTheRangedRowAndBeastsShortenTheCooldown() {
        // p0: 0 hunter ranged, 1 bear | p1: 2 (5) melee, 3, 4
        var state = Given.state().ranged(0, card(BROKVAR_HUNTER)).hand(0, card(SAVAGE_BEAR)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(4, state.power(2));
        assertEquals(2, state.cooldown(0));
        play(state, 1, Row.MELEE);
        assertEquals(1, state.cooldown(0), "a Beast played: Cooldown reduced by 1");

        // p0: 0 hunter melee, 1 | p1: 2
        var melee = Given.state().melee(0, card(BROKVAR_HUNTER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        melee.setCharges(0, -1);
        assertFalse(canUseOrder(melee, 0), "Order (Ranged)");
    }

    @Test
    void dimunPirateCaptainGainsZealAtBloodthirstTwo() {
        // p0: 0 captain, 1 | p1: 2 (5), 3 (5) melee, 4
        var given = Given.state().hand(0, card(DIMUN_PIRATE_CAPTAIN), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        assertFalse(plain.hasStatus(0, Status.ZEAL));
        assertFalse(canUseOrder(plain, 0), "no Zeal: not this turn");
        assertEquals(3, plain.charges(0));

        var bloodthirst = given.build();
        bloodthirst.setPower(2, 4);
        bloodthirst.setPower(3, 4);
        play(bloodthirst, 0, Row.MELEE);
        assertTrue(bloodthirst.hasStatus(0, Status.ZEAL));
        order(bloodthirst, 0);
        choose(bloodthirst, 2);
        assertEquals(3, bloodthirst.power(2));
        assertEquals(2, bloodthirst.charges(0));
    }

    @Test
    void heymaeySkaldDrawsThenDiscardsOnTheRangedRow() {
        // p0: 0 skald, 1, deck 2 | p1: 3
        var given = Given.state().hand(0, card(HEYMAEY_SKALD), unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 2), options(state), "the drawn card is in the hand");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
        assertEquals(Zone.DECK, melee.zoneOf(2), "Deploy (Ranged) only");
    }

    @Test
    void dimunLightLongshipHurtsItselfAndAnEnemyFromTheRangedRow() {
        // p0: 0 longship ranged, 1 | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, card(DIMUN_LIGHT_LONGSHIP)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(4, state.power(0));
        assertEquals(4, state.power(2));
        assertEquals(1, state.cooldown(0));
    }

    @Test
    void anCraiteBlacksmithBoostsWithAChargePerWarriorPlayed() {
        // p0: 0 blacksmith melee, 1 (5) melee, 2 warrior | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(AN_CRAITE_BLACKSMITH), unit(1, 5)).hand(0, card(AN_CRAITE_WARRIOR))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertEquals(0, state.charges(0));
        play(state, 2, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.charges(0), "a Warrior played: 1 Charge");
    }

    @Test
    void tuirseachSkirmisherComesBackToTheMeleeRowWhenDiscarded() {
        // p0: 0 skirmisher, 1 kambi | p1: 2, 3
        var state = Given.state().hand(0, card(TUIRSEACH_SKIRMISHER), card(KAMBI)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(Zone.MELEE, state.zoneOf(0), "discarded by Kambi, summoned from the graveyard");
        assertEquals(3, state.power(0));
    }

    @Test
    void anCraiteArmorsmithBoostsByHalfTheHighestArmorInHand() {
        // p0: 0 armorsmith, 1, 2, 3 (5) melee | p1: 4
        var given = Given.state().hand(0, card(AN_CRAITE_ARMORSMITH), unit(1, 1), unit(2, 1)).melee(0, unit(3, 5))
                .hand(1, unit(4, 1));
        var state = given.build();
        state.setArmor(1, 5);
        state.setArmor(2, 3);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(7, state.power(3), "5 Armor: 2 boosts");

        var bare = given.build();
        play(bare, 0, Row.MELEE);
        assertTrue(bare.pendingChoice().isEmpty(), "no armor in hand: nothing");
    }

    @Test
    void heymaeyHerbalistHealsAndBoostsByThreeOnTheRangedRow() {
        // p0: 0 herbalist, 1, 2 (8) melee | p1: 3
        var given = Given.state().hand(0, card(HEYMAEY_HERBALIST), unit(1, 1)).melee(0, unit(2, 8)).hand(1, unit(3, 1));
        var state = given.build();
        state.setPower(2, 4);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(10, state.power(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void dimunWarshipFiresPerPirateAndSummonsTheBiggestBronzePirateWhenItSinks() {
        // p0: 0 warship melee, 1 pirate, graveyard 2 pirate (8), 3 smuggler (3) | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(DIMUN_WARSHIP)).hand(0, card(DIMUN_PIRATE))
                .graveyard(0, card(DIMUN_PIRATE), card(DIMUN_SMUGGLER)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(4), "a random enemy unit takes 1");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "the 1-power warship sinks");
        assertEquals(Zone.MELEE, state.zoneOf(2), "Deathwish: the highest-power bronze Pirate");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void tuirseachBearmasterCountsUniqueBeastsAndSpendsTheBoostOnEnemies() {
        // p0: 0 bearmaster, 1, 2 bear, 3 bear, 4 raging bear melee | p1: 5
        var state = Given.state().hand(0, card(TUIRSEACH_BEARMASTER), unit(1, 1))
                .melee(0, card(SAVAGE_BEAR), card(SAVAGE_BEAR), card(RAGING_BEAR)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0), "two unique Beasts");

        // p0: 0 bearmaster melee, 1 | p1: 2 (5), 3 (5), 4 (5) melee, 5
        var order = Given.state().melee(0, card(TUIRSEACH_BEARMASTER)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        order.setPower(0, 6);
        order.setCharges(0, 1);
        order(order, 0);
        assertEquals(4, order.power(0), "damaged by own boost");
        choose(order, 2);
        choose(order, 4);
        assertTrue(order.pendingChoice().isEmpty(), "that many enemy units");
        assertEquals(List.of(4, 5, 4), List.of(order.power(2), order.power(3), order.power(4)));
    }

    @Test
    void dimunCorsairTakesUpToTwoArmorFromAnAllyAndShipsShortenTheCooldown() {
        // p0: 0 corsair melee, 1 (5) melee, 2 harpooner | p1: 3 (5) melee, 4
        var given = Given.state().melee(0, card(DIMUN_CORSAIR), unit(1, 5)).hand(0, card(WHALE_HARPOONER))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        state.setArmor(1, 3);
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "allies with armor");
        choose(state, 1);
        assertEquals(1, state.armor(1));
        assertEquals(6, state.power(0));
        assertEquals(2, state.cooldown(0));
        play(state, 2, Row.MELEE);
        choose(state, 3);
        assertEquals(1, state.cooldown(0), "a Ship played: Cooldown decreased by 1");

        var thin = given.build();
        thin.setArmor(1, 1);
        thin.setCharges(0, -1);
        order(thin, 0);
        choose(thin, 1);
        assertEquals(0, thin.armor(1));
        assertEquals(5, thin.power(0), "only 1 Armor to take");
    }

    @Test
    void whaleHarpoonerMovesAnEnemyAndHitsItByItsNewRowsSize() {
        // p0: 0 harpooner, 1 | p1: 2 (5) melee, 3 (5), 4 (5) ranged, 5
        var state = Given.state().hand(0, card(WHALE_HARPOONER), unit(1, 1)).melee(1, unit(2, 5))
                .ranged(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(2, state.power(2), "three units on the ranged row");
    }

    @Test
    void anCraiteMarauderSplitsThreeDamageOnTheMeleeRow() {
        // p0: 0 marauder, 1 | p1: 2 (10) melee, 3
        var given = Given.state().hand(0, card(AN_CRAITE_MARAUDER), unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(7, melee.power(2));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(10, ranged.power(2), "Deploy (Melee) only");
    }

    @Test
    void dimunPirateMillsTheTopCardUnlessAShipIsAround() {
        // p0: 0 pirate, 1, deck 2, 3 (top) | p1: 4
        var state = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(Zone.DECK, state.zoneOf(2));

        // p0: 0 pirate, 1, 2 harpooner melee, deck 3, 4 (top) | p1: 5
        var ship = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).melee(0, card(WHALE_HARPOONER))
                .deck(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(ship, 0, Row.MELEE);
        assertEquals(Zone.DECK, ship.zoneOf(4), "a Ship cancels the ability");
    }

    @Test
    void drummondQueensguardCopiesHerselfAtBerserkThree() {
        // p0: 0 queensguard melee, 1 | p1: 2; the copy follows the leaders
        var state = Given.state().melee(0, card(DRUMMOND_QUEENSGUARD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "5 is above Berserk 3");
        state.setPower(0, 3);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        int copy = state.instanceCount() - 1;
        assertEquals(DRUMMOND_QUEENSGUARD, state.def(copy).id());
        assertEquals(Zone.MELEE, state.zoneOf(copy));
        assertEquals(5, state.power(copy), "a base copy");
    }

    @Test
    void anCraiteLongshipPunishesEnemyPlaysWhileOnTheMeleeRow() {
        // p0: 0 longship melee, 1 | p1: 2 (5); player 1 to act
        var melee = Given.state().melee(0, card(AN_CRAITE_LONGSHIP)).hand(0, unit(1, 1)).hand(1, unit(2, 5)).turnOf(1).build();
        play(melee, 2, Row.MELEE);
        assertEquals(4, melee.power(2));

        var ranged = Given.state().ranged(0, card(AN_CRAITE_LONGSHIP)).hand(0, unit(1, 1)).hand(1, unit(2, 5)).turnOf(1).build();
        play(ranged, 2, Row.MELEE);
        assertEquals(5, ranged.power(2), "Melee: only");
    }

    @Test
    void drummondShieldmaidenCallsHerDeckCopiesWhenHurt() {
        // p0: 0 shieldmaiden melee, 1 slash, deck 2 shieldmaiden, 3, 4 shieldmaiden | p1: 5
        var state = Given.state().melee(0, card(DRUMMOND_SHIELDMAIDEN)).hand(0, card(GUTTING_SLASH))
                .deck(0, card(DRUMMOND_SHIELDMAIDEN), unit(3, 1), card(DRUMMOND_SHIELDMAIDEN)).hand(1, unit(5, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(1, state.power(0));
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(Zone.MELEE, state.zoneOf(4));
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void ragingBearMaulsAnAlly() {
        // p0: 0 bear, 1, 2 (5) melee | p1: 3
        var state = Given.state().hand(0, card(RAGING_BEAR), unit(1, 1)).melee(0, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void dimunSmugglerDoublesNextToAShipAndStabsWithZeal() {
        // p0: 0 smuggler, 1, 2 harpooner melee | p1: 3 (5) melee, 4; the copy follows the leaders
        var given = Given.state().hand(0, card(DIMUN_SMUGGLER), unit(1, 1)).melee(0, card(WHALE_HARPOONER))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        int before = state.instanceCount();
        play(state, 0, Row.MELEE);
        assertEquals(before + 1, state.instanceCount(), "next to a Ship: a base copy");
        assertEquals(DIMUN_SMUGGLER, state.def(before).id());
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));

        var apart = given.build();
        play(apart, 0, Row.RANGED);
        assertEquals(before, apart.instanceCount(), "not next to a Ship");
    }

    // ---------------------------------------------------------------- golds

    @Test
    void gremistPurifiesFromTheRangedRowAndAlchemyRefreshesHim() {
        // p0: 0 gremist ranged, 1 mardroeme | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, card(GREMIST)).hand(0, card(MARDROEME)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.LOCK));
        assertFalse(canUseOrder(state, 0), "used");
        special(state, 1);
        choose(state, 2);
        assertTrue(canUseOrder(state, 0), "an Alchemy card played: refreshed");
    }

    @Test
    void udalrykSetsAnEnemysPowerToHisOwnWhileAtBerserkSeven() {
        // p0: 0 udalryk melee, 1 | p1: 2 (10) melee, 3
        var state = Given.state().melee(0, card(UDALRYK_AN_BROKVAR)).hand(0, unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 8);
        assertFalse(canUseOrder(state, 0), "8 is above Berserk 7");
        state.setPower(0, 6);
        order(state, 0);
        choose(state, 2);
        assertEquals(6, state.power(2));
    }

    @Test
    void hymSwapsPowerWithADamagedUnit() {
        // p0: 0 hym, 1, 2 (8) melee | p1: 3 (10), 4 (6) melee, 5
        var state = Given.state().hand(0, card(HYM), unit(1, 1)).melee(0, unit(2, 8)).melee(1, unit(3, 10), unit(4, 6))
                .hand(1, unit(5, 1)).build();
        state.setPower(2, 3);
        state.setPower(3, 7);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "damaged units");
        choose(state, 3);
        assertEquals(7, state.power(0));
        assertEquals(1, state.power(3));
    }

    @Test
    void heymaeyFlaminicaHealsHerRowAtTurnEnd() {
        // p0: 0 flaminica melee, 1 (8) melee, 2 (8) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(HEYMAEY_FLAMINICA), unit(1, 8)).ranged(0, unit(2, 8)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(0, 3);
        state.setPower(1, 5);
        state.setPower(2, 5);
        apply(state, new Pass());
        assertEquals(6, state.power(1));
        assertEquals(5, state.power(2), "another row");
        assertEquals(3, state.power(0), "other units only");
    }

    @Test
    void skjallDestroysHimselfAtBerserkFive() {
        // p0: 0 skjall melee, 1 slash | p1: 2
        var given = Given.state().melee(0, card(SKJALL)).hand(0, card(GUTTING_SLASH)).hand(1, unit(2, 1));
        var alive = given.build();
        special(alive, 1);
        choose(alive, 0);
        assertEquals(6, alive.power(0));

        var dead = given.build();
        dead.setPower(0, 8);
        special(dead, 1);
        choose(dead, 0);
        assertEquals(Zone.GRAVEYARD, dead.zoneOf(0), "damaged to 4");
    }

    @Test
    void giantBoarGrowsByTheWoundedOnMeleeOrByOneWoundOnRanged() {
        // p0: 0 boar, 1, 2 (8) melee | p1: 3 (8), 4 (8) melee, 5
        var given = Given.state().hand(0, card(GIANT_BOAR), unit(1, 1)).melee(0, unit(2, 8)).melee(1, unit(3, 8), unit(4, 8))
                .hand(1, unit(5, 1));
        var melee = given.build();
        melee.setPower(2, 5);
        melee.setPower(3, 6);
        play(melee, 0, Row.MELEE);
        assertEquals(6, melee.power(0), "two damaged units");

        var ranged = given.build();
        ranged.setPower(2, 5);
        ranged.setPower(3, 6);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2, 3), options(ranged));
        choose(ranged, 2);
        assertEquals(7, ranged.power(0), "damaged by 3");
    }

    @Test
    void yoanaHealsWithChargesEarnedByHerNeighboursWounds() {
        // p0: 0 (8) melee, 1 yoana melee, 2 slash | p1: 3
        var state = Given.state().melee(0, unit(0, 8), card(YOANA)).hand(0, card(GUTTING_SLASH)).hand(1, unit(3, 1)).build();
        state.setPower(0, 4);
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 0);
        assertEquals(6, state.power(0));
        assertEquals(0, state.charges(1));
        special(state, 2);
        choose(state, 0);
        assertEquals(2, state.power(0));
        assertEquals(1, state.charges(1), "an adjacent unit took damage");
    }

    @Test
    void derranWoundsHimselfAndMillsAChosenCardOnTheRangedRow() {
        // p0: 0 derran, 1, deck 2, 3 | p1: 4
        var given = Given.state().hand(0, card(DERRAN), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1)).hand(1, unit(4, 1));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(5, ranged.power(0));
        assertEquals(List.of(2, 3), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(8, melee.power(0), "Deploy (Ranged) only");
        assertTrue(melee.pendingChoice().isEmpty());
    }

    @Test
    void ermionPlaysAnAlchemyCardFromTheDeckOnTheRangedRow() {
        // p0: 0 ermion, 1, deck 2 mardroeme, 3 | p1: 4 (5) melee, 5
        var given = Given.state().hand(0, card(ERMION), unit(1, 1)).deck(0, card(MARDROEME), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 4);
        assertEquals(11, state.power(4), "Mardroeme played from the deck");

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void morkvargRisesFromTheGraveyardHoweverHeGotThere() {
        // destroyed: p0: 0 morkvarg melee, 1 slash | p1: 2
        var destroyed = Given.state().melee(0, card(MORKVARG)).hand(0, card(GUTTING_SLASH)).hand(1, unit(2, 1)).build();
        destroyed.setPower(0, 3);
        special(destroyed, 1);
        choose(destroyed, 0);
        assertEquals(Zone.MELEE, destroyed.zoneOf(0));
        assertEquals(5, destroyed.power(0));
        assertTrue(destroyed.hasStatus(0, Status.DOOMED));

        // discarded: p0: 0 morkvarg, 1 kambi | p1: 2, 3
        var discarded = Given.state().hand(0, card(MORKVARG), card(KAMBI)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(discarded, 1, Row.RANGED);
        assertEquals(Zone.MELEE, discarded.zoneOf(0));
        assertTrue(discarded.hasStatus(0, Status.DOOMED));

        // milled: p0: 0 pirate, 1, deck 2 morkvarg | p1: 3
        var milled = Given.state().hand(0, card(DIMUN_PIRATE), unit(1, 1)).deck(0, card(MORKVARG)).hand(1, unit(3, 1)).build();
        play(milled, 0, Row.RANGED);
        assertEquals(Zone.MELEE, milled.zoneOf(2));
        assertTrue(milled.hasStatus(2, Status.DOOMED));
    }

    @Test
    void vabjornPlaysARaidFromTheDeckOnTheMeleeRow() {
        // p0: 0 vabjorn, 1, deck 2 slash, 3 mardroeme | p1: 4 (10) melee, 5
        var given = Given.state().hand(0, card(VABJORN), unit(1, 1)).deck(0, card(GUTTING_SLASH), card(MARDROEME))
                .melee(1, unit(4, 10)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "Raids only");
        choose(state, 2);
        choose(state, 4);
        assertEquals(6, state.power(4));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void haraldHoundsnoutBringsThreePalsAndWoundsAnAllyOnCooldown() {
        // p0: 0 harald, 1 | p1: 2 (10) melee, 3; the Pals follow the leaders
        var state = Given.state().hand(0, card(HARALD_HOUNDSNOUT), unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
        int before = state.instanceCount();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(before, before + 1, before + 2), Board.row(state, 0, Row.RANGED), "the other row");
        for (int pal = before; pal < before + 3; pal++) {
            assertEquals(HARALDS_PAL, state.def(pal).id());
            assertTrue(state.hasStatus(pal, Status.DOOMED));
        }

        // p0: 0 harald melee, 1 pal ranged, 2 | p1: 3 (10) melee, 4
        var order = Given.state().melee(0, card(HARALD_HOUNDSNOUT)).ranged(0, card(HARALDS_PAL)).hand(0, unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).build();
        order.setCharges(0, -1);
        order(order, 0);
        choose(order, 1);
        assertEquals(Zone.GRAVEYARD, order.zoneOf(1), "the 1-power Pal dies");
        assertEquals(8, order.power(3), "its Deathwish");
        assertEquals(1, order.cooldown(0));
    }

    @Test
    void birnaBranDrawsUpToTwoAndDiscardsAsMany() {
        // p0: 0 birna, 1, deck 2, 3, 4 (top) | p1: 5
        var given = Given.state().hand(0, card(BIRNA_BRAN), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1));
        var two = given.build();
        play(two, 0, Row.MELEE);
        assertEquals(EffectContext.YES_NO, options(two), "draw a card?");
        choose(two, 1);
        assertEquals(Zone.HAND, two.zoneOf(4));
        choose(two, 1);
        assertEquals(Zone.HAND, two.zoneOf(3));
        assertEquals(List.of(1, 4, 3), options(two), "then Discard as many");
        choose(two, 4);
        choose(two, 3);
        assertTrue(two.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, two.zoneOf(3));
        assertEquals(Zone.GRAVEYARD, two.zoneOf(4));
        assertEquals(0, two.counter(0));

        var none = given.build();
        play(none, 0, Row.MELEE);
        choose(none, 0);
        assertTrue(none.pendingChoice().isEmpty(), "nothing drawn, nothing discarded");
        assertEquals(Zone.DECK, none.zoneOf(4));

        var one = given.build();
        play(one, 0, Row.MELEE);
        choose(one, 1);
        choose(one, 0);
        assertEquals(List.of(1, 4), options(one));
        choose(one, 1);
        assertTrue(one.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, one.zoneOf(1));

        // p0: 0 birna, 1 | p1: 2
        var empty = Given.state().hand(0, card(BIRNA_BRAN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(empty, 0, Row.MELEE);
        assertTrue(empty.pendingChoice().isEmpty(), "an empty deck: no question");
    }

    @Test
    void coralDrawsAndDiscardsAndEveryOwnDiscardStrikesARandomEnemy() {
        // p0: 0 coral melee, 1, deck 2 | p1: 3 (10) melee, 4 kambi, 5, 6
        var state = Given.state().melee(0, card(CORAL)).hand(0, unit(1, 1)).deck(0, unit(2, 1)).melee(1, unit(3, 10))
                .hand(1, card(KAMBI), unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1, 2), options(state), "the drawn card is in the hand");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(8, state.power(3), "a random enemy unit takes 2");
        apply(state, new Pass());
        play(state, 4, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(6), "Kambi: the opponent's rightmost card");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1), "then ours");
        assertEquals(8 + 5 - 2, state.power(3) + state.power(4), "only our discard counts: 2 once");
    }

    @Test
    void holgerBlackhandBoostsShipsAndShootsForPirates() {
        // p0: 0 holger, 1 harpooner, 2 pirate | p1: 3 (10) melee, 4, 5, 6
        var state = Given.state().hand(0, card(HOLGER_BLACKHAND), card(WHALE_HARPOONER), card(DIMUN_PIRATE))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(8, state.power(3));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(3, state.power(1), "a Ship played: boosted by 1");
        assertEquals(7, state.power(3), "harpooned to the ranged row, alone there");
        play(state, 5, Row.RANGED);
        int enemies = enemyPower(state);
        play(state, 2, Row.MELEE);
        assertEquals(enemies - 1, enemyPower(state), "a Pirate played: a random enemy takes 1");
    }

    @Test
    void svanrigeGrowsByTheLastNonNeutralUnitBuriedThisRound() {
        // p0: 0 svanrige, 1 slash, 2 warcrier melee | p1: 3 (10) melee, 4, 5
        var state = Given.state().hand(0, card(SVANRIGE_TUIRSEACH), card(GUTTING_SLASH)).melee(0, card(AN_CRAITE_WARCRIER))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 1);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(3, state.counter(0), "remembered from the hand");
        play(state, 4, Row.MELEE);
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0), "An Craite Warcrier's base power 4");

        // p0: 0 svanrige, 1 slash, 2 neutral (5) melee | p1: 3
        var neutral = Given.state().hand(0, card(SVANRIGE_TUIRSEACH), card(GUTTING_SLASH)).melee(0, neutral(2, 5))
                .hand(1, unit(3, 1)).build();
        special(neutral, 1);
        choose(neutral, 2);
        assertEquals(0, neutral.counter(0), "a Neutral unit does not count");

        // p0: 0 svanrige | p1: 1; a new round forgets
        var reset = Given.state().hand(0, card(SVANRIGE_TUIRSEACH)).hand(1, unit(1, 1)).build();
        reset.setCounter(0, 3);
        apply(reset, new Pass());
        apply(reset, new Pass());
        assertEquals(2, reset.round());
        assertEquals(0, reset.counter(0));
    }

    @Test
    void olafGrowsByTwiceHisWounds() {
        // p0: 0 olaf melee, 1 | p1: 2
        var given = Given.state().melee(0, card(OLAF)).hand(0, unit(1, 1)).hand(1, unit(2, 1));
        var wounded = given.build();
        wounded.setCharges(0, 1);
        wounded.setPower(0, 7);
        order(wounded, 0);
        assertEquals(13, wounded.power(0));

        var whole = given.build();
        whole.setCharges(0, 1);
        order(whole, 0);
        assertEquals(10, whole.power(0));
    }

    @Test
    void ulfhedinnHalvesAnEnemyOrItsNeighboursTooAtBloodthirstThree() {
        // p0: 0 ulfhedinn, 1 | p1: 2 (9), 3 (8), 4 (7), 5 (5) melee, 6
        var given = Given.state().hand(0, card(ULFHEDINN), unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 8), unit(4, 7), unit(5, 5)).hand(1, unit(6, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 3);
        assertEquals(4, plain.power(3), "half of 8");

        var bloodthirst = given.build();
        bloodthirst.setPower(2, 8);
        bloodthirst.setPower(4, 6);
        bloodthirst.setPower(5, 4);
        play(bloodthirst, 0, Row.MELEE);
        choose(bloodthirst, 4);
        assertEquals(List.of(8, 4, 3, 2), List.of(bloodthirst.power(2), bloodthirst.power(3), bloodthirst.power(4),
                bloodthirst.power(5)), "the target and its neighbours, each by half its power");
    }

    @Test
    void cerysFearlessComesAfterNineWoundsToAlliesAndMovesHealthBetweenThem() {
        // p0: deck 0 cerys, 1 (20) melee, 2 (10) melee, 3 slash, 4 slash | p1: 5 slash, 6, 7
        var state = Given.state().deck(0, card(CERYS_FEARLESS)).melee(0, unit(1, 20), unit(2, 10))
                .hand(0, card(GUTTING_SLASH), card(GUTTING_SLASH)).hand(1, card(GUTTING_SLASH), unit(6, 1), unit(7, 1)).build();
        state.setCounter(0, 7);
        special(state, 3);
        choose(state, 1);
        assertEquals(8, state.counter(0));
        special(state, 5);
        choose(state, 1);
        assertEquals(8, state.counter(0), "the opponent's damage does not count");
        special(state, 4);
        choose(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(0), "the ninth wound: Summoned to the Ranged row");
        assertEquals(8, state.power(1));
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(1), options(state), "damaged allies");
        choose(state, 1);
        assertEquals(20, state.power(1), "Healed");
        assertEquals(List.of(2), options(state), "another allied unit");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "damaged by the 12 Healed: destroyed");
    }

    @Test
    void kambiDiscardsTheRightmostCardOfBothHands() {
        // p0: 0 kambi, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(KAMBI), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(Zone.HAND, state.zoneOf(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void cerysAnCraiteSpawnsAShieldmaidenOnMeleeAndAQueensguardOnRanged() {
        // p0: 0 cerys, 1 | p1: 2; the spawn follows the leaders
        var given = Given.state().hand(0, card(CERYS_AN_CRAITE), unit(1, 1)).hand(1, unit(2, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        int spawned = melee.instanceCount() - 1;
        assertEquals(DRUMMOND_SHIELDMAIDEN, melee.def(spawned).id());
        assertEquals(Zone.MELEE, melee.zoneOf(spawned));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(DRUMMOND_QUEENSGUARD, ranged.def(ranged.instanceCount() - 1).id());
        assertEquals(Zone.RANGED, ranged.zoneOf(ranged.instanceCount() - 1));
    }

    @Test
    void crachArmorsHisCrewAndTheyClashWithTheWeakestEnemyWhenPlayedBesideHim() {
        // p0: 0 crach, 1 pirate, 2 harpooner, 3 | p1: 4 (5), 5 (3) melee, 6, 7
        var state = Given.state().hand(0, card(CRACH_AN_CRAITE), card(DIMUN_PIRATE), card(WHALE_HARPOONER), unit(3, 1))
                .melee(1, unit(4, 5), unit(5, 3)).hand(1, unit(6, 9), unit(7, 9)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(state), "Pirates and Ships in hand");
        choose(state, 1);
        choose(state, 2);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(2, state.armor(1));
        assertEquals(2, state.armor(2));
        assertEquals(0, state.armor(3));
        play(state, 6, Row.RANGED);
        play(state, 1, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5), "the 3-power enemy took the Pirate's 8");
        assertEquals(7, state.power(1), "the Pirate took 3: 2 on the armor");
        assertEquals(0, state.armor(1));
        assertTrue(canUseOrder(state, 0), "two turns later the Cooldown is over, and the turn stays open");
        order(state, 0);
        choose(state, 4);
        assertEquals(4, state.power(4));
        assertEquals(2, state.cooldown(0));
    }
}
