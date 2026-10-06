package io.github.digitalsmile.gwent.app.match.hud;

/// One side's numbers in the HUD.
///
/// @param total     power on the board
/// @param melee     power on the melee row
/// @param ranged    power on the ranged row
/// @param roundWins rounds won
/// @param passed    whether the side has passed this round
/// @param hand      cards in hand
/// @param deck      cards in deck
/// @param graveyard cards in the graveyard
public record SideStatus(int total, int melee, int ranged, int roundWins, boolean passed, int hand, int deck,
                         int graveyard) {
}
