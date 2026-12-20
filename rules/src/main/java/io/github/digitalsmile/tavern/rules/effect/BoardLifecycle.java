package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.effect.Effect.Continue;
import io.github.digitalsmile.tavern.rules.effect.Effect.Deathblow;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;

/// Cards entering and leaving the board: plays (from the hand or outside it), summons, spawns, a face-down
/// card's flip, the board data a card takes on arriving, and destroying a unit or moving it off the board, so
/// that a unit destroyed by damage and one cleared at round end follow the same rules.
final class BoardLifecycle extends ResolverPart {

    private final ReactionDispatcher dispatcher;

    BoardLifecycle(ReactionDispatcher dispatcher) {
        super(dispatcher);
        this.dispatcher = dispatcher;
    }

    /// Puts a unit onto a row as a play from the hand ([#placePlayed(GameState, int, int, int, Row, int, Zone,
    /// List, List)]).
    void placePlayed(GameState state, int player, int id, int side, Row row, int index,
                     List<Effect> out, List<Event> events) {
        placePlayed(state, player, id, side, row, index, Zone.HAND, out, events);
    }

    /// Puts a unit onto a row as a play, from the hand, the deck or a graveyard (`from`, which the
    /// unit remembers as [GameState#playedFrom] for "if played from the graveyard"): it enters the
    /// board (Spying when it lands on the other side), `CardPlayed` is emitted, and its Deploy is
    /// queued in `out`. An `Ambush` card lies face down instead (`FacedDown` before the play, no
    /// Deploy); next to an artifact its Spring runs at once (ADR 0111).
    void placePlayed(GameState state, int player, int id, int side, Row row, int index, Zone from,
                     List<Effect> out, List<Event> events) {
        boolean ambush = script(state, id).map(CardScript::ambush).orElse(false);
        if (ambush) {
            events.add(new FacedDown(id));
        }
        state.moveCard(id, side, row.zone(), index);
        enterBoard(state, id);
        state.setFaceDown(id, ambush);
        state.setPlayedFrom(id, from);
        state.recordPlay(player, state.def(id).id());
        events.add(new CardPlayed(player, id, state.def(id).id(), row, index));
        if (ambush) {
            if (!state.hasStatus(id, Status.LOCK) && nextToArtifact(state, id)) {
                out.add(new Fire(id, Trigger.ORDER, player, row.zone()));
            }
            return;
        }
        if (side != player) {
            state.addStatus(id, Status.SPYING);
            events.add(new StatusChanged(id, Status.SPYING, true));
        }
        if (state.hasStatus(id, Status.LOCK)) {
            return;
        }
        if (has(state, id, Trigger.DEPLOY)) {
            out.add(new Fire(id, Trigger.DEPLOY, player, row.zone()));
        }
        fireInfusions(id, state.infusions(id), Trigger.DEPLOY, player, row.zone(), out);
    }

    /// The side a unit is played onto: the opponent's for a Disloyal card, else the player's own.
    int targetSide(GameState state, int player, int id) {
        return script(state, id).map(s -> s.disloyal()).orElse(false) ? GameState.opponent(player) : player;
    }

    /// Gives a card that just arrived on a row its board data: the script's statuses and the ones
    /// it was given off the board, its order charges (with the ones banked off the board), and the
    /// turn it entered (for Zeal). A card whose power is its armor takes its armor as power.
    void enterBoard(GameState state, int id) {
        state.clearBoardData(id);
        state.setEnteredTurn(id, state.turn());
        script(state, id).ifPresent(script -> {
            state.setStatuses(id, script.statuses());
            script.order().ifPresent(order -> {
                int charges = order.spec().charges();
                state.setCharges(id, charges < 0 ? charges : charges + state.bankedCharges(id));
            });
            script.timer().ifPresent(timer -> state.setTimer(id, timer.turns()));
            if (script.powerIsArmor()) {
                state.setPower(id, state.armor(id));
            }
        });
        state.setBankedCharges(id, 0);
        state.setStatuses(id, state.statuses(id) | state.pendingStatuses(id));
        state.setPendingStatuses(id, 0);
        if (state.doomedOffBoard(id)) {
            state.addStatus(id, Status.DOOMED);
        }
    }

    /// Whether the card is banished instead of going to the graveyard: Doomed on the board, Doomed
    /// off the board (Echo), or a special whose script makes it Doomed.
    boolean doomed(GameState state, int id) {
        return state.hasStatus(id, Status.DOOMED) || state.doomedOffBoard(id)
                || (!state.zoneOf(id).isRow() && script(state, id).map(s -> Status.DOOMED.in(s.statuses())).orElse(false));
    }

    /// Moves a board card to the end of its owner's `to` zone (graveyard or banished), resets
    /// power and armor to the base values and clears its board data.
    void leaveBoard(GameState state, int id, Zone to, List<Event> events) {
        int fromSide = state.sideOf(id);
        var from = state.zoneOf(id);
        int owner = state.owner(id);
        int index = state.zoneSize(owner, to);
        state.moveCard(id, owner, to, index);
        events.add(new CardMoved(id, fromSide, from, owner, to, index));
        resetStats(state, id, events);
        state.clearBoardData(id);
        state.clearInfusion(id);
    }

    /// "Doomed: when the card leaves the battlefield, it is Banished" (patch 10.8, Replay; ADR 0035): a
    /// Doomed board card an effect sends to a hand, a deck or a graveyard is banished instead. Returns
    /// whether it was.
    boolean banishedIfDoomed(GameState state, int target, List<Event> events) {
        if (!state.zoneOf(target).isRow() || !doomed(state, target)) {
            return false;
        }
        leaveBoard(state, target, Zone.BANISHED, events);
        return true;
    }

    /// Destroys a board unit with nobody to credit (no Deathblow); see
    /// [#destroy(GameState, int, int, int, List, List)].
    void destroy(GameState state, int id, List<Effect> produced, List<Event> events) {
        destroy(state, id, -1, 0, produced, events);
    }

    /// Destroys a board unit: it goes to the graveyard, or is banished when Doomed. Its Deathwish
    /// is queued unless it was Locked (a Doomed unit's Deathwish runs too: Harald's Pal, the
    /// Skellige base set); then `killer`'s Deathblow, if it has one (`killer` = `-1` for none).
    ///
    /// @param excess damage beyond what destroyed the unit, for the Deathblow
    void destroy(GameState state, int id, int killer, int excess, List<Effect> produced, List<Event> events) {
        int fromSide = state.sideOf(id);
        var fromZone = state.zoneOf(id);
        var row = Board.row(state, fromSide, fromZone.row().orElseThrow());
        int index = row.indexOf(id);
        int left = Board.leftAt(row, index);
        int right = Board.rightAt(row, index);
        destroyed(state, id, produced, events);
        boolean credited = killer >= 0 && killer < state.instanceCount();
        if (credited && script(state, killer).map(s -> s.deathblow().isPresent()).orElse(false)) {
            produced.add(new Deathblow(killer, id, fromSide, fromZone, left, right, excess));
        }
    }

    private void destroyed(GameState state, int id, List<Effect> produced, List<Event> events) {
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        boolean locked = state.hasStatus(id, Status.LOCK);
        boolean doomed = doomed(state, id);
        int infused = state.infusions(id);
        var row = Board.row(state, side, zone.row().orElseThrow());
        int index = row.indexOf(id);
        int left = Board.leftAt(row, index);
        // A card that is not a unit (index -1 among the row's units) gets the row's first unit as its right
        // neighbour here, unlike the Deathblow's neighbours in `destroy`.
        int right = index >= 0 ? Board.rightAt(row, index) : row.isEmpty() ? -1 : row.getFirst();
        events.add(new CardDestroyed(id, side, zone));
        leaveBoard(state, id, doomed ? Zone.BANISHED : Zone.GRAVEYARD, events);
        if (!locked && has(state, id, Trigger.DEATHWISH)) {
            produced.add(new Fire(id, Trigger.DEATHWISH, side, zone, Fire.neighbours(left, right)));
        }
        if (!locked) {
            fireInfusions(id, infused, Trigger.DEATHWISH, side, zone, produced);
        }
    }

    /// Whether a board card has an artifact directly next to it ("a Trap played next to an Artifact").
    private static boolean nextToArtifact(GameState state, int id) {
        int index = state.indexOf(id);
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        int size = state.zoneSize(side, zone);
        return (index > 0 && state.def(state.cardAt(side, zone, index - 1)).type() == CardType.ARTIFACT)
                || (index + 1 < size && state.def(state.cardAt(side, zone, index + 1)).type() == CardType.ARTIFACT);
    }

    /// A face-down board card turns face up and runs continuation `step` (its Ambush or Spring); the
    /// `CARD_FLIPPED` reactions follow it (ADR 0111).
    void flip(GameState state, int source, int step, int side, Zone zone, int memo, List<Effect> produced,
              List<Event> events) {
        if (!onBoard(state, source) || !state.faceDown(source)) {
            return;
        }
        state.setFaceDown(source, false);
        events.add(new CardFlipped(source, state.def(source).id()));
        produced.add(new Continue(source, step, side, zone, memo));
        dispatcher.listen(state, Reaction.CARD_FLIPPED, state.sideOf(source), source, 0, produced);
    }

    void summon(GameState state, int target, int side, Row row, int at, Zone from, List<Effect> produced,
                List<Event> events) {
        int size = state.zoneSize(side, row.zone());
        if (state.zoneOf(target) != from || size >= state.rules().rowLimit()) {
            return;
        }
        int index = at < 0 || at > size ? size : at;
        int fromSide = state.sideOf(target);
        state.moveCard(target, side, row.zone(), index);
        enterBoard(state, target);
        events.add(new CardSummoned(target, state.def(target).id(), side, row, index));
        if (from == Zone.GRAVEYARD) {
            dispatcher.listen(state, Reaction.GRAVEYARD_CHANGED, fromSide, target, -1, produced);
        }
        if (state.hasStatus(target, Status.LOCK)) {
            return;
        }
        if (has(state, target, Trigger.SUMMONED)) {
            produced.add(new Fire(target, Trigger.SUMMONED, side, row.zone(), from.ordinal()));
        }
        fireInfusions(target, state.infusions(target), Trigger.SUMMONED, side, row.zone(), produced);
    }

    void spawn(GameState state, int source, int cardId, int side, Row row, int index, int power, int statuses,
               String category, List<Event> events) {
        int size = state.zoneSize(side, row.zone());
        if (size >= state.rules().rowLimit()) {
            return;
        }
        int at = index < 0 || index > size ? size : index;
        int id = state.addInstance(definition(state, cardId), side, row.zone());
        if (at != size) {
            state.moveCard(id, side, row.zone(), at);
        }
        enterBoard(state, id);
        if (power >= 0) {
            state.setPower(id, power);
        }
        events.add(new CardSpawned(id, cardId, side, row, at));
        if (!category.isEmpty()) {
            state.addCategory(id, category);
            events.add(new CategoryAdded(id, category));
        }
        for (var status : Status.values()) {
            if (status.in(statuses) && !state.hasStatus(id, status)) {
                state.addStatus(id, status);
                events.add(new StatusChanged(id, status, true));
                recordSpying(state, source, id, status);
            }
        }
    }

    void playFromDeck(GameState state, int target, int player, int turnPlayer, List<Effect> produced,
                      List<Event> events) {
        if (state.zoneOf(target) == Zone.DECK) {
            playOutsideHand(state, target, player, turnPlayer, produced, events);
        }
    }

    void playCreated(GameState state, int source, int cardId, int player, int power, int statuses,
                     int turnPlayer, List<Effect> produced, List<Event> events) {
        int id = state.addInstance(definition(state, cardId), player, Zone.BANISHED);
        if (power >= 0) {
            state.setPower(id, power);
        }
        events.add(new CardCreated(id, cardId, player, Zone.BANISHED));
        // a special resolves in its play: it is Doomed before, so it is banished, not buried (ADR 0114)
        boolean doomedSpecial = state.def(id).type() == CardType.SPECIAL && Status.DOOMED.in(statuses);
        if (doomedSpecial) {
            state.setDoomedOffBoard(id, true);
            events.add(new MarkedDoomed(id));
        }
        playOutsideHand(state, id, player, turnPlayer, produced, events);
        for (var status : Status.values()) {
            if (status.in(statuses) && !(doomedSpecial && status == Status.DOOMED)) {
                produced.add(new GiveStatus(source, id, status));
            }
        }
    }

    /// Plays a card outside the turn's play (from a deck, a hand or a graveyard, or just created): a special goes to the
    /// graveyard and resolves; a unit asks `player` for a row. Not the turn's card.
    void playOutsideHand(GameState state, int target, int player, int turnPlayer, List<Effect> produced,
                         List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.HAND) {
            state.noteHandPlay(player, target);
        }
        switch (state.def(target).type()) {
            case SPECIAL -> {
                var to = doomed(state, target) ? Zone.BANISHED : Zone.GRAVEYARD;
                state.moveCard(target, state.owner(target), to);
                state.recordPlay(player, state.def(target).id());
                events.add(new SpecialPlayed(player, target, state.def(target).id()));
                if (has(state, target, Trigger.DEPLOY)) {
                    produced.add(new Fire(target, Trigger.DEPLOY, player, to));
                }
            }
            case UNIT, ARTIFACT -> {
                if (state.def(target).type() == CardType.ARTIFACT && script(state, target).isEmpty()) {
                    return;
                }
                int side = targetSide(state, player, target);
                var rows = new ArrayList<Row>();
                for (var row : Row.values()) {
                    if (state.zoneSize(side, row.zone()) < state.rules().rowLimit()) {
                        rows.add(row);
                    }
                }
                if (rows.isEmpty()) {
                    return;
                }
                var options = rows.stream().map(Row::ordinal).toList();
                state.setPendingChoice(new PendingChoice(player, options, target, PendingChoice.PLACE_ROW,
                        from, turnPlayer, 1, List.of(), ChoiceKind.ROW));
                state.setActivePlayer(player);
                events.add(new PlacementRequested(player, target, rows));
            }
            case STRATAGEM, LEADER_ABILITY -> {
            }
        }
    }
}
