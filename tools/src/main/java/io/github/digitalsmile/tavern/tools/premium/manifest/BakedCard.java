package io.github.digitalsmile.tavern.tools.premium.manifest;

import io.github.digitalsmile.tavern.tools.premium.align.Alignment;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/// What the baker made of one premium card.
///
/// @param sourceDuration duration of the grabbed MP4
/// @param streams        the baked streams, in profile order; empty when the bake failed
/// @param alignment      where the video lies on the static art, when the art exists and alignment ran
/// @param placeholderArt the grabbed static art is a faction card back (no art on the card database), so
///                       there is no alignment and the game takes the card's still from the video
/// @param error          why the card is not (completely) baked
public record BakedCard(int cardId, int artId, Optional<Duration> sourceDuration, List<BakedStream> streams,
                        Optional<Alignment> alignment, boolean placeholderArt, Optional<String> error) {

    public BakedCard {
        streams = List.copyOf(streams);
    }

    public boolean ok() {
        return error.isEmpty();
    }
}
