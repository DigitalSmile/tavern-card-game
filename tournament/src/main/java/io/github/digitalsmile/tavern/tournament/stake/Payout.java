package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.json.Words;

/// How a Cup's Pot is paid out (game-flow 4.3, the `payout` setting).
public enum Payout {
    /// 60% of the cards to the winner, 30% to the runner-up, the rest to third place (the default).
    SPLIT,
    /// Every card to the winner.
    WINNER_TAKES_ALL;

    /// The Run file's word: `split`, `winner-takes-all`.
    public String word() {
        return Words.of(this);
    }

    /// The payout of `word`.
    ///
    /// @throws IllegalArgumentException for another word
    public static Payout parse(String word) {
        return Words.find(Payout.class, word)
                .orElseThrow(() -> new IllegalArgumentException("no payout '" + word + "'"));
    }
}
