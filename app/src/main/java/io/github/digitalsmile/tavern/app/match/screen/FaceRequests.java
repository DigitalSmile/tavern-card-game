package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.premium.VideoReveal;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// What the match screen asks [CardFaces] and the premium cards for: the faces of the cards the picker, the
/// browser, the history strip and the special being placed show (ADR 0057, ADR 0058, ADR 0154), kept while
/// they are shown; and the card shown whole (ADR 0050), its portrait with its numbers now, its premium video
/// (ADR 0073) and the frame laid over the video. A face or a portrait that comes after its card has gone is
/// let go.
final class FaceRequests {

    /// Whose portrait is asked for or shown, with which numbers.
    private record Portrayed(int cardId, PortraitMarks marks) {
    }

    private final StateChanges state;
    private final CardFaces faces;
    private final LabelInks inks;
    private final PremiumCards premium;
    /// The card shown whole: its portrait, and whose it is.
    private Optional<Image> portrait = Optional.empty();
    private Optional<Portrayed> portrayed = Optional.empty();
    /// The video of a premium card shown whole (ADR 0073).
    private final VideoReveal inspectVideo = new VideoReveal();
    /// The faces of the cards the picker, the browser and the history strip show, and those asked for.
    private final Map<Portrayed, Image> cardFaces = new HashMap<>();
    private final Set<Portrayed> facesAsked = new HashSet<>();

    /// The faces `faces` makes with the numbers in `inks`, the videos `premium` plays, each change made on
    /// `state` while it is mounted.
    FaceRequests(StateChanges state, CardFaces faces, LabelInks inks, PremiumCards premium) {
        this.state = Objects.requireNonNull(state, "state");
        this.faces = Objects.requireNonNull(faces, "faces");
        this.inks = Objects.requireNonNull(inks, "inks");
        this.premium = Objects.requireNonNull(premium, "premium");
    }

    /// The portrait of the card shown whole, once made.
    Optional<Image> portrait() {
        return portrait;
    }

    /// The video of the card shown whole and the frame over it, once it plays and the frame is made.
    Optional<VideoReveal.Moving> video() {
        return inspectVideo.moving();
    }

    /// Whether the video of the card shown whole plays.
    boolean videoPlaying() {
        return inspectVideo.playing();
    }

    /// Asks for the portrait of the card `details` shows whole, with its numbers now, unless it is the one
    /// asked for already, and plays its video; without a card, stops the video.
    void portray(Optional<CardDetails> details) {
        if (details.isEmpty()) {
            endInspected();
            return;
        }
        var wanted = new Portrayed(details.get().cardId(), InspectView.marks(details.get().stats(), inks));
        playInspected(wanted.cardId());
        if (portrayed.equals(Optional.of(wanted))) {
            return;
        }
        portrayed = Optional.of(wanted);
        portrait = Optional.empty();
        inspectVideo.overlay(wanted.cardId(), Optional.empty());
        faces.portrait(wanted.cardId(), wanted.marks(), image -> {
            if (state.isMounted() && portrayed.equals(Optional.of(wanted))) {
                state.change(() -> portrait = image);
            }
        });
        if (inspectVideo.hasVideo()) {
            faces.portraitOverlay(wanted.cardId(), wanted.marks(), image -> {
                if (state.isMounted() && portrayed.equals(Optional.of(wanted))) {
                    state.change(() -> inspectVideo.overlay(wanted.cardId(), image));
                }
            });
        }
    }

    /// No card is shown whole: its portrait goes and its video stops.
    void forget() {
        portrayed = Optional.empty();
        portrait = Optional.empty();
        endInspected();
    }

    /// Plays the inspect stream of `cardId`, shown whole, unless it plays already.
    private void playInspected(int cardId) {
        if (inspectVideo.shows(cardId)) {
            return;
        }
        endInspected();
        inspectVideo.start(cardId, onPlaying -> premium.inspect(cardId, onPlaying), change -> {
            if (state.isMounted()) {
                state.change(change::run);
            }
        });
    }

    /// Stops the inspected card's stream: no card is shown whole.
    private void endInspected() {
        inspectVideo.end(premium::endInspect);
    }

    /// The face of a card the picker, the browser or the history strip shows, once composed.
    Optional<Image> face(PickCard card) {
        return Optional.ofNullable(cardFaces.get(faceKey(card)));
    }

    private Portrayed faceKey(PickCard card) {
        return new Portrayed(card.cardId(), InspectView.marks(card.stats(), inks));
    }

    /// Asks for the faces of the `shown` cards that are neither there nor on their way, and lets
    /// go of the faces of cards no longer shown.
    void ask(List<PickCard> shown) {
        var wanted = new HashSet<Portrayed>();
        for (var card : shown) {
            wanted.add(faceKey(card));
        }
        cardFaces.keySet().retainAll(wanted);
        facesAsked.retainAll(wanted);
        for (var key : wanted) {
            if (facesAsked.add(key)) {
                faces.portrait(key.cardId(), key.marks(), image -> {
                    if (state.isMounted() && facesAsked.contains(key)) {
                        image.ifPresent(found -> state.change(() -> cardFaces.put(key, found)));
                    }
                });
            }
        }
    }
}
