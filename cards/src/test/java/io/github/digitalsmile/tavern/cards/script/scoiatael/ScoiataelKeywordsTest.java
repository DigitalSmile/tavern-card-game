package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WOLF_PACK;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_DEFENDER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.PAVKO_GALE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCursedToadCards.NAIAD_FLEDGLING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCursedToadCards.NAIAD_PONDKEEPER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelLeaderCards.NATURES_GIFT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_VANGUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// Symbiosis and Harmony through the cards that carry them (Young Dryad, Nature's Gift, Pavko Gale).
/// Ids: player 0's cards in the order added, then player 1's; created cards follow.
@Tag("data")
class ScoiataelKeywordsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    private static List<Integer> treants(GameState state) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == WANDERING_TREANT).boxed().toList();
    }

    @Test
    void everySymbiosisSpawnsATreantWithPowerEqualToTheSymbiosesControlled() {
        // p0: 0 dryad, 1 dryad melee, 2 frost, 3 | p1: 4 (5) melee, 5; leader of p0 with Symbiosis
        var state = Given.state().leader(0, card(NATURES_GIFT)).melee(0, card(YOUNG_DRYAD), card(YOUNG_DRYAD))
                .hand(0, card(BITING_FROST), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 2);
        choose(state, ENEMY_MELEE);
        var treants = treants(state);
        assertEquals(3, treants.size(), "two Dryads and the leader ability");
        treants.forEach(treant -> assertEquals(3, state.power(treant)));
    }

    @Test
    void aLockedSymbiosisCountsButDoesNotReact() {
        // p0: 0 dryad Locked, 1 dryad melee, 2 frost, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(YOUNG_DRYAD), card(YOUNG_DRYAD)).hand(0, card(BITING_FROST), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.addStatus(0, Status.LOCK);
        special(state, 2);
        choose(state, ENEMY_MELEE);
        var treants = treants(state);
        assertEquals(1, treants.size());
        assertEquals(2, state.power(treants.getFirst()));
    }

    @Test
    void theOpponentsNatureCardsSpawnNothing() {
        // p0: 0 dryad melee, 1 | p1: 2 frost, 3, 4 (5) melee
        var state = Given.state().turnOf(1).melee(0, card(YOUNG_DRYAD)).hand(0, unit(1, 1))
                .hand(1, card(BITING_FROST), unit(3, 1)).melee(1, unit(4, 5)).build();
        special(state, 2);
        choose(state, new RowRef(0, Row.MELEE).code());
        assertEquals(List.of(), treants(state));
    }

    @Test
    void harmonyBoostsForAUniqueNonNeutralPrimaryCategory() {
        // p0: 0 pavko ranged, 1 guard, 2 defender, 3 vanguard, 4 wolf pack, 5, 6 | p1: 7
        var state = Given.state().ranged(0, card(PAVKO_GALE))
                .hand(0, card(MAHAKAM_GUARD), card(MAHAKAM_DEFENDER), card(VRIHEDD_VANGUARD), card(WOLF_PACK), unit(5, 1),
                        unit(6, 1))
                .hand(1, unit(7, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(7, state.power(0), "the first Dwarf");
        apply(state, new Pass());
        play(state, 2, Row.MELEE);
        assertEquals(7, state.power(0), "a second Dwarf");
        play(state, 3, Row.MELEE);
        assertEquals(8, state.power(0), "the first Elf");
        play(state, 4, Row.MELEE);
        assertEquals(8, state.power(0), "a Beast, but Neutral");
        play(state, 5, Row.MELEE);
        assertEquals(8, state.power(0), "no category");
    }

    @Test
    void thePrimaryCategoriesAreThoseOfTheScoiataelUnits() {
        var primaries = DATA.pool().entries().filter(entry -> !entry.token()).map(PoolEntry::def)
                .filter(def -> def.faction() == Faction.SCOIATAEL && def.type() == CardType.UNIT)
                .map(def -> def.categories().getFirst()).collect(Collectors.toSet());
        assertEquals(primaries, Set.copyOf(ScoiataelKeywords.PRIMARY_CATEGORIES));
    }

    @Test
    void theNaiadsNameSymbiosisWithoutHavingIt() {
        // p0: 0 fledgling melee, 1 pondkeeper melee, 2 dryad melee
        var state = Given.state().melee(0, card(NAIAD_FLEDGLING), card(NAIAD_PONDKEEPER), card(YOUNG_DRYAD)).build();
        assertEquals(List.of(false, false, true), IntStream.range(0, 3)
                .mapToObj(id -> ScoiataelKeywords.hasSymbiosis(state, id)).toList());
    }
}
