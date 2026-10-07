package io.github.digitalsmile.gwent.app.premium;

import io.github.digitalsmile.gwent.render.quality.Tier;
import io.github.digitalsmile.gwent.render.video.VideoWish;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumVideosTest {

    private final List<FakeDecoder> made = new ArrayList<>();
    /// The cards whose inspect stream was asked for.
    private final List<Integer> inspected = new ArrayList<>();

    private PremiumVideos videos(int cap, Tier tier, PremiumPolicy policy) {
        var pool = new StreamPool(() -> {
            var decoder = new FakeDecoder();
            made.add(decoder);
            return decoder;
        }, Pictures::image, cap);
        return new PremiumVideos(key -> VideoKey.cardId(key) == 99 ? Optional.empty()
                : Optional.of(Path.of(VideoKey.cardId(key) + ".webm")), true, pool,
                new InspectVideo(cardId -> {
                    inspected.add(cardId);
                    return Optional.empty();
                }, () -> {
                    throw new AssertionError("no inspect stream, no player");
                }, Runnable::run), tier, policy);
    }

    /// The streams the decoders were told to play and are playing.
    private Set<String> playing() {
        var out = new TreeSet<String>();
        made.stream().filter(decoder -> !decoder.paused && !decoder.opened.isEmpty())
                .forEach(decoder -> out.add(decoder.opened.getLast().toString()));
        return out;
    }

    @Test
    void aCardShownWholeAsksForItsStreamWhateverThePolicy() {
        for (var policy : PremiumPolicy.values()) {
            inspected.clear();
            videos(4, Tier.HIGH, policy).inspect(7, () -> {
            });
            assertEquals(List.of(7), inspected, policy.word());
        }
    }

    @Test
    void offPlaysNothing() {
        var videos = videos(4, Tier.HIGH, PremiumPolicy.OFF);
        assertEquals(Map.of(), videos.pictures(List.of(wish(1, true, 2)), 4, 0));
        assertEquals(Set.of(), playing());
    }

    @Test
    void allPlaysTheNearestUpToTheSlotsAndKeepsThosePlaying() {
        var videos = videos(4, Tier.HIGH, PremiumPolicy.ALL);
        var wishes = List.of(wish(1, false, 9), wish(2, false, 3), wish(3, false, 5));
        videos.pictures(wishes, 2, 0);
        assertEquals(Set.of("2.webm", "3.webm"), playing());

        var moved = List.of(wish(1, false, 4.9f), wish(2, false, 3), wish(3, false, 5));
        videos.pictures(moved, 2, 0.1);
        assertEquals(Set.of("2.webm", "3.webm"), playing(), "a card moving nearer takes no place from one playing");
    }

    @Test
    void focusedPlaysAHoveredCardOnlyWhileItIsHovered() {
        var videos = videos(4, Tier.HIGH, PremiumPolicy.FOCUSED);
        videos.pictures(List.of(wish(1, true, 9), wish(2, false, 3)), 4, 10);
        assertEquals(Set.of("1.webm"), playing());
        videos.pictures(List.of(wish(1, false, 9), wish(2, false, 3)), 4, 10.05);
        assertEquals(Set.of(), playing(), "the pointer left: it stops at once");
    }

    @Test
    void focusedPlaysACardAnEffectPlayedOnForAWhile() {
        var videos = videos(4, Tier.HIGH, PremiumPolicy.FOCUSED);
        videos.pictures(List.of(effect(1, 9), wish(2, false, 3)), 4, 10);
        assertEquals(Set.of("1.webm"), playing());
        videos.pictures(List.of(wish(1, false, 9), wish(2, false, 3)), 4, 10 + PremiumVideos.LINGER - 0.1);
        assertEquals(Set.of("1.webm"), playing(), "still lingering");
        videos.pictures(List.of(wish(1, false, 9), wish(2, false, 3)), 4, 10 + PremiumVideos.LINGER + 0.1);
        assertEquals(Set.of(), playing());
    }

    @Test
    void focusedCardsGoFirstAndCardsWithoutAStreamAreLeftOut() {
        var videos = videos(4, Tier.HIGH, PremiumPolicy.ALL);
        videos.pictures(List.of(wish(99, true, 1), wish(1, false, 2), wish(2, true, 9)), 2, 0);
        assertEquals(Set.of("1.webm", "2.webm"), playing(), "99 has no stream and takes no slot; 2 is focused");
    }

    @Test
    void lowHoldsAllBackToFocusedAndTheMenuCanChangeThePolicy() {
        var videos = videos(4, Tier.LOW, PremiumPolicy.ALL);
        assertEquals(PremiumPolicy.FOCUSED, videos.policy());
        videos.policy(PremiumPolicy.OFF);
        assertEquals(PremiumPolicy.OFF, videos.policy());
        assertTrue(videos.baked());
        assertTrue(videos.has(5));
        assertFalse(videos.has(99), "99 has no stream");
    }

    private static VideoWish wish(int cardId, boolean hovered, float distance) {
        return new VideoWish(VideoKey.board(cardId), hovered, false, distance);
    }

    private static VideoWish effect(int cardId, float distance) {
        return new VideoWish(VideoKey.board(cardId), false, true, distance);
    }
}
