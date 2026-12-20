package io.github.digitalsmile.tavern.rules.effect;

/// Card abilities that fire on a game event. The ordinal is hashed; append only.
public enum Trigger {
    /// The card was played (for a special card: its effect).
    DEPLOY,
    /// The player activated the unit's Order.
    ORDER,
    /// The unit was destroyed and went to the graveyard (not when banished or Locked).
    DEATHWISH,
    /// The end of the controller's turn ("At the end of your turn, …").
    TURN_END,
    /// The unit's Timer reached 0.
    TIMER,
    /// The card was summoned from a deck, hand or graveyard (not played, so no Deploy).
    SUMMONED,
    /// `Exposed`: damage took the unit's last armor and it is still on the board.
    EXPOSED,
    /// `Deathblow`: the card destroyed a unit (runs through `Effect.Deathblow`, with the victim).
    DEATHBLOW,
    /// `Grace n`: the unit's power reached a threshold (runs through `Effect.GraceReached`).
    GRACE,
    /// "At the start of your turn": a board card of the turn player, before they act.
    TURN_START,
    /// "At the start of the round": any card, wherever it is (the script checks `ctx.zone()`),
    /// before the round's draws.
    ROUND_START,
    /// "At the start of the game": a starting deck card, before the decks are shuffled.
    GAME_START,
    /// "When moved to the top of your deck".
    TOP_OF_DECK,
    /// "At the end of the round": a board card that is not Locked, after the scores are recorded and
    /// before the board is cleared.
    ROUND_END,
    /// "This card starts in your hand", "start on your Ranged row", "move self up in the deck": a
    /// starting deck card, at the start of the game after the decks are shuffled, before the coin
    /// flip and the opening draws.
    START_PLACEMENT
}
