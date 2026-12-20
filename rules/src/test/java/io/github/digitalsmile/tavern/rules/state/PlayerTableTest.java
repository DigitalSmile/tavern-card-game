package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class PlayerTableTest {

    @Test
    void aNewTableHasNoInstancesYetAndTheDefaultOffers() {
        var table = new PlayerTable(3);
        assertArrayEquals(new int[]{-1, -1}, table.leaderInstance);
        assertArrayEquals(new int[]{-1, -1}, table.rightmostPlay);
        assertArrayEquals(new int[]{GameState.DEFAULT_CREATE_OFFERS, GameState.DEFAULT_CREATE_OFFERS},
                table.createOffers);
        assertEquals(6, table.roundScores.length, "three rounds of two players");
    }

    @Test
    void aCopyCopiesEveryListAndSharesTheDefinitions() {
        // given
        var table = seated();
        table.plays[0].add(7);
        // when
        var copy = table.copy();
        copy.plays[0].add(8);
        copy.spiedBy[1].add(2);
        copy.mulliganBlacklist[0].add(5);
        copy.roundWins[1] = 1;
        // then
        assertArrayEquals(new int[]{7}, table.plays[0].toArray());
        assertEquals(0, table.spiedBy[1].size());
        assertEquals(0, table.mulliganBlacklist[0].size());
        assertEquals(0, table.roundWins[1]);
        assertSame(table.leaders[0], copy.leaders[0]);
        assertEquals(1, table.timesPlayed(0, 7));
        assertEquals(List.of(1, 1), List.of(copy.timesPlayed(0, 7), copy.timesPlayed(0, 8)));
    }

    @Test
    void theSpyingListIsHashedAsASetAndThePlaysInOrder() {
        var a = seated();
        a.spiedBy[0].add(1);
        a.spiedBy[0].add(2);
        a.plays[0].add(1);
        a.plays[0].add(2);
        var b = seated();
        b.spiedBy[0].add(2);
        b.spiedBy[0].add(1);
        b.plays[0].add(1);
        b.plays[0].add(2);
        assertEquals(hash(a), hash(b));

        b.plays[0].set(0, 2);
        b.plays[0].set(1, 1);
        assertNotEquals(hash(a), hash(b));

        var scored = a.copy();
        scored.roundScores[5] = 1;
        assertNotEquals(hash(a), hash(scored), "the round scores too");
    }

    private static PlayerTable seated() {
        var table = new PlayerTable(3);
        for (int p = 0; p < GameState.PLAYERS; p++) {
            table.leaders[p] = TestCards.LEADER;
            table.stratagems[p] = TestCards.STRATAGEM;
        }
        return table;
    }

    private static long hash(PlayerTable table) {
        var h = new Fnv1a64();
        table.hash(h);
        return h.value();
    }
}
