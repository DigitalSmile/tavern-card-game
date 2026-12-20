package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/// Follows every instance's [Place], holder and card from the events alone, so the redactor knows
/// at each event, not only after the whole action, who may see a card (ADR 0093). Built from the
/// match's state before the start; [#verify(GameState)] compares it with the real state, which the
/// sim does after every action. A face-down card (`Ambush`, ADR 0111) is public where it lies but
/// known only to its holder until it flips or leaves the rows.
final class Tracker {

    private Place[] place;
    private int[] side;
    private int[] card;
    private boolean[] revealed;
    private boolean[] faceDown;
    private int count;

    /// Every instance where it is in `initial`, a state as `GameState.create` makes it.
    Tracker(GameState initial) {
        count = initial.instanceCount();
        place = new Place[Math.max(8, count)];
        side = new int[place.length];
        card = new int[place.length];
        revealed = new boolean[place.length];
        faceDown = new boolean[place.length];
        for (int id = 0; id < count; id++) {
            place[id] = Place.of(initial.zoneOf(id));
            side[id] = initial.sideOf(id);
            card[id] = initial.def(id).id();
        }
    }

    int count() {
        return count;
    }

    int card(int id) {
        return card[id];
    }

    /// Whether `viewer` may know which card `id` is: public cards (a face-down one only to its holder),
    /// the viewer's own hand, revealed cards that stayed where they were revealed.
    boolean visible(Viewer viewer, int id) {
        return switch (place[id]) {
            case PUBLIC -> !faceDown[id] || viewer.is(side[id]);
            case HAND -> revealed[id] || viewer.is(side[id]);
            case DECK -> revealed[id];
        };
    }

    /// Moves the instances `event` moves. Returns the instances that went into a deck or whose
    /// deck was shuffled: their aliases must be renewed.
    List<Integer> apply(Event event) {
        var shuffled = new ArrayList<Integer>(0);
        switch (event) {
            case CardDrawn(int player, int id, int cardId) -> {
                put(id, Place.HAND, player, shuffled);
                card[id] = cardId;
            }
            case MulliganSwapped(int player, int returned, int drawn, _, _) -> {
                put(returned, Place.DECK, player, shuffled);
                put(drawn, Place.HAND, player, shuffled);
            }
            case CardPlayed(int player, int id, int cardId, _, _) -> {
                put(id, Place.PUBLIC, player, shuffled);
                card[id] = cardId;
            }
            case SpecialPlayed(int player, int id, int cardId) -> {
                put(id, Place.PUBLIC, player, shuffled);
                card[id] = cardId;
            }
            case CardMoved(int id, _, _, int toSide, Zone to, _) -> {
                faceDown[id] &= to.isRow();
                put(id, Place.of(to), toSide, shuffled);
            }
            case FacedDown(int id) -> faceDown[id] = true;
            case CardFlipped(int id, int cardId) -> {
                faceDown[id] = false;
                card[id] = cardId;
            }
            case ShuffledIntoDeck(int id, int owner) -> put(id, Place.DECK, owner, shuffled);
            case CardPutInDeck(int id, int owner, _, _) -> put(id, Place.DECK, owner, shuffled);
            case CardSpawned(int id, int cardId, int at, _, _) -> create(id, cardId, Place.PUBLIC, at, shuffled);
            case CardSummoned(int id, int cardId, int at, _, _) -> {
                put(id, Place.PUBLIC, at, shuffled);
                card[id] = cardId;
            }
            case CardCreated(int id, int cardId, int player, Zone zone) ->
                    create(id, cardId, Place.of(zone), player, shuffled);
            case CardTransformed(int id, _, int cardId) -> card[id] = cardId;
            case CardRevealed(int id, int cardId, _) -> {
                revealed[id] = true;
                card[id] = cardId;
            }
            case DeckShuffled(int player) -> {
                for (int id = 0; id < count; id++) {
                    if (place[id] == Place.DECK && side[id] == player) {
                        revealed[id] = false;
                        shuffled.add(id);
                    }
                }
            }
            default -> {
            }
        }
        return shuffled;
    }

    /// The first instance whose place, holder or card differs from `state`, if any.
    Optional<String> verify(GameState state) {
        if (state.instanceCount() != count) {
            return Optional.of(count + " instances followed, " + state.instanceCount() + " in the state");
        }
        for (int id = 0; id < count; id++) {
            var zone = state.zoneOf(id);
            var expected = Place.of(zone);
            boolean sideMatters = expected != Place.PUBLIC;
            if (place[id] != expected || (sideMatters && side[id] != state.sideOf(id))
                    || card[id] != state.def(id).id()) {
                return Optional.of("instance " + id + " followed as " + place[id] + " of " + side[id] + " (card "
                        + card[id] + "), in the state " + zone + " of " + state.sideOf(id) + " (card "
                        + state.def(id).id() + ")");
            }
            if (faceDown[id] != state.faceDown(id) || (faceDown[id] && side[id] != state.sideOf(id))) {
                return Optional.of("instance " + id + " followed " + (faceDown[id] ? "face down" : "face up")
                        + " on side " + side[id] + ", in the state " + (state.faceDown(id) ? "face down" : "face up")
                        + " on side " + state.sideOf(id));
            }
        }
        return Optional.empty();
    }

    private void create(int id, int cardId, Place at, int holder, List<Integer> shuffled) {
        if (id != count) {
            throw new IllegalStateException("instance " + id + " created, " + count + " expected");
        }
        if (count == place.length) {
            int capacity = place.length * 2;
            place = Arrays.copyOf(place, capacity);
            side = Arrays.copyOf(side, capacity);
            card = Arrays.copyOf(card, capacity);
            revealed = Arrays.copyOf(revealed, capacity);
            faceDown = Arrays.copyOf(faceDown, capacity);
        }
        count++;
        place[id] = Place.PUBLIC;
        side[id] = holder;
        card[id] = cardId;
        put(id, at, holder, shuffled);
    }

    private void put(int id, Place to, int holder, List<Integer> shuffled) {
        if (place[id] != to || side[id] != holder) {
            revealed[id] = false;
        }
        place[id] = to;
        side[id] = holder;
        if (to == Place.DECK) {
            shuffled.add(id);
        }
    }
}
