package io.github.digitalsmile.tavern.faces.premium;

import java.util.Objects;
import java.util.Optional;

/// A card's baked premium loop (ADR 0016, ADR 0025): the board stream, the inspect stream, and
/// whether its static art is a placeholder card back, so its still has to come from the video.
///
/// @param cardId         the card
/// @param board          VP9 at board size, silent; what the table plays
/// @param inspect        AV1 with sound; what the inspect view plays
/// @param placeholderArt whether the dump's art for it is a faction card back
public record PremiumCard(int cardId, Optional<PremiumStream> board, Optional<PremiumStream> inspect,
                          boolean placeholderArt) {

    public PremiumCard {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(inspect, "inspect");
    }
}
