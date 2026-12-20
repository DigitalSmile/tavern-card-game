package io.github.digitalsmile.tavern.ai.sampling;

import io.github.digitalsmile.tavern.ai.belief.Archetype;
import io.github.digitalsmile.tavern.ai.belief.Belief;
import io.github.digitalsmile.tavern.ai.belief.Knowledge;
import io.github.digitalsmile.tavern.ai.belief.Source;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeterminizerTest {

    /// Player 0: hand 0-1, deck 2-6, melee 7. Player 1: hand 8-9, deck 10-15, melee 16.
    private static GameState state() {
        return Given.state()
                .hand(0, unit(1, 1), unit(2, 2))
                .deck(0, unit(3, 3), unit(4, 4), unit(5, 5), unit(6, 6), unit(7, 7))
                .melee(0, unit(8, 8))
                .hand(1, unit(11, 1), unit(12, 2))
                .deck(1, unit(13, 3), unit(14, 4), unit(15, 5), unit(16, 6), unit(17, 7), unit(18, 8))
                .melee(1, unit(19, 9))
                .build();
    }

    private static Set<Integer> set(int[] ids) {
        return new HashSet<>(Arrays.stream(ids).boxed().toList());
    }

    private static Set<Integer> union(GameState state, int side) {
        var all = set(state.cards(side, Zone.HAND));
        all.addAll(set(state.cards(side, Zone.DECK)));
        return all;
    }

    @Test
    void keepsWhatThePlayerKnowsAndReshufflesTheRest() {
        // given
        var real = state();
        long before = real.hash();
        // when
        var sample = Determinizer.sample(real, 0, Pcg32.seeded(5));
        // then: public zones and the own hand stay
        assertArrayEquals(real.cards(0, Zone.MELEE), sample.cards(0, Zone.MELEE));
        assertArrayEquals(real.cards(1, Zone.MELEE), sample.cards(1, Zone.MELEE));
        assertArrayEquals(real.cards(0, Zone.HAND), sample.cards(0, Zone.HAND));
        // and the own deck and the opponent's cards keep their contents and sizes
        assertEquals(set(real.cards(0, Zone.DECK)), set(sample.cards(0, Zone.DECK)));
        assertEquals(2, sample.zoneSize(1, Zone.HAND));
        assertEquals(6, sample.zoneSize(1, Zone.DECK));
        assertEquals(union(real, 1), union(sample, 1));
        // and the match PRNG is a different one; the real state is untouched
        assertNotEquals(real.rng().state(), sample.rng().state());
        assertEquals(before, real.hash());
    }

    @Test
    void theSampleDoesNotDependOnHiddenInformation() {
        // given: the same position, but the opponent holds other cards and both decks are in another order
        var a = state();
        var b = state();
        b.moveCard(8, 1, Zone.DECK, 0);
        b.moveCard(15, 1, Zone.HAND);
        b.moveCard(2, 0, Zone.DECK);
        b.moveCard(11, 1, Zone.DECK, 2);
        // when
        var sampleA = Determinizer.sample(a, 0, Pcg32.seeded(9));
        var sampleB = Determinizer.sample(b, 0, Pcg32.seeded(9));
        // then
        assertEquals(sampleA.hash(), sampleB.hash());
    }

    @Test
    void differentSamplingSeedsDealDifferentHands() {
        var real = state();
        long distinct = IntStream.range(0, 20)
                .mapToObj(seed -> set(Determinizer.sample(real, 0, Pcg32.seeded(seed)).cards(1, Zone.HAND)))
                .distinct().count();
        assertTrue(distinct > 5, "only " + distinct + " different opponent hands");
    }

    @Test
    void aBeliefDealsItsOwnCardsIntoTheHiddenPlaces() {
        // given: a belief of eight cards of power 20 to 27, none of them the real ones
        var real = state();
        var pool = IntStream.range(0, 8).mapToObj(i -> unit(60 + i, 20 + i)).toList();
        var dealer = new Belief(Source.FACTION, Knowledge.of(Map.of(Faction.NORTHERN_REALMS,
                List.of(new Archetype(Faction.NORTHERN_REALMS, 1, pool)))), Optional.empty(), true, Set.of())
                .prepare(real, 0);
        // when
        var sample = Determinizer.sample(real, 0, Pcg32.seeded(5), dealer);
        // then: the opponent's hand and deck are the belief's cards at their own power
        var dealt = new HashSet<Integer>();
        for (int id : union(sample, 1)) {
            dealt.add(sample.def(id).id());
            assertEquals(sample.def(id).power(), sample.power(id));
        }
        assertEquals(IntStream.range(60, 68).boxed().collect(Collectors.toSet()), dealt);
        assertEquals(2, sample.zoneSize(1, Zone.HAND));
        assertEquals(6, sample.zoneSize(1, Zone.DECK));
        // and the public zones and the own cards are the real ones
        assertEquals(19, sample.def(16).id());
        assertEquals(set(real.cards(0, Zone.DECK)), set(sample.cards(0, Zone.DECK)));
        assertEquals(1, sample.def(0).id());
        // and the sample depends on what player 0 may know alone
        var other = state();
        other.setDef(9, unit(77, 7));
        assertEquals(sample.hash(), Determinizer.sample(other, 0, Pcg32.seeded(5), dealer).hash());
    }

    @Test
    void permuteKeepsTheZone() {
        var state = state();
        Determinizer.permute(state, 1, Zone.DECK, Pcg32.seeded(1));
        assertEquals(Set.of(10, 11, 12, 13, 14, 15), set(state.cards(1, Zone.DECK)));
    }

    /// A bronze Ambush artifact with the Trap category.
    private static CardDef trap(int id) {
        return new CardDef(id, Faction.SCOIATAEL, CardType.ARTIFACT, CardColor.BRONZE, Rarity.COMMON, 0, 0, 5,
                List.of("Trap"), Set.of(Determinizer.AMBUSH), 0, false, true);
    }

    @Test
    void theOpponentsFaceDownCardsTradeIdentitiesWithTheirHiddenTraps() {
        // given: p0 hand 0, own face-down trap 1 | p1 hand 2-3 (a trap), deck 4-5 (a trap), face-down trap 6
        var real = Given.state().hand(0, unit(1, 1)).melee(0, trap(901))
                .hand(1, unit(11, 1), trap(902)).deck(1, unit(13, 3), trap(903)).melee(1, trap(904)).build();
        real.setFaceDown(1, true);
        real.setFaceDown(6, true);
        // when
        var seen = new HashSet<Integer>();
        for (int seed = 0; seed < 64; seed++) {
            var sample = Determinizer.sample(real, 0, Pcg32.seeded(seed));
            seen.add(sample.def(6).id());
            // then: the own face-down card stays what it is, the opponent's are traps
            assertEquals(901, sample.def(1).id());
            assertTrue(sample.faceDown(6));
            var traps = IntStream.of(3, 5, 6).map(id -> sample.def(id).id()).sorted().boxed().toList();
            assertEquals(List.of(902, 903, 904), traps, "the traps trade places, nothing else");
        }
        assertEquals(Set.of(902, 903, 904), seen, "any of the opponent's traps may lie there");
        assertEquals(904, real.def(6).id(), "the real state is untouched");
    }

    @Test
    void withoutHiddenTrapsAFaceDownCardTakesOneTheBeliefHolds() {
        // given: p1's only trap lies face down; the belief's decks hold two other traps
        var real = Given.state().hand(0, unit(1, 1)).hand(1, unit(11, 1)).melee(1, trap(904)).build();
        real.setFaceDown(2, true);
        var believed = List.of(trap(905), trap(906));
        // when
        var seen = new HashSet<Integer>();
        for (int seed = 0; seed < 32; seed++) {
            var sample = real.copy();
            Determinizer.shuffleFaceDown(sample, 1, Pcg32.seeded(seed), believed);
            seen.add(sample.def(2).id());
        }
        // then
        assertEquals(Set.of(905, 906), seen);
    }
}
