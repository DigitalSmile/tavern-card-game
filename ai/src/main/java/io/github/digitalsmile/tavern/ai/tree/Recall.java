package io.github.digitalsmile.tavern.ai.tree;

/// What a search keeps between the decisions of a match (game-flow 2.2: "the search ponders during
/// the opponent's turn and animations", ADR 0106).
public enum Recall {
    /// Every decision starts a new tree: batches, tests and the calibration, where a Budget's
    /// iterations are all a decision gets.
    NONE,
    /// The tree follows the match: after each action the root steps down to what was played, so a
    /// decision starts from what the last one saw of it.
    TREE,
    /// The tree follows the match, and grows while others are to act: the game's Characters.
    PONDER
}
