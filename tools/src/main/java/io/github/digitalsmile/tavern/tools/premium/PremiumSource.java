package io.github.digitalsmile.tavern.tools.premium;

import java.nio.file.Path;
import java.util.Optional;

/// One premium card as the grabber stored it.
///
/// @param cardId card id; names the baked streams
/// @param artId  art id of the static picture
/// @param video  the grabbed premium MP4 (H.264 + AAC)
/// @param art    the largest static picture, when it was grabbed
public record PremiumSource(int cardId, int artId, Path video, Optional<Path> art) {
}
