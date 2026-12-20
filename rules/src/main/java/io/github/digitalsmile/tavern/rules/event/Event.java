package io.github.digitalsmile.tavern.rules.event;

import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Objects;

/// Fine-grained record of what happened while the engine applied an action (plan section 4.1).
///
/// The engine resolves rules instantly and returns the events in order; the presenter replays
/// them as animation clips, the console prints them. Events carry everything a view needs
/// without reading the state, including hidden information (drawn card ids): hiding the
/// opponent's cards is the view's job.
public sealed interface Event {

    /// The coin flip decided who starts round 1 and gets the stratagem.
    record CoinFlipped(int firstPlayer) implements Event {
    }

    /// A round began; `firstPlayer` mulligans first and takes the first turn.
    record RoundStarted(int round, int firstPlayer) implements Event {
    }

    /// The top card of `player`'s deck went to the end of the hand.
    record CardDrawn(int player, int instanceId, int cardId) implements Event {
    }

    /// A draw did not happen.
    record DrawSkipped(int player, Reason reason) implements Event {

        public DrawSkipped {
            Objects.requireNonNull(reason, "reason");
        }

        /// Why the card was not drawn.
        public enum Reason {
            /// The hand was at the limit; the card stays in the deck (worth an extra mulligan at round start).
            HAND_FULL,
            /// No cards left in the deck.
            DECK_EMPTY
        }
    }

    /// `player` starts mulliganing with `mulligans` available.
    record MulliganStarted(int player, int mulligans) implements Event {
    }

    /// A hand card was returned to the deck and replaced at the same hand position.
    ///
    /// @param player             mulliganing player
    /// @param returnedInstanceId card put back into the deck (at a random position)
    /// @param drawnInstanceId    replacement now at `handIndex`
    /// @param handIndex          hand position of both cards
    /// @param mulligansLeft      mulligans remaining afterwards
    record MulliganSwapped(int player, int returnedInstanceId, int drawnInstanceId, int handIndex,
                           int mulligansLeft) implements Event {
    }

    /// `player` finished mulliganing (by choice or because none were left).
    record MulliganEnded(int player) implements Event {
    }

    /// `player`'s turn began.
    record TurnStarted(int player) implements Event {
    }

    /// `player`'s deck was sorted by provision cost (highest on top).
    record DeckSorted(int player) implements Event {
    }

    /// `player`'s deck was shuffled by an effect.
    record DeckShuffled(int player) implements Event {
    }

    /// `player` must answer `source`'s yes/no question (options 1 = yes, 0 = no).
    record OptionRequested(int player, int source, List<Integer> options) implements Event {

        public OptionRequested {
            options = List.copyOf(options);
        }
    }

    /// A card off the board gained or lost a status it will carry onto the board (a Lock in the hand).
    record PendingStatusChanged(int instanceId, Status status, boolean gained) implements Event {

        public PendingStatusChanged {
            Objects.requireNonNull(status, "status");
        }
    }

    /// `holder` started or stopped remembering `card`.
    record MemoryChanged(int holder, int card, boolean remembered) implements Event {
    }

    /// A card went from the hand to a row of the player's side.
    record CardPlayed(int player, int instanceId, int cardId, Row row, int index) implements Event {

        public CardPlayed {
            Objects.requireNonNull(row, "row");
        }
    }

    /// A card changed zones outside of a play, draw or mulligan (board to graveyard or banished,
    /// a move between rows).
    record CardMoved(int instanceId, int fromSide, Zone from, int toSide, Zone to, int toIndex) implements Event {

        public CardMoved {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }
    }

    /// The power of a card changed. `source` is the instance whose ability boosted or damaged it, `-1`
    /// for none (Vitality, Bleeding, row effects, a reset) and for the other causes (ADR 0031).
    record PowerChanged(int instanceId, int oldPower, int newPower, PowerChangeCause cause, int source)
            implements Event {

        public PowerChanged {
            Objects.requireNonNull(cause, "cause");
        }

        /// A change without a source.
        public PowerChanged(int instanceId, int oldPower, int newPower, PowerChangeCause cause) {
            this(instanceId, oldPower, newPower, cause, -1);
        }
    }

    /// The armor of a card changed.
    record ArmorChanged(int instanceId, int oldArmor, int newArmor, PowerChangeCause cause) implements Event {

        public ArmorChanged {
            Objects.requireNonNull(cause, "cause");
        }
    }

    /// A special card was played from the hand; it is already in the graveyard (or banished) while
    /// its effect resolves.
    record SpecialPlayed(int player, int instanceId, int cardId) implements Event {
    }

    /// `player` activated the Order of a board unit; `chargesLeft` is -1 for unlimited.
    record OrderUsed(int player, int instanceId, int chargesLeft) implements Event {
    }

    /// A card's ability started resolving.
    record AbilityTriggered(int instanceId, Trigger trigger) implements Event {

        public AbilityTriggered {
            Objects.requireNonNull(trigger, "trigger");
        }
    }

    /// An ability waits for `player` to pick one of `options` (usually instance ids).
    record ChoiceRequested(int player, int source, List<Integer> options) implements Event {

        public ChoiceRequested {
            options = List.copyOf(options);
        }
    }

    /// A unit played from the deck waits for `player` to pick its row (options are the rows with room).
    record PlacementRequested(int player, int instanceId, List<Row> rows) implements Event {

        public PlacementRequested {
            rows = List.copyOf(rows);
        }
    }

    /// A card was shuffled into its owner's deck.
    record ShuffledIntoDeck(int instanceId, int owner) implements Event {
    }

    /// `player` answered the pending choice of `source`'s ability (not emitted for a placement:
    /// the `CardPlayed` that follows tells the row).
    record Chosen(int player, int source, int selection) implements Event {
    }

    /// A unit gained (`gained`) or lost a status.
    record StatusChanged(int instanceId, Status status, boolean gained) implements Event {

        public StatusChanged {
            Objects.requireNonNull(status, "status");
        }
    }

    /// A board unit was destroyed; a [CardMoved] to the graveyard (or banished zone) follows.
    record CardDestroyed(int instanceId, int side, Zone from) implements Event {

        public CardDestroyed {
            Objects.requireNonNull(from, "from");
        }
    }

    /// A new card instance appeared on a row (spawned, not played).
    record CardSpawned(int instanceId, int cardId, int side, Row row, int index) implements Event {

        public CardSpawned {
            Objects.requireNonNull(row, "row");
        }
    }

    /// An ability asks `player` to pick a row; the options are [RowRef] codes.
    record RowChoiceRequested(int player, int source, List<Integer> rows) implements Event {

        public RowChoiceRequested {
            rows = List.copyOf(rows);
        }
    }

    /// A Create effect offers `player` these card ids; the answer is a `Choose` with one of them.
    record CreateRequested(int player, int source, List<Integer> cardIds) implements Event {

        public CreateRequested {
            cardIds = List.copyOf(cardIds);
        }
    }

    /// A new instance of `cardId` was created for `player` in `zone` of their side: the hand or the
    /// deck, or banished, from where it is played next or stays out of the game.
    record CardCreated(int instanceId, int cardId, int player, Zone zone) implements Event {

        public CardCreated {
            Objects.requireNonNull(zone, "zone");
        }
    }

    /// The cooldown of a board card's Order changed through an effect.
    record CooldownChanged(int instanceId, int oldCooldown, int newCooldown) implements Event {
    }

    /// An instance became another card (`Transform`).
    record CardTransformed(int instanceId, int oldCardId, int newCardId) implements Event {
    }

    /// A card's counter changed through an effect (Counter removed, Scenario chapter reached, …).
    record CounterChanged(int instanceId, int oldValue, int newValue) implements Event {
    }

    /// `Patience`: at the end of its controller's turn, with its Order unused, the unit's value grew.
    record PatienceTriggered(int instanceId, int oldValue, int newValue) implements Event {
    }

    /// A card gained an infused ability (`Infuse`).
    record Infused(int instanceId, int infusion) implements Event {
    }

    /// A card gained a category through an infusion.
    record CategoryAdded(int instanceId, String category) implements Event {

        public CategoryAdded {
            Objects.requireNonNull(category, "category");
        }
    }

    /// A card lost its Infused status (Purify): its infused abilities and added categories.
    record InfusionRemoved(int instanceId) implements Event {
    }

    /// The Order charges of a board card changed through an effect (not by using the Order).
    record ChargesChanged(int instanceId, int oldCharges, int newCharges) implements Event {
    }

    /// Vitality (positive) or Bleeding (negative) turns of a unit changed.
    record VitalityChanged(int instanceId, int oldTurns, int newTurns) implements Event {
    }

    /// A deck card was summoned onto a row (not played).
    record CardSummoned(int instanceId, int cardId, int side, Row row, int index) implements Event {

        public CardSummoned {
            Objects.requireNonNull(row, "row");
        }
    }

    /// A Resilient unit stayed on the board at the end of the round (it lost Resilience).
    record CardKept(int instanceId, int side, Zone zone) implements Event {

        public CardKept {
            Objects.requireNonNull(zone, "zone");
        }
    }

    /// A row effect was put on `row` of `side` for `turns` turns (replacing any other).
    record RowEffectSpawned(int side, Row row, RowEffect effect, int turns) implements Event {

        public RowEffectSpawned {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
        }
    }

    /// The row effect on `row` of `side` acted at the start of its owner's turn; `turnsLeft` after it.
    record RowEffectTriggered(int side, Row row, RowEffect effect, int turnsLeft) implements Event {

        public RowEffectTriggered {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
        }
    }

    /// The row effect on `row` of `side` ran out, was replaced or was cleared at round end.
    record RowEffectEnded(int side, Row row, RowEffect effect) implements Event {

        public RowEffectEnded {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
        }
    }

    /// Two board cards traded places.
    record CardsSwapped(int first, int second) implements Event {
    }

    /// A card went from `from` to the top (`top`) or bottom of its owner's deck.
    record CardPutInDeck(int instanceId, int owner, Zone from, boolean top) implements Event {

        public CardPutInDeck {
            Objects.requireNonNull(from, "from");
        }
    }

    /// The Timer of a board unit was set by an effect (not its own countdown).
    record TimerChanged(int instanceId, int oldTurns, int newTurns) implements Event {
    }

    /// A card was shown to both players; it stays where it is.
    record CardRevealed(int instanceId, int cardId, int owner) implements Event {
    }

    /// An Order cooldown went down by itself at the start of its owner's turn.
    record CooldownTicked(int instanceId, int oldCooldown, int newCooldown) implements Event {
    }

    /// A card off the board was given Doomed: it will be banished instead of going to the graveyard.
    record MarkedDoomed(int instanceId) implements Event {
    }

    /// `player` passed for the rest of the round; `automatic` when forced by an empty hand.
    record Passed(int player, boolean automatic) implements Event {
    }

    /// `player`'s turn is ending: its turn-end effects resolve next. The engine only hands it to the
    /// reactions (`TURN_ENDED`); it is not in the events an action returns.
    record TurnEnding(int player) implements Event {
    }

    /// `player`'s turn ended.
    record TurnEnded(int player) implements Event {
    }

    /// A board card was Banished by an effect (reaction `UNIT_BANISHED`); a `CardMoved` follows.
    record CardBanished(int instanceId, int side, Zone from) implements Event {

        public CardBanished {
            Objects.requireNonNull(from, "from");
        }
    }

    /// The duration of the row effect on `row` of `side` changed from `oldTurns` to `newTurns` (at 0
    /// it ends, `RowEffectEnded` follows).
    record RowEffectChanged(int side, Row row, RowEffect effect, int oldTurns, int newTurns) implements Event {

        public RowEffectChanged {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
        }
    }

    /// `Ambush` (ADR 0111): the hand card about to be played lies face down; the `CardPlayed` that follows
    /// puts it on its row, where only its controller knows which card it is.
    record FacedDown(int instanceId) implements Event {
    }

    /// A face-down board card turned face up (its Ambush or Spring triggered, or an effect changed it):
    /// from now on both players see `cardId`.
    record CardFlipped(int instanceId, int cardId) implements Event {
    }

    /// Both players passed; the round was scored.
    ///
    /// @param outcome      round result by score; a draw counts as a win for both under the standard rules
    /// @param roundWins0   round wins of player 0 after this round
    /// @param roundWins1   round wins of player 1 after this round
    record RoundEnded(int round, int score0, int score1, Outcome outcome, int roundWins0, int roundWins1)
            implements Event {

        public RoundEnded {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /// `player` conceded the match (ADR 0095): it ends at once, a [MatchEnded] for the other player
    /// follows.
    record Conceded(int player) implements Event {
    }

    /// The match is over.
    record MatchEnded(Outcome result, int roundWins0, int roundWins1) implements Event {

        public MatchEnded {
            Objects.requireNonNull(result, "result");
        }
    }
}
