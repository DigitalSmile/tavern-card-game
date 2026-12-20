package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.tools.common.GrabberIndex;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

/// What the grabber's `index.json` says of the premium videos (ADR 0146): the cards it grabbed, and
/// those of them the card database has a premium video for.
///
/// @param cards  every card of the index
/// @param videos the cards whose premium video was grabbed
public record PremiumIndex(Set<Integer> cards, Set<Integer> videos) {

    public PremiumIndex {
        cards = Set.copyOf(cards);
        videos = Set.copyOf(videos);
        if (!cards.containsAll(videos)) {
            throw new IllegalArgumentException("a video of a card the index does not hold");
        }
    }

    /// The index of the grabber's output `dump`.
    ///
    /// @throws NoSuchFileException without an index
    public static PremiumIndex read(Path dump) throws IOException {
        return parse(GrabberIndex.read(dump));
    }

    /// The index `index`, a parsed `index.json`.
    public static PremiumIndex parse(JsonObject index) {
        var cards = new TreeSet<Integer>();
        var videos = new TreeSet<Integer>();
        index.object("cards").members().forEach((id, value) -> {
            int cardId = Integer.parseInt(id);
            cards.add(cardId);
            if (GrabberIndex.premiumVideo(value.asObject()).isPresent()) {
                videos.add(cardId);
            }
        });
        return new PremiumIndex(cards, videos);
    }
}
