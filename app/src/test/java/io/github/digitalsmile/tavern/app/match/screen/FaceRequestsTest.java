package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The faces the match screen asks for: each once while its card is shown, let go when the card goes, and the
/// portrait of the card shown whole asked once for its card and numbers.
class FaceRequestsTest {

    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());
    private static final CardDetails.Stats STATS = new CardDetails.Stats(true, 5, 4, 0, 6, false);
    private static final Image FACE = Image.of(PixelBuffer.allocate(new PhysicalSize(2, 2),
            PixelFormat.BGRA32_PREMULTIPLIED));

    /// A portrait asked for: whose, and where it goes once made.
    private record Asked(int cardId, Consumer<Optional<Image>> onUi) {
    }

    /// Faces that keep what was asked for until the test hands them over.
    private static final class Faces implements CardFaces {
        final List<Asked> asked = new ArrayList<>();

        @Override
        public Optional<FaceImage> take(long key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(Collection<Long> keys) {
        }

        @Override
        public boolean hasArtwork() {
            return true;
        }

        @Override
        public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            asked.add(new Asked(cardId, onUi));
        }

        List<Integer> cardIds() {
            return asked.stream().map(Asked::cardId).toList();
        }
    }

    /// A screen that is mounted and runs its changes at once, counting them.
    private static final class Changes implements StateChanges {
        int changes;

        @Override
        public boolean isMounted() {
            return true;
        }

        @Override
        public void change(Runnable change) {
            changes++;
            change.run();
        }
    }

    private static PickCard card(int cardId) {
        return new PickCard(40 + cardId, cardId, "Card " + cardId, STATS, Optional.empty());
    }

    private static CardDetails details(int cardId, CardDetails.Stats stats) {
        return new CardDetails(40 + cardId, cardId, "Card " + cardId, "Unit", "", "Hand", stats, "", "", List.of(),
                List.of(), "");
    }

    @Test
    void aShownCardsFaceIsAskedForOnceAndKeptWhileItIsShown() {
        var faces = new Faces();
        var changes = new Changes();
        var requests = new FaceRequests(changes, faces, INKS, PremiumCards.NONE);
        requests.ask(List.of(card(1), card(2)));
        requests.ask(List.of(card(1), card(2)));
        assertEquals(2, faces.asked.size(), "each face once");
        assertTrue(requests.face(card(1)).isEmpty(), "not made yet");
        faces.asked.getFirst().onUi().accept(Optional.of(FACE));
        var made = faces.asked.getFirst().cardId();
        assertEquals(Optional.of(FACE), requests.face(card(made)));
        assertEquals(1, changes.changes, "the face shows");
    }

    @Test
    void aCardNoLongerShownIsLetGoAndAskedForAgainWhenItComesBack() {
        var faces = new Faces();
        var requests = new FaceRequests(new Changes(), faces, INKS, PremiumCards.NONE);
        requests.ask(List.of(card(1)));
        faces.asked.getFirst().onUi().accept(Optional.of(FACE));
        requests.ask(List.of());
        assertTrue(requests.face(card(1)).isEmpty(), "let go");
        requests.ask(List.of(card(1)));
        assertEquals(List.of(1, 1), faces.cardIds(), "asked again");
    }

    @Test
    void aFaceThatComesAfterItsCardHasGoneIsNotKept() {
        var faces = new Faces();
        var changes = new Changes();
        var requests = new FaceRequests(changes, faces, INKS, PremiumCards.NONE);
        requests.ask(List.of(card(1)));
        requests.ask(List.of());
        faces.asked.getFirst().onUi().accept(Optional.of(FACE));
        assertEquals(0, changes.changes);
        requests.ask(List.of(card(1)));
        assertTrue(requests.face(card(1)).isEmpty(), "asked anew, not made yet");
    }

    @Test
    void theCardShownWholeIsPortrayedOnceForItsNumbersAndForgotten() {
        var faces = new Faces();
        var requests = new FaceRequests(new Changes(), faces, INKS, PremiumCards.NONE);
        requests.portray(Optional.of(details(7, STATS)));
        requests.portray(Optional.of(details(7, STATS)));
        assertEquals(List.of(7), faces.cardIds(), "the same card with the same numbers once");
        faces.asked.getFirst().onUi().accept(Optional.of(FACE));
        assertEquals(Optional.of(FACE), requests.portrait());
        requests.portray(Optional.of(details(7, new CardDetails.Stats(true, 2, 4, 0, 6, false))));
        assertEquals(List.of(7, 7), faces.cardIds(), "its numbers changed");
        assertTrue(requests.portrait().isEmpty(), "until the new one is made");
        faces.asked.getFirst().onUi().accept(Optional.of(FACE));
        assertTrue(requests.portrait().isEmpty(), "the old portrait comes too late");
        requests.forget();
        requests.portray(Optional.of(details(7, STATS)));
        assertEquals(3, faces.asked.size(), "asked again once forgotten");
        assertFalse(requests.videoPlaying(), "no premium video");
        assertTrue(requests.video().isEmpty());
    }
}
