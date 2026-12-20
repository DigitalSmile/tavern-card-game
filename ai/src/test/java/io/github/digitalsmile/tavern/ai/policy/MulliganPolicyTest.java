package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MulliganPolicyTest {

    private final MulliganPolicy policy = MulliganPolicy.DEFAULT;

    private static CardDef card(int id, int provision) {
        return TestCards.unit(id, 4, Faction.NORTHERN_REALMS, CardColor.BRONZE, provision);
    }

    private static List<Integer> hand(GameState state) {
        return Arrays.stream(state.cards(0, Zone.HAND)).boxed().toList();
    }

    @Test
    void replacesTheWeakestCardWhenTheDeckIsBetter() {
        // given: hand 4, 10, 9 (ids 0-2); the deck averages provision 8
        var state = Given.state().mulliganOf(0, 3).hand(0, card(1, 4), card(2, 10), card(3, 9))
                .deck(0, card(4, 8), card(5, 8), card(6, 8)).build();
        // then
        assertEquals(OptionalInt.of(0), policy.pick(state, 0, hand(state)));
    }

    @Test
    void keepsAGoodHand() {
        var state = Given.state().mulliganOf(0, 3).hand(0, card(1, 9), card(2, 10))
                .deck(0, card(4, 8), card(5, 8)).build();
        assertEquals(OptionalInt.empty(), policy.pick(state, 0, hand(state)));
    }

    @Test
    void aSecondCopyInHandIsWorthLess() {
        // given: two copies of an 8 and a deck of 8s
        var copies = Given.state().mulliganOf(0, 3).hand(0, card(1, 8), card(1, 8), card(2, 12))
                .deck(0, card(4, 8), card(5, 8)).build();
        var single = Given.state().mulliganOf(0, 3).hand(0, card(1, 8), card(2, 12))
                .deck(0, card(4, 8), card(5, 8)).build();
        // then
        assertEquals(OptionalInt.of(0), policy.pick(copies, 0, hand(copies)));
        assertEquals(OptionalInt.empty(), policy.pick(single, 0, hand(single)));
    }

    @Test
    void blacklistedCardsAreNoReplacement() {
        var state = Given.state().mulliganOf(0, 3).hand(0, card(1, 6))
                .deck(0, card(4, 12), card(5, 5)).build();
        assertEquals(12 + 1 + 5 + 1, 2 * policy.replacementValue(state, 0));
        state.blacklistForMulligan(0, 4);
        assertEquals(5 + 1, policy.replacementValue(state, 0));
        assertEquals(OptionalInt.empty(), policy.pick(state, 0, hand(state)));
    }

    @Test
    void onlyAllowedCardsAndOnlyWithMulligansLeft() {
        var state = Given.state().mulliganOf(0, 3).hand(0, card(1, 4), card(2, 5))
                .deck(0, card(4, 10)).build();
        assertEquals(OptionalInt.of(1), policy.pick(state, 0, List.of(1)));
        assertEquals(OptionalInt.empty(), policy.pick(state, 0, List.of()));
        state.setMulligansLeft(0, 0);
        assertEquals(OptionalInt.empty(), policy.pick(state, 0, hand(state)));
    }
}
