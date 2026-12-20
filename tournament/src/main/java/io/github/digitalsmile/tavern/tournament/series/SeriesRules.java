package io.github.digitalsmile.tavern.tournament.series;

import io.github.digitalsmile.tavern.profile.record.Result;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;

import java.util.Optional;
import java.util.function.Function;

/// The rules every player of a Series keeps to (game-flow 7.3): a Character's Bans, and the Match's winner as
/// the Series counts it, whoever plays it (headless, the player's own, or a lobby's).
public final class SeriesRules {

    private SeriesRules() {
    }

    /// `series` with every Ban `side` has left made, each of the deck `choose` picks from what the other entrant
    /// has left. A side's Bans take decks from the other's Lineup only, so the order in which the two sides ban
    /// does not change what they ban.
    public static Series bans(Series series, Side side, Function<Lineup, PredefinedDeck> choose) {
        var next = series;
        while (next.bansLeft(side)) {
            next = next.ban(side, choose.apply(next.remaining(side.other())).id());
        }
        return next;
    }

    /// The winner of a Match `side` ended with `result`: `side` when it won, the other when it lost, nobody on a
    /// draw.
    public static Optional<Side> winner(Result result, Side side) {
        return result.won() ? Optional.of(side) : result.lost() ? Optional.of(side.other()) : Optional.empty();
    }

    /// The winner of a Match whose engine winner is `player` (0 the first Seat, 1 the second, −1 a draw), `first`
    /// in the first Seat.
    ///
    /// @throws IllegalArgumentException when `player` is none of these
    public static Optional<Side> winner(int player, Side first) {
        return switch (player) {
            case -1 -> Optional.empty();
            case 0 -> Optional.of(first);
            case 1 -> Optional.of(first.other());
            default -> throw new IllegalArgumentException("no player " + player);
        };
    }
}
