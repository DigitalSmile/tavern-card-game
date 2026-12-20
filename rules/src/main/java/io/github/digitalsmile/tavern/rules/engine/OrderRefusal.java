package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.state.GameState;

/// Why a board card's order cannot be used now (ADR 0176): the engine asks for every card on the board
/// each time it lists the legal actions, so the reason is a constant and its message is only written
/// when an action is refused.
enum OrderRefusal {
    /// It can be used.
    NONE,
    NO_INSTANCE,
    NOT_ON_BOARD,
    NO_ORDER,
    LOCKED,
    NO_CHARGES,
    COOLDOWN,
    PLACED_THIS_TURN,
    UNAVAILABLE;

    /// The message of an [IllegalActionException] for the order of `id`, used by `player` in `state`.
    String message(GameState state, int player, int id) {
        return switch (this) {
            case NONE -> throw new IllegalStateException("the order of card " + id + " can be used");
            case NO_INSTANCE -> "no card instance " + id;
            case NOT_ON_BOARD -> "card " + id + " is not on the board of player " + player;
            case NO_ORDER -> "card " + id + " has no order";
            case LOCKED -> "card " + id + " is locked";
            case NO_CHARGES -> "card " + id + " has no charges left";
            case COOLDOWN -> "card " + id + " is on cooldown for " + state.cooldown(id) + " more turn(s)";
            case PLACED_THIS_TURN -> "card " + id + " was placed this turn and has no Zeal";
            case UNAVAILABLE -> "the order of card " + id + " is not available on its row";
        };
    }
}
