package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.DATA;
import static io.github.digitalsmile.gwent.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.gwent.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelAmbushCards.CRUSHING_TRAP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelAmbushCards.MAHAKAM_HORN;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelAmbushCards.PITFALL_TRAP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelAmbushCards.SERPENT_TRAP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.ZOLTAN_CHIVAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_ARCHER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.CARGO;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelUroborosCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Uroboros set. Ids: player 0's cards in the order added, then player 1's; created
/// cards follow.
@Tag("data")
class ScoiataelUroborosCardsTest {

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    /// Answers every pending question of the player to act with its first option.
    private static void answerFirst(GameState state) {
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
    }

    @Test
    void theTrapsAreTheDumpsTrapCards() {
        var traps = DATA.pool().entries().map(entry -> entry.def()).filter(def -> def.categories().contains("Trap"))
                .map(CardDef::id).collect(Collectors.toSet());
        assertEquals(traps, TRAPS);
    }

    @Test
    void telianynShufflesAnAllyBackAndPlaysTheTopElfWithADeploy() {
        // p0: 0 telianyn, 1 (1) melee, deck 2 archer, 3 (top) | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(TELIANYN_AEP_COLLEN)).melee(0, unit(1, 1))
                .deck(0, card(DOL_BLATHANNA_ARCHER), unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.DECK, state.zoneOf(1));
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertEquals(Zone.MELEE, state.zoneOf(2), "the top Elf with a Deploy");
        assertEquals(9 - 3, state.power(4));
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void telianynsOrderPlaysBackupPlanOrWhenDoomedShootsForEachDoomedUnit() {
        // p0: 0 telianyn melee, 1 deadeye melee, 2 | p1: 3 (9) melee, 4
        var state = Given.state().melee(0, card(TELIANYN_AEP_COLLEN), card(ELVEN_DEADEYE)).hand(0, unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        state.addStatus(1, Status.DOOMED);
        state.setCharges(0, 1);
        order(state, 0);
        assertTrue(state.pendingChoice().isPresent(), "Backup Plan's Create");
        assertEquals(BACKUP_PLAN, state.def(state.instanceCount() - 1).id());

        // p0: 0 telianyn melee (Doomed), 1 deadeye melee (Doomed), 2 | p1: 3 (9) melee, 4
        var doomed = Given.state().melee(0, card(TELIANYN_AEP_COLLEN), card(ELVEN_DEADEYE)).hand(0, unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        doomed.addStatus(0, Status.DOOMED);
        doomed.addStatus(1, Status.DOOMED);
        doomed.setCharges(0, 1);
        order(doomed, 0);
        choose(doomed, 3);
        assertEquals(9 - 2, doomed.power(3));
    }

    @Test
    void theHeistSpawnsThreeCargosAndEchoes() {
        // p0: 0 heist, 1 | p1: 2
        var state = Given.state().hand(0, card(THE_HEIST), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(List.of(CARGO, CARGO, CARGO), row(state, 0, Row.RANGED).stream().map(id -> state.def(id).id()).toList());
        assertTrue(REGISTRY.find(THE_HEIST).orElseThrow().roundStart().isPresent(), "Echo");
    }

    @Test
    void backupPlanHitsTheLastUnitTheOpponentPlayedAndCreatesANewDeployElf() {
        // p0: 0 backup plan, 1 archer, 2 | p1: 3, 4, 5
        var state = Given.state().turnOf(1).hand(0, card(BACKUP_PLAN), card(DOL_BLATHANNA_ARCHER), unit(2, 1))
                .hand(1, unit(3, 5), unit(4, 5), unit(5, 1)).build();
        play(state, 3, Row.MELEE);
        play(state, 2, Row.MELEE);
        play(state, 4, Row.RANGED);
        special(state, 0);
        assertEquals(List.of(5, 3), List.of(state.power(3), state.power(4)), "the last one played");
        var offers = options(state);
        assertFalse(offers.isEmpty());
        for (int id : offers) {
            var def = card(id);
            assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.SCOIATAEL), List.of(def.type(), def.color(),
                    def.faction()), "card " + id);
            assertTrue(def.categories().contains("Elf") && def.keywords().contains("deploy"), "card " + id);
            assertTrue(id != DOL_BLATHANNA_ARCHER, "not in the starting deck");
        }
    }

    @Test
    void tricksterMovesTheLastPlayedEnemyAndMakesItHateElves() {
        // p0: 0 trickster, 1 brigade, 2 | p1: 3 (5), 4, 5
        var state = Given.state().turnOf(1).hand(0, card(TRICKSTER), card(VRIHEDD_BRIGADE), unit(2, 1))
                .hand(1, unit(3, 5), unit(4, 1), unit(5, 1)).build();
        play(state, 3, Row.MELEE);
        play(state, 0, Row.MELEE);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        assertTrue((state.infusions(3) & 1 << Infusions.ELVEN_TRICK) != 0);
        assertEquals(5, state.power(3), "not hurt by the Trickster's own play");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 4);
        assertEquals(5 - 1, state.power(3), "an Elf played");
    }

    @Test
    void angusBoostsEveryDeadeyeThatArrivesForTheRestOfTheGame() {
        // p0: 0 angus, 1 waylay, 2 | p1: 3 (9) melee, 4
        var state = Given.state().hand(0, card(ANGUS_BRI_CRI), card(WAYLAY), unit(2, 1)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.counter(0));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        int deadeye = instancesOf(state, ELVEN_DEADEYE).getFirst();
        assertEquals(card(ELVEN_DEADEYE).power() + 1, state.power(deadeye));

        // p0: 0 angus in the graveyard (deployed once), 1 waylay, 2 | p1: 3 (9) melee, 4
        var later = Given.state().graveyard(0, card(ANGUS_BRI_CRI)).hand(0, card(WAYLAY), unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        later.setCounter(0, 1);
        special(later, 1);
        choose(later, 3);
        int spawned = instancesOf(later, ELVEN_DEADEYE).getFirst();
        assertEquals(card(ELVEN_DEADEYE).power() + 1, later.power(spawned), "from the graveyard");
    }

    @Test
    void angusStartsInTheHandWithFourUniqueTraps() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 20; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.addAll(List.of(card(SERPENT_TRAP), card(PITFALL_TRAP), card(CRUSHING_TRAP), card(MAHAKAM_HORN),
                card(ANGUS_BRI_CRI)));
        for (long seed = 1; seed <= 10; seed++) {
            var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
            var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck, deck)).state();
            InvariantChecker.requireValid(state);
            assertEquals(Zone.HAND, state.zoneOf(24), "seed " + seed);
        }
    }

    @Test
    void riordainPlaysAnElfNextToATrapAndATrapNextToAnElf() {
        // p0: 0 serpent trap melee, 1 riordain, deck 2 archer, 3 pitfall | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, card(SERPENT_TRAP)).hand(0, card(RIORDAIN))
                .deck(0, card(DOL_BLATHANNA_ARCHER), card(PITFALL_TRAP)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(2), options(state), "an Elf from the deck");
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        answerFirst(state);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(Zone.DECK, state.zoneOf(3), "no Elf next to Riordain");

        // p0: 0 brigade melee, 1 riordain, deck 2 pitfall | p1: 3 (9) melee, 4
        var elf = Given.state().melee(0, card(VRIHEDD_BRIGADE)).hand(0, card(RIORDAIN)).deck(0, card(PITFALL_TRAP))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        play(elf, 1, Row.MELEE);
        assertEquals(List.of(2), options(elf), "a Trap from the deck");
        choose(elf, 2);
        answerFirst(elf);
        assertTrue(elf.zoneOf(2).isRow());
        assertTrue(elf.faceDown(2));
    }

    @Test
    void deceptionSpawnsThreeDeadeyesWhenItsTimerRunsOut() {
        // p0: 0 deception, 1, 2, 3 | p1: 4, 5, 6
        var state = Given.state().hand(0, card(DECEPTION), unit(1, 1), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 4, Row.MELEE);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertTrue(state.faceDown(0));
        play(state, 5, Row.MELEE);
        play(state, 2, Row.RANGED);
        apply(state, new EndTurn());
        assertFalse(state.faceDown(0), "Timer 3");
        assertEquals(3, instancesOf(state, ELVEN_DEADEYE).stream().filter(id -> state.zoneOf(id) == Zone.MELEE).count());
    }

    @Test
    void deceptionsSpringSpawnsTwoDeadeyes() {
        // p0: 0 deception, 1 | p1: 2
        var state = Given.state().hand(0, card(DECEPTION), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        play(state, 2, Row.MELEE);
        order(state, 0);
        assertEquals(2, instancesOf(state, ELVEN_DEADEYE).size());
        assertFalse(state.faceDown(0));
    }

    @Test
    void stickySituationFlipsOnASmallEnemyThenBoostsItsNeighboursUntilTheOpponentPasses() {
        // p0: 0 (1) melee, 1 sticky, 2, 3 | p1: 4 (4), 5
        var state = Given.state().melee(0, unit(0, 1)).hand(0, card(STICKY_SITUATION), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 4), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(1, state.power(0), "face down: no boost");
        play(state, 4, Row.MELEE);
        assertFalse(state.faceDown(1), "a unit with 4 power");
        play(state, 2, Row.RANGED);
        assertEquals(1 + 2, state.power(0));
        apply(state, new Pass());
        assertTrue(state.hasStatus(1, Status.LOCK), "the opponent passed while it was face up");
        assertEquals(1, state.counter(1));
    }

    @Test
    void stickySituationsSpringBoostsAHandUnitAndLocksIt() {
        // p0: 0 sticky, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(STICKY_SITUATION), unit(1, 1), unit(2, 1)).hand(1, unit(3, 5), unit(4, 1))
                .build();
        play(state, 0, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertTrue(state.faceDown(0), "5 power: no flip");
        order(state, 0);
        choose(state, 1);
        assertEquals(1 + 6, state.power(1));
        assertTrue(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void hostageTakerSeizesAUnitUpToTheTrapsPlayedThisRoundAsADeadeye() {
        // p0: 0 hostage taker, 1 | p1: 2 (1) melee, 3 (2) melee, 4
        var state = Given.state().hand(0, card(HOSTAGE_TAKER), unit(1, 1)).melee(1, unit(2, 1), unit(3, 2))
                .hand(1, unit(4, 1)).build();
        state.recordPlay(0, SERPENT_TRAP);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "one Trap: up to 1 power");
        choose(state, 2);
        assertEquals(List.of(0, ELVEN_DEADEYE, 1), List.of(state.sideOf(2), state.def(2).id(), state.power(2)));

        // p0: 0 hostage taker, 1 | p1: 2 (1) melee, 3
        var none = Given.state().hand(0, card(HOSTAGE_TAKER), unit(1, 1)).melee(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(none, 0, Row.MELEE);
        assertTrue(none.pendingChoice().isEmpty(), "no Trap: nothing with 0 or less power");
        assertEquals(1, none.sideOf(2));
    }

    @Test
    void trapmakerGrowsForEachFaceDownAlliedTrap() {
        // p0: 0 serpent melee (face down), 1 pitfall melee (face down), 2 crushing melee, 3 trapmaker | p1: 4
        var state = Given.state().melee(0, card(SERPENT_TRAP), card(PITFALL_TRAP), card(CRUSHING_TRAP))
                .hand(0, card(TRAPMAKER)).hand(1, unit(4, 1)).build();
        state.setFaceDown(0, true);
        state.setFaceDown(1, true);
        play(state, 3, Row.RANGED);
        assertEquals(card(TRAPMAKER).power() + 2 * 3, state.power(3));
    }

    @Test
    void mahakamPassCreatesAnArmoredDwarfAndPlaysTempering() {
        // p0: 0 pass, 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(MAHAKAM_PASS), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        var offers = options(state);
        for (int id : offers) {
            var def = card(id);
            assertEquals(List.of(CardType.UNIT, Faction.SCOIATAEL), List.of(def.type(), def.faction()), "card " + id);
            assertTrue(def.categories().contains("Dwarf"), "card " + id);
        }
        int dwarf = state.instanceCount();
        choose(state, offers.getFirst());
        choose(state, Row.MELEE.ordinal());
        answerFirst(state);
        assertEquals(offers.getFirst(), state.def(dwarf).id());
        assertTrue(state.armor(dwarf) >= card(offers.getFirst()).armor() + 4, "4 Armor more");

        play(state, 3, Row.MELEE);
        assertTrue(state.charges(0) > 0);
        order(state, 0);
        choose(state, dwarf);
        assertTrue(instancesOf(state, ScoiataelTokenCards.TEMPERING).stream().anyMatch(id -> state.zoneOf(id) != Zone.HAND));
    }

    @Test
    void eudoraInfusesAZoltanAndBanishesHerselfAtTheStartOfTheGame() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 23; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.addAll(List.of(card(ZOLTAN_CHIVAY), card(EUDORA_BRECKENRIGGS)));
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 1, deck, deck)).state();
        InvariantChecker.requireValid(state);
        assertEquals(Zone.BANISHED, state.zoneOf(24));
        assertTrue((state.infusions(23) & 1 << Infusions.EUDORA) != 0, "Zoltan Chivay");
    }

    @Test
    void anInfusedZoltanSpawnsEudoraToItsRight() {
        // p0: 0 zoltan (Infused), 1 eudora banished, 2 | p1: 3
        var state = Given.state().hand(0, card(ZOLTAN_CHIVAY)).graveyard(0, card(EUDORA_BRECKENRIGGS)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setInfusions(0, 1 << Infusions.EUDORA);
        play(state, 0, Row.MELEE);
        var melee = row(state, 0, Row.MELEE);
        assertEquals(2, melee.size());
        int eudora = melee.get(1);
        assertEquals(EUDORA_BRECKENRIGGS, state.def(eudora).id());
        assertEquals(card(EUDORA_BRECKENRIGGS).power() + 1, state.power(eudora), "one Zoltan in the starting deck");
    }
}
