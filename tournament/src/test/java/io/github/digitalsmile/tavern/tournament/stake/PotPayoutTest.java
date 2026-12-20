package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// A Pot paid out at its Cup's end (game-flow 4.3, ADR 0185).
class PotPayoutTest {

    @Test
    void theSplitIsGameFlowsExamples() {
        assertArrayEquals(new int[]{4, 1, 1}, PotPayout.shares(6, Payout.SPLIT));
        assertArrayEquals(new int[]{5, 2, 1}, PotPayout.shares(8, Payout.SPLIT));
        assertArrayEquals(new int[]{10, 4, 2}, PotPayout.shares(16, Payout.SPLIT));
        assertArrayEquals(new int[]{2, 1, 1}, PotPayout.shares(4, Payout.SPLIT), "third gets one from four");
        assertArrayEquals(new int[]{2, 1, 0}, PotPayout.shares(3, Payout.SPLIT));
        assertArrayEquals(new int[]{1, 0, 0}, PotPayout.shares(1, Payout.SPLIT));
        assertArrayEquals(new int[]{0, 0, 0}, PotPayout.shares(0, Payout.SPLIT));
        assertArrayEquals(new int[]{8, 0, 0}, PotPayout.shares(8, Payout.WINNER_TAKES_ALL));
    }

    @Test
    void theWinnerPicksFirstThenTheRunnerUpAndOnlyThoseWhoPaidTakeAPlace() {
        // eight cards, 1 to 8; "late" paid nothing and finished second
        var pot = Pot.EMPTY.with("a", Stake.of(1)).with("b", Stake.tradeUp(2, 3)).with("c", Stake.of(4))
                .with("d", Stake.of(5)).with("e", Stake.tradeUp(6, 7)).with("f", Stake.of(8));
        var order = List.of("a", "late", "b", "c", "d", "e", "f");
        // everyone wants the higher ids, but "b" wants the lower ones
        var transfers = PotPayout.pay(pot, Payout.SPLIT, order, entrant -> entrant.equals("b")
                ? Comparator.<Integer>naturalOrder() : Comparator.<Integer>reverseOrder());
        var taken = PotPayout.taken(transfers);
        assertEquals(Map.of("a", List.of(8, 7, 6, 5, 4), "b", List.of(1, 2), "c", List.of(3)), taken);
        assertEquals(8, transfers.size());
        transfers.forEach(transfer -> assertEquals(Transfer.POT, transfer.from()));
        var all = PotPayout.taken(PotPayout.pay(pot, Payout.WINNER_TAKES_ALL, order, _ -> Comparator.naturalOrder()));
        assertEquals(Map.of("a", List.of(1, 2, 3, 4, 5, 6, 7, 8)), all);
        var two = PotPayout.taken(PotPayout.pay(Pot.EMPTY.with("x", Stake.of(1)).with("y", Stake.of(2))
                .with("z", Stake.of(3)).with("w", Stake.of(4)), Payout.SPLIT, List.of("x", "y"), _ -> Comparator.naturalOrder()));
        assertEquals(Map.of("x", List.of(1, 2), "y", List.of(3, 4)), two, "two takers: the runner-up takes the rest");
    }

    @Test
    void thirdPlaceIsTheLosingSemiFinalistWithTheHigherCupScore() {
        var roster = Roster.standard();
        var rules = new CupRules(4, new FieldRule.HandPicked(List.of(roster.find("velerad").orElseThrow(),
                roster.find("zyvik").orElseThrow(), roster.find("dodger").orElseThrow())), BracketKind.KNOCKOUT,
                SeriesFormat.BO1);
        var cup = Cup.create(rules, roster, Calibration.standard(), 3);
        // the higher seed wins every Series; the second semi-final's loser scores more
        var first = cup.bracket().pending().get(0);
        var second = cup.bracket().pending().get(1);
        cup = cup.record(first, new SeriesOutcome(Side.A, 1, 0, 150, 10));
        cup = cup.record(second, new SeriesOutcome(Side.A, 1, 0, 150, 90));
        cup = cup.record(cup.bracket().pending().getFirst(), new SeriesOutcome(Side.A, 1, 0, 150, 20));
        var order = PotPayout.order(cup.bracket());
        assertEquals(first.a().id(), order.get(0));
        assertEquals(second.a().id(), order.get(1));
        assertEquals(second.b().id(), order.get(2), "90 points against 10");
        assertEquals(first.b().id(), order.get(3));
    }
}
