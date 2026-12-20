package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DealerTest {

    private static final List<CardDef> POOL = List.of(unit(1, 1), unit(2, 2), unit(3, 3), unit(3, 3));

    private static List<Integer> ids(List<CardDef> cards) {
        return cards.stream().map(CardDef::id).sorted(Comparator.naturalOrder()).toList();
    }

    @Test
    void aPoolIsDealtWithoutReplacementWhileItLasts() {
        var dealer = new Dealer(List.of(POOL), List.of(), 0);
        assertEquals(List.of(1, 2, 3, 3), ids(dealer.deal(4, Pcg32.seeded(1))));
        var six = dealer.deal(6, Pcg32.seeded(1));
        assertEquals(6, six.size());
        assertTrue(ids(six).containsAll(List.of(1, 2, 3)), "then from all of it again");
    }

    @Test
    void theExtraPoolTakesItsShare() {
        var extra = List.of(unit(9, 9));
        assertEquals(List.of(9, 9, 9), ids(new Dealer(List.of(POOL), extra, 1).deal(3, Pcg32.seeded(1))));
        var withoutExtra = ids(new Dealer(List.of(POOL), List.of(), 1).deal(4, Pcg32.seeded(3)));
        assertEquals(List.of(1, 2, 3, 3), withoutExtra, "no extra pool, no share");
    }

    @Test
    void equallyLikelyDecksAreAllDealtFrom() {
        var dealer = new Dealer(List.of(List.of(unit(1, 1)), List.of(unit(2, 2))), List.of(), 0);
        var first = dealer.deal(1, Pcg32.seeded(1)).getFirst().id();
        boolean other = false;
        for (long seed = 2; seed < 40 && !other; seed++) {
            other = dealer.deal(1, Pcg32.seeded(seed)).getFirst().id() != first;
        }
        assertTrue(other);
        assertEquals(dealer.deal(3, Pcg32.seeded(7)), dealer.deal(3, Pcg32.seeded(7)), "a seed deals the same");
        assertNotEquals(Dealer.EXACT, dealer);
    }

    @Test
    void anExactDealerDealsNothingItself() {
        assertTrue(Dealer.EXACT.exact());
        assertThrows(IllegalStateException.class, () -> Dealer.EXACT.deal(1, Pcg32.seeded(1)));
    }
}
