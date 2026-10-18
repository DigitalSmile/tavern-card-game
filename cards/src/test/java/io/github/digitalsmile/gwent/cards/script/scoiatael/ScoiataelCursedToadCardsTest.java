package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.ALZURS_THUNDER;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCrimsonCurseCards.DRYAD_FLEDGLING;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCursedToadCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelPriceOfPowerCards.TORQUE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DANA_MEADBH_CARETAKER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.FROG;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.LAKE_GUARDIAN_DAWN_ASPECT;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Cursed Toad set. Ids: player 0's cards in the order added, then player 1's;
/// created cards follow.
@Tag("data")
class ScoiataelCursedToadCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    /// A bronze Scoia'tael unit with `categories` and no script.
    private static CardDef scoiatael(int id, int power, String... categories) {
        return new CardDef(id, Faction.SCOIATAEL, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, power, 0, 4,
                List.of(categories), Set.of(), id, false, true);
    }

    /// A bronze Scoia'tael unit of `category` whose text has Harmony (it has no script).
    private static CardDef harmonyUnit(int id, String category) {
        return new CardDef(id, Faction.SCOIATAEL, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 1, 0, 4,
                List.of(category), Set.of(ScoiataelKeywords.HARMONY), id, false, true);
    }

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void mysteriesOfLocFeainnTellsItsStoryThroughHarmonyUnits() {
        // p0: 0 mysteries, 1 elf, 2 harmony dwarf, 3 dryad naiad, 4 harmony gnome, 5 | p1: 6-9
        var state = Given.state().hand(0, card(MYSTERIES_OF_LOC_FEAINN), scoiatael(901, 1, "Elf"),
                        harmonyUnit(902, "Dwarf"), scoiatael(903, 2, "Dryad", "Naiad"), harmonyUnit(904, "Gnome"), unit(5, 1))
                .hand(1, unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1)).build();
        play(state, 0, Row.MELEE);
        int dawn = state.instanceCount() - 1;
        assertEquals(List.of(MYSTERIES_OF_LOC_FEAINN, LAKE_GUARDIAN_DAWN_ASPECT), cardIds(state, row(state, 0, Row.MELEE)));
        assertEquals(4, state.power(dawn), "Elf, Dwarf, Dryad and Gnome in the starting deck");
        assertTrue(state.hasStatus(dawn, Status.DOOMED));

        play(state, 6, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(1, state.counter(0), "Chapter 1");
        assertEquals(1, state.power(2), "not boosted by the progress that starts Chapter 1");
        play(state, 7, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertEquals(2 + 2, state.power(3), "one for each category");
        play(state, 8, Row.MELEE);
        play(state, 4, Row.MELEE);
        assertEquals(1 + 1, state.power(4), "Chapter 1 still boosts the unit that ends it");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story is over");
        var offers = options(state);
        assertFalse(offers.isEmpty());
        for (int id : offers) {
            var def = card(id);
            assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.SCOIATAEL), List.of(def.type(), def.color(),
                    def.faction()), "card " + id);
            assertFalse(Set.of("Dwarf", "Dryad", "Gnome").contains(def.categories().getFirst()), "card " + id);
        }
    }

    @Test
    void lakeGuardianDuskAspectsHarmonyWorksFromTheHandAndTheDeck() {
        // p0: 0 dusk, 1 elf, deck 2 dusk | p1: 3
        var state = Given.state().hand(0, card(LAKE_GUARDIAN_DUSK_ASPECT), scoiatael(901, 1, "Elf"))
                .deck(0, card(LAKE_GUARDIAN_DUSK_ASPECT)).hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        int power = card(LAKE_GUARDIAN_DUSK_ASPECT).power();
        assertEquals(List.of(power + 1, power + 1), List.of(state.power(0), state.power(2)));
    }

    @Test
    void antherionInfusesAnAllyWithHarmony() {
        // p0: 0 antherion melee, 1 (1) melee, 2 elf | p1: 3, 4
        var state = Given.state().melee(0, card(ANTHERION), unit(1, 1)).hand(0, scoiatael(902, 1, "Elf"))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertTrue(ScoiataelKeywords.hasHarmony(state, 1));
        assertTrue((state.infusions(1) & 1 << Infusions.HARMONY) != 0);
        play(state, 2, Row.MELEE);
        assertEquals(1 + 1, state.power(1));
        assertEquals(card(ANTHERION).power() + 1, state.power(0), "its own Harmony");
    }

    @Test
    void chameleonTakesANewPrimaryCategoryAndCarriesItIntoItsReplay() {
        // p0: 0 chameleon, 1 dryad fledgling melee, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(CHAMELEON)).melee(0, card(DRYAD_FLEDGLING)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        int fledgling = card(DRYAD_FLEDGLING).power();
        play(state, 0, Row.MELEE);
        assertEquals(fledgling + 1, state.power(1), "a Beast at first");
        var first = ScoiataelKeywords.chameleonCategory(state, 0).orElseThrow();
        assertFalse(Set.of("Beast", "Dryad").contains(first), first);
        assertEquals(first, ScoiataelKeywords.primaryCategory(state, 0).orElseThrow());

        play(state, 3, Row.MELEE);
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(fledgling + 2, state.power(1), "replayed as its unique category");
        var second = ScoiataelKeywords.chameleonCategory(state, 0).orElseThrow();
        assertNotEquals(first, second);
        assertEquals(card(CHAMELEON).power() - 1, state.basePower(0));
        assertEquals(card(CHAMELEON).power() - 1, state.power(0));
    }

    @Test
    void prismPendantGivesVitalityToAlliesAndBleedingToEnemiesASpecialTargets() {
        // p0: 0 pendant melee, 1 (3) melee, 2 swallow, 3 thunder | p1: 4 (30) melee, 5, 6
        var state = Given.state().melee(0, card(PRISM_PENDANT), unit(1, 3)).hand(0, card(SWALLOW), card(ALZURS_THUNDER))
                .melee(1, unit(4, 30)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 2);
        choose(state, 1);
        assertEquals(card(SWALLOW).provision() - 1, state.vitality(1), "a tick at the end of the turn");
        play(state, 5, Row.MELEE);
        special(state, 3);
        choose(state, 4);
        assertEquals(-card(ALZURS_THUNDER).provision(), state.vitality(4));
    }

    @Test
    void giantslayerArmorsAgainstABiggerUnitAndWearsItDown() {
        // p0: 0 giantslayer, 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(GIANTSLAYER), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.armor(0));
        assertEquals(9 - 1, state.power(2), "Barricade at the end of the turn");

        // p0: 0 giantslayer, 1 | p1: 2 (2) melee, 3
        var small = Given.state().hand(0, card(GIANTSLAYER), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1)).build();
        play(small, 0, Row.MELEE);
        choose(small, 2);
        assertEquals(List.of(0, 2), List.of(small.armor(0), small.power(2)), "no Armor, no Barricade");
    }

    @Test
    void giantslayerGainsResilienceOnADeathblow() {
        // p0: 0 giantslayer, 1 | p1: 2 (9, damaged to 1) melee, 3
        var state = Given.state().hand(0, card(GIANTSLAYER), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        state.setPower(2, 1);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void aucwennMakesNaiadsNatureCardsAndFeedsTheTreants() {
        // p0: 0 aucwenn, 1 naiad fledgling, 2, deck 3 naiad pondkeeper | p1: 4, 5
        var state = Given.state().hand(0, card(AUCWENN), card(NAIAD_FLEDGLING), unit(2, 1)).deck(0, card(NAIAD_PONDKEEPER))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasCategory(1, "Nature") && state.hasCategory(3, "Nature"), "in the hand and in the deck");
        assertFalse(state.hasCategory(2, "Nature"));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        var treants = instancesOf(state, WANDERING_TREANT);
        assertEquals(1, treants.size(), "the Naiad is a Nature card");
        int treant = treants.getFirst();
        assertEquals(List.of(2, 1), List.of(state.power(treant), state.vitality(treant)),
                "power 1 (Aucwenn's Symbiosis), Vitality 2 (two Dryads), a tick at the end of the turn");
    }

    @Test
    void frogMatingSeasonGivesVitalityAndSurroundsTheChosenWithFrogs() {
        // p0: 0 season, 1 (2) melee, 2 (3) melee, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(FROG_MATING_SEASON)).melee(0, unit(1, 2), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 0);
        choose(state, 1);
        choose(state, 2);
        var melee = row(state, 0, Row.MELEE);
        assertEquals(List.of(FROG, 1, FROG, FROG, 2, FROG), melee.stream().map(id -> id == 1 || id == 2 ? id
                : state.def(id).id()).toList());
        assertEquals(List.of(2 + 3, 3 + 3), List.of(state.power(1), state.power(2)),
                "a tick of its own and one for each Frog next to it");
        assertEquals(List.of(1, 1), List.of(state.vitality(1), state.vitality(2)));
    }

    @Test
    void naiadPondkeeperFromMeleeShootsWithATreantAndResetsIt() {
        // p0: 0 pondkeeper, 1 treant (5) melee, 2 | p1: 3 (9) melee, 4
        var state = Given.state().hand(0, card(NAIAD_PONDKEEPER)).melee(0, card(WANDERING_TREANT)).hand(0, unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setPower(1, 5);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, 3);
        assertEquals(9 - 5, state.power(3));
        assertEquals(card(WANDERING_TREANT).power(), state.power(1));
    }

    @Test
    void naiadPondkeeperFromRangedInfusesSymbiosis() {
        // p0: 0 pondkeeper, 1 (1) melee, 2 dryad melee, 3 frost | p1: 4 (5) melee, 5, 6
        var state = Given.state().hand(0, card(NAIAD_PONDKEEPER)).melee(0, unit(1, 1), card(YOUNG_DRYAD))
                .hand(0, card(BITING_FROST)).melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1), options(state), "not the Young Dryad, which has Symbiosis");
        choose(state, 1);
        assertTrue(ScoiataelKeywords.hasSymbiosis(state, 1));
        play(state, 5, Row.MELEE);
        special(state, 3);
        choose(state, ENEMY_MELEE);
        var treants = instancesOf(state, WANDERING_TREANT);
        assertEquals(2, treants.size(), "the Infused unit and the Young Dryad");
        treants.forEach(treant -> assertEquals(2, state.power(treant)));
    }

    @Test
    void naiadFledglingGivesTheUnitToItsLeftVitalityWhenYourSymbiosisTriggers() {
        for (boolean symbiosis : new boolean[]{true, false}) {
            // p0: 0 (1) melee, 1 fledgling melee, 2 frost, 3, ranged 4 young dryad or (1) | p1: 5 (5) melee, 6
            var given = Given.state().melee(0, unit(800, 1), card(NAIAD_FLEDGLING)).hand(0, card(BITING_FROST), unit(3, 1));
            var state = given.ranged(0, symbiosis ? card(YOUNG_DRYAD) : unit(4, 1)).melee(1, unit(5, 5))
                    .hand(1, unit(6, 1)).build();
            special(state, 2);
            choose(state, ENEMY_MELEE);
            assertEquals(symbiosis ? 1 : 0, state.vitality(0), "Vitality (2), a tick at the end of the turn");
            assertEquals(symbiosis ? 2 : 1, state.power(0));
        }
    }

    @Test
    void naiadFledglingTakesAnAlliesVitalityAsABoost() {
        // p0: 0 fledgling melee, 1 (1) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(NAIAD_FLEDGLING), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setVitality(1, 3);
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(0, state.vitality(1));
        assertEquals(card(NAIAD_FLEDGLING).power() + 3, state.power(0));
    }

    @Test
    void danaMeadbhProviderBoostsHandUnitsOfCategoriesYouDoNotControl() {
        // p0: 0 dana, 1 elf, 2 dwarf, 3 relict, 4, melee 5 elf | p1: 6
        var state = Given.state().hand(0, card(DANA_MEADBH_PROVIDER), scoiatael(901, 1, "Elf"), scoiatael(902, 1, "Dwarf"),
                        scoiatael(903, 1, "Relict"), unit(4, 1)).melee(0, scoiatael(905, 1, "Elf"))
                .hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DOOMED));
        assertEquals(List.of(1, 2, 1, 1), List.of(state.power(1), state.power(2), state.power(3), state.power(4)),
                "only the Dwarf: Elf and Relict are on the board, the last one has no category");
    }

    @Test
    void danaMeadbhProviderEvolvesAfterItsOwnerWinsARound() {
        for (boolean wins : new boolean[]{true, false}) {
            // p0: 0 dana, 1, 2 melee | p1: 3 melee, 4 (passed)
            var state = Given.state().hand(0, card(DANA_MEADBH_PROVIDER), unit(1, 1)).melee(0, unit(2, wins ? 5 : 1))
                    .melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
            apply(state, new Pass());
            assertEquals(wins ? DANA_MEADBH_CARETAKER : DANA_MEADBH_PROVIDER, state.def(0).id(), "wins: " + wins);
        }
    }

    @Test
    void quarixisPlaysConvergenceForEachOtherRelict() {
        // p0: 0 quarixis melee, 1 torque, 2 | p1: 3
        var state = Given.state().melee(0, card(QUARIXIS)).hand(0, card(TORQUE), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(card(QUARIXIS).power(), state.power(0), "two Relicts: no Harmony");
        var offers = options(state);
        assertFalse(offers.isEmpty());
        offers.forEach(id -> assertNotEquals("Relict", card(id).categories().getFirst()));
        int picked = offers.getFirst();
        choose(state, picked);
        choose(state, Row.RANGED.ordinal());
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
        assertTrue(instancesOf(state, picked).stream().anyMatch(id -> state.zoneOf(id).isRow()), "created and played");
    }
}
