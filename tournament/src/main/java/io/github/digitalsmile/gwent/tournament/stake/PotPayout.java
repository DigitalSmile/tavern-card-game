package io.github.digitalsmile.gwent.tournament.stake;

import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.bracket.Knockout;
import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/// A Pot paid out at the end of its Cup (game-flow 4.3, Pot per Cup; ADR 0185).
///
/// "A split by card count: 60% to the winner, 30% to the runner-up, the rest to third place. The winner's and
/// third place's counts are rounded and the runner-up takes the remainder; third place gets at least one card
/// from a Pot of four or more." The winner picks first, then the runner-up, and third place takes what is left.
/// The places go to the entrants that paid in, in the Cup's order: one that paid nothing cannot win the Pot, so
/// the next one takes its place. With fewer than three takers the last one takes what is left.
public final class PotPayout {

    private PotPayout() {
    }

    /// The cards the winner, the runner-up and third place take of a Pot of `cards`.
    public static int[] shares(int cards, Payout payout) {
        if (payout == Payout.WINNER_TAKES_ALL) {
            return new int[]{cards, 0, 0};
        }
        int winner = (int) Math.round(cards * 0.6);
        int third = Math.max((int) Math.round(cards * 0.1), cards >= 4 ? 1 : 0);
        return new int[]{winner, cards - winner - third, third};
    }

    /// The cards of `pot` moving to the first three of `order` that paid in, each picking in turn by its
    /// `preference` (the cards it wants most first).
    ///
    /// @param order      the Cup's entrants by where they finished, the winner first
    /// @param preference how each entrant ranks cards, by its id
    public static List<Transfer> pay(Pot pot, Payout payout, List<String> order,
                                     Function<String, Comparator<Integer>> preference) {
        var takers = order.stream().filter(pot::eligible).limit(3).toList();
        var left = new ArrayList<>(pot.cards());
        var shares = shares(left.size(), payout);
        var transfers = new ArrayList<Transfer>();
        for (int place = 0; place < takers.size(); place++) {
            var taker = takers.get(place);
            left.sort(preference.apply(taker));
            // the last taker takes what is left: third place its share, or the runner-up a missing third's
            int count = place == takers.size() - 1 ? left.size() : Math.min(shares[place], left.size());
            for (int i = 0; i < count; i++) {
                transfers.add(new Transfer(left.removeFirst(), Transfer.POT, taker));
            }
        }
        return List.copyOf(transfers);
    }

    /// The order the places of a Pot go in once the Cup of `bracket` is over: its standings, but in a knockout
    /// third place is "the losing semi-finalist with the higher Cup Score" (its points over its Series), the
    /// higher seed on a tie.
    public static List<String> order(Bracket bracket) {
        var standings = new ArrayList<>(bracket.standings());
        if (bracket instanceof Knockout) {
            var semis = standings.stream().filter(entrant -> bracket.placing(entrant) == Placing.SEMIFINALIST)
                    .sorted(Comparator.comparingInt((Entrant entrant) -> -cupScore(bracket, entrant))
                            .thenComparingInt(standings::indexOf))
                    .toList();
            standings.removeAll(semis);
            standings.addAll(Math.min(2, standings.size()), semis);
        }
        return standings.stream().map(Entrant::id).toList();
    }

    /// `entrant`'s Cup Score: its points over the Series it played in `bracket`.
    static int cupScore(Bracket bracket, Entrant entrant) {
        return bracket.played().stream().filter(done -> done.fixture().has(entrant))
                .mapToInt(done -> done.outcome().points(done.fixture().a().equals(entrant) ? Side.A : Side.B)).sum();
    }

    /// What each entrant took of `transfers`, by its id.
    public static Map<String, List<Integer>> taken(List<Transfer> transfers) {
        var taken = new LinkedHashMap<String, List<Integer>>();
        transfers.forEach(transfer -> taken.computeIfAbsent(transfer.to(), _ -> new ArrayList<>()).add(transfer.card()));
        return taken;
    }
}
