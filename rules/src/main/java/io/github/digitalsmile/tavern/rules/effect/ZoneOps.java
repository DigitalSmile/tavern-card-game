package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardBanished;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.DeckSorted;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// Cards changing places without entering the board: draws, hands, decks, graveyards and banishment, moves on
/// and across the rows, swaps and seizes, cards created into a zone and transformations.
final class ZoneOps extends ResolverPart {

    private final BoardLifecycle lifecycle;

    ZoneOps(BoardLifecycle lifecycle) {
        super(lifecycle);
        this.lifecycle = lifecycle;
    }

    /// Draws the top card of the deck to the end of the hand. If the hand is full or the deck is
    /// empty nothing moves; a [DrawSkipped] event is emitted and its reason returned.
    static Optional<DrawSkipped.Reason> draw(GameState state, int player, List<Event> events) {
        DrawSkipped.Reason skipped = null;
        int deckSize = state.zoneSize(player, Zone.DECK);
        if (state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            skipped = DrawSkipped.Reason.HAND_FULL;
        } else if (deckSize == 0) {
            skipped = DrawSkipped.Reason.DECK_EMPTY;
        }
        if (skipped != null) {
            events.add(new DrawSkipped(player, skipped));
            return Optional.of(skipped);
        }
        int id = state.cardAt(player, Zone.DECK, deckSize - 1);
        state.moveCard(id, player, Zone.HAND);
        events.add(new CardDrawn(player, id, state.def(id).id()));
        return Optional.empty();
    }

    /// A chosen deck card goes to the end of the hand of the deck's player, unless it is full.
    static void drawCard(GameState state, int target, List<Event> events) {
        if (state.zoneOf(target) != Zone.DECK) {
            return;
        }
        int player = state.sideOf(target);
        if (state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            events.add(new DrawSkipped(player, DrawSkipped.Reason.HAND_FULL));
            return;
        }
        state.moveCard(target, player, Zone.HAND);
        events.add(new CardDrawn(player, target, state.def(target).id()));
    }

    void createInto(GameState state, int cardId, int player, Zone zone, DeckPosition at, List<Event> events) {
        if (zone == Zone.HAND && state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            return;
        }
        int deckSize = state.zoneSize(player, Zone.DECK);
        int position = zone != Zone.DECK ? -1 : switch (at) {
            case RANDOM -> state.rng().nextInt(deckSize + 1);
            case TOP -> deckSize;
            case BOTTOM -> 0;
        };
        int id = state.addInstance(definition(state, cardId), player, zone);
        if (position >= 0) {
            state.moveCard(id, player, Zone.DECK, position);
        }
        events.add(new CardCreated(id, cardId, player, zone));
    }

    /// The instance becomes a base copy of `cardId`; on the board it enters anew where it stands. A
    /// leader ability is replaced and comes with the new ability's charges (ADR 0020); a graveyard
    /// card transforms too (ADR 0021); a banished card and an unused stratagem stay as they are.
    void transform(GameState state, int target, int cardId, List<Event> events) {
        var zone = state.zoneOf(target);
        boolean leader = isLeader(state, target);
        if (zone == Zone.BANISHED || (zone == Zone.COMMAND && !leader)) {
            return;
        }
        int before = state.def(target).id();
        if (state.faceDown(target)) {
            // a face-down card shows itself before it changes (ADR 0111); no Ambush triggers
            state.setFaceDown(target, false);
            events.add(new CardFlipped(target, before));
        }
        state.setDef(target, definition(state, cardId));
        state.setCounter(target, 0);
        state.clearInfusion(target);
        events.add(new CardTransformed(target, before, cardId));
        resetStats(state, target, events);
        if (zone.isRow() || leader) {
            lifecycle.enterBoard(state, target);
        }
    }

    static void move(GameState state, int target, Row row, List<Event> events) {
        if (!onBoard(state, target) || state.zoneOf(target) == row.zone()) {
            return;
        }
        int side = state.sideOf(target);
        int index = state.zoneSize(side, row.zone());
        if (index >= state.rules().rowLimit()) {
            return;
        }
        var from = state.zoneOf(target);
        state.moveCard(target, side, row.zone(), index);
        events.add(new CardMoved(target, side, from, side, row.zone(), index));
    }

    /// "Move to the opposite row": the same row on the other side; statuses stay.
    static void moveAcross(GameState state, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int from = state.sideOf(target);
        int to = GameState.opponent(from);
        var zone = state.zoneOf(target);
        int index = state.zoneSize(to, zone);
        if (index >= state.rules().rowLimit()) {
            return;
        }
        state.moveCard(target, to, zone, index);
        events.add(new CardMoved(target, from, zone, to, zone, index));
    }

    /// Into `player`'s deck at `at`; the card now belongs to `player`. From the board it is reset like
    /// a shuffle; on top it fires its "when moved to the top of your deck" ability.
    void moveToDeck(GameState state, int target, int player, DeckPosition at, List<Effect> produced,
                    List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.BANISHED || from == Zone.COMMAND || lifecycle.banishedIfDoomed(state, target, events)) {
            return;
        }
        boolean sameDeck = from == Zone.DECK && state.sideOf(target) == player;
        int size = state.zoneSize(player, Zone.DECK) - (sameDeck ? 1 : 0);
        int index = switch (at) {
            case RANDOM -> state.rng().nextInt(size + 1);
            case TOP -> size;
            case BOTTOM -> 0;
        };
        state.setOwner(target, player);
        state.moveCard(target, player, Zone.DECK, index);
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
        if (at == DeckPosition.RANDOM) {
            events.add(new ShuffledIntoDeck(target, player));
        } else {
            events.add(new CardPutInDeck(target, player, from, at == DeckPosition.TOP));
        }
        if (at == DeckPosition.TOP && has(state, target, Trigger.TOP_OF_DECK)) {
            produced.add(new Fire(target, Trigger.TOP_OF_DECK, player, Zone.DECK));
        }
    }

    /// Moves a card of a deck or hand `delta` positions (deck: towards the top; hand: to the right),
    /// stopping at the ends.
    static void moveWithin(GameState state, int target, Zone zone, int delta, List<Event> events) {
        if (state.zoneOf(target) != zone || delta == 0) {
            return;
        }
        int side = state.sideOf(target);
        var cards = state.cards(side, zone);
        int from = 0;
        while (cards[from] != target) {
            from++;
        }
        int to = Math.clamp((long) from + delta, 0, cards.length - 1);
        if (to != from) {
            state.moveCard(target, side, zone, to);
            events.add(new CardMoved(target, side, zone, side, zone, to));
        }
    }

    /// Highest provision cost on top: the deck bottom to top in ascending cost, equal costs in their
    /// current order.
    static void sortDeck(GameState state, int player, List<Event> events) {
        var sorted = Arrays.stream(state.cards(player, Zone.DECK)).boxed()
                .sorted(Comparator.comparingInt(id -> state.def(id).provision())).toList();
        for (int i = 0; i < sorted.size(); i++) {
            state.moveCard(sorted.get(i), player, Zone.DECK, i);
        }
        events.add(new DeckSorted(player));
    }

    /// Banishes a board unit (no Deathwish) or a card in a graveyard, hand or deck.
    void banish(GameState state, int target, List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone.isRow()) {
            events.add(new CardBanished(target, state.sideOf(target), zone));
            lifecycle.leaveBoard(state, target, Zone.BANISHED, events);
        } else if (zone == Zone.GRAVEYARD || zone == Zone.HAND || zone == Zone.DECK) {
            int side = state.sideOf(target);
            int index = state.zoneSize(side, Zone.BANISHED);
            state.moveCard(target, side, Zone.BANISHED, index);
            events.add(new CardMoved(target, side, zone, side, Zone.BANISHED, index));
        }
    }

    static void swap(GameState state, int first, int second, List<Event> events) {
        if (first == second || !onBoard(state, first) || !onBoard(state, second)) {
            return;
        }
        state.swapCards(first, second);
        events.add(new CardsSwapped(first, second));
    }

    /// To the top or bottom of the owner's deck; from the board it is reset like a shuffle.
    void putInDeck(GameState state, int target, boolean top, List<Effect> produced, List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.BANISHED || from == Zone.COMMAND || lifecycle.banishedIfDoomed(state, target, events)) {
            return;
        }
        int owner = state.owner(target);
        boolean sameDeck = from == Zone.DECK && state.sideOf(target) == owner;
        int size = state.zoneSize(owner, Zone.DECK) - (sameDeck ? 1 : 0);
        state.moveCard(target, owner, Zone.DECK, top ? size : 0);
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
        events.add(new CardPutInDeck(target, owner, from, top));
        if (top && has(state, target, Trigger.TOP_OF_DECK)) {
            produced.add(new Fire(target, Trigger.TOP_OF_DECK, owner, Zone.DECK));
        }
    }

    static void seize(GameState state, int source, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int from = state.sideOf(target);
        int to = GameState.opponent(from);
        var zone = state.zoneOf(target);
        int index = state.zoneSize(to, zone);
        if (index >= state.rules().rowLimit()) {
            return;
        }
        state.moveCard(target, to, zone, index);
        events.add(new CardMoved(target, from, zone, to, zone, index));
        if (state.hasStatus(target, Status.SPYING)) {
            state.removeStatus(target, Status.SPYING);
            events.add(new StatusChanged(target, Status.SPYING, false));
        } else if (!veiled(state, target)) {
            state.addStatus(target, Status.SPYING);
            events.add(new StatusChanged(target, Status.SPYING, true));
            recordSpying(state, source, target, Status.SPYING);
        }
    }

    void shuffleIntoDeck(GameState state, int target, List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone == Zone.DECK || zone == Zone.BANISHED || zone == Zone.COMMAND
                || lifecycle.banishedIfDoomed(state, target, events)) {
            return;
        }
        int owner = state.owner(target);
        int position = state.rng().nextInt(state.zoneSize(owner, Zone.DECK) + 1);
        state.moveCard(target, owner, Zone.DECK, position);
        resetStats(state, target, events);
        state.clearBoardData(target);
        state.clearInfusion(target);
        events.add(new ShuffledIntoDeck(target, owner));
    }

    /// To the owner's hand from the board (reset like leaving the board; a Doomed card is banished), a
    /// graveyard or a deck.
    void returnToHand(GameState state, int target, List<Event> events) {
        var from = state.zoneOf(target);
        int owner = state.owner(target);
        if ((!from.isRow() && from != Zone.GRAVEYARD && from != Zone.DECK)
                || state.zoneSize(owner, Zone.HAND) >= state.rules().handLimit()
                || lifecycle.banishedIfDoomed(state, target, events)) {
            return;
        }
        int fromSide = state.sideOf(target);
        int index = state.zoneSize(owner, Zone.HAND);
        state.moveCard(target, owner, Zone.HAND, index);
        events.add(new CardMoved(target, fromSide, from, owner, Zone.HAND, index));
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
    }

    /// A deck or graveyard card to the end of `player`'s hand, now theirs; not into a full hand.
    static void moveToHand(GameState state, int target, int player, List<Event> events) {
        var from = state.zoneOf(target);
        if ((from != Zone.DECK && from != Zone.GRAVEYARD)
                || state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            return;
        }
        int fromSide = state.sideOf(target);
        int index = state.zoneSize(player, Zone.HAND);
        state.setOwner(target, player);
        state.moveCard(target, player, Zone.HAND, index);
        events.add(new CardMoved(target, fromSide, from, player, Zone.HAND, index));
    }

    /// A board, hand or deck card to the end of `player`'s graveyard, now theirs; from the board it
    /// leaves without being destroyed (no Deathwish).
    void sendToGraveyard(GameState state, int target, int player, List<Event> events) {
        var from = state.zoneOf(target);
        if (lifecycle.banishedIfDoomed(state, target, events)) {
            return;
        }
        if (from.isRow()) {
            state.setOwner(target, player);
            lifecycle.leaveBoard(state, target, Zone.GRAVEYARD, events);
        } else if (from == Zone.HAND || from == Zone.DECK) {
            int fromSide = state.sideOf(target);
            int index = state.zoneSize(player, Zone.GRAVEYARD);
            state.setOwner(target, player);
            state.moveCard(target, player, Zone.GRAVEYARD, index);
            state.setPendingStatuses(target, 0);
            state.setBankedCharges(target, 0);
            events.add(new CardMoved(target, fromSide, from, player, Zone.GRAVEYARD, index));
        }
    }

    /// A hand card (`Discard`) or a deck card ("move it to your graveyard", ADR 0029) to its owner's
    /// graveyard, banished when Doomed.
    void discard(GameState state, int target, List<Event> events) {
        var from = state.zoneOf(target);
        if (from != Zone.HAND && from != Zone.DECK) {
            return;
        }
        int owner = state.owner(target);
        int fromSide = state.sideOf(target);
        var to = lifecycle.doomed(state, target) ? Zone.BANISHED : Zone.GRAVEYARD;
        int index = state.zoneSize(owner, to);
        state.moveCard(target, owner, to, index);
        events.add(new CardMoved(target, fromSide, from, owner, to, index));
    }
}
