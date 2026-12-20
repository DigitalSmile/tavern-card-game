package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CardBanished;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardKept;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.tavern.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.Chosen;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.tavern.rules.event.Event.CounterChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CreateRequested;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.event.Event.DeckSorted;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.InfusionRemoved;
import io.github.digitalsmile.tavern.rules.event.Event.Infused;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MemoryChanged;
import io.github.digitalsmile.tavern.rules.event.Event.OptionRequested;
import io.github.digitalsmile.tavern.rules.event.Event.PendingStatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.RowChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TimerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnded;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnding;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/// Turns engine events into English lines from one player's perspective — the console's
/// stand-in for the presenter. The opponent's hidden information (drawn, mulliganed
/// and face-down cards) is not revealed; consecutive draws of one player are merged into one line.
public final class EventNarrator {

    private final IntFunction<String> names;
    private final int viewer;
    /// The card the last `FacedDown` named: its `CardPlayed` hides it from the opponent (ADR 0111).
    private int faceDown = -1;

    /// @param names   card display names by card id
    /// @param viewer  player whose perspective is narrated
    public EventNarrator(IntFunction<String> names, int viewer) {
        this.names = names;
        this.viewer = viewer;
    }

    /// Lines for `events`; `state` is the state after the events (names and powers are read from it).
    public List<String> narrate(List<Event> events, GameState state) {
        var lines = new ArrayList<String>();
        var drawn = new ArrayList<String>();
        int drawer = -1;
        for (var event : events) {
            if (event instanceof CardDrawn(int player, _, int cardId)) {
                if (player != drawer) {
                    flushDraws(lines, drawer, drawn);
                    drawer = player;
                }
                drawn.add(names.apply(cardId));
                continue;
            }
            flushDraws(lines, drawer, drawn);
            drawer = -1;
            if (event instanceof FacedDown(int id)) {
                faceDown = id;
            }
            var line = line(event, state);
            if (!line.isEmpty()) {
                lines.add(line);
            }
        }
        flushDraws(lines, drawer, drawn);
        return lines;
    }

    private void flushDraws(List<String> lines, int player, List<String> drawn) {
        if (drawn.isEmpty()) {
            return;
        }
        if (player == viewer) {
            lines.add("You draw " + count(drawn.size()) + ": " + String.join(", ", drawn) + ".");
        } else {
            lines.add("Opponent draws " + count(drawn.size()) + ".");
        }
        drawn.clear();
    }

    private String line(Event event, GameState state) {
        return switch (event) {
            case CoinFlipped(int first) -> "Coin flip: " + (first == viewer ? "you go first." : "the opponent goes first.");
            case RoundStarted(int round, int first) -> "=== Round " + round + " === "
                    + (first == viewer ? "You start." : "The opponent starts.");
            case CardDrawn _ -> "";
            case DrawSkipped(int player, DrawSkipped.Reason reason) -> who(player) + " cannot draw: "
                    + (reason == DrawSkipped.Reason.HAND_FULL ? "the hand is full (extra mulligan)." : "the deck is empty.");
            case MulliganStarted(int player, int mulligans) -> mulligans == 0 ? ""
                    : player == viewer
                    ? "Mulligan: you may swap up to " + mulligans + " card(s). Use 'mull <hand#>' or 'done'."
                    : "The opponent is mulliganing.";
            case MulliganSwapped(int player, int returned, int drawnId, _, _) -> player == viewer
                    ? "You swap " + name(state, returned) + " for " + name(state, drawnId) + "."
                    : "The opponent swaps a card.";
            case MulliganEnded(int player) -> player == viewer ? "You keep your hand." : "The opponent keeps their hand.";
            case TurnStarted(int player) -> player == viewer ? "Your turn." : "";
            case CardPlayed(int player, int id, int cardId, Row row, int index) when id == faceDown ->
                    (player == viewer ? "You play " + names.apply(cardId) : "The opponent plays a card") + " face down to "
                    + (row == Row.MELEE ? "Melee" : "Ranged") + ", position " + (index + 1) + ".";
            case CardPlayed(int player, int id, int cardId, Row row, int index) -> who(player) + " play"
                    + (player == viewer ? "" : "s") + " " + names.apply(cardId) + " (" + state.def(id).power() + ") to "
                    + (row == Row.MELEE ? "Melee" : "Ranged") + ", position " + (index + 1) + ".";
            case FacedDown _ -> "";
            case CardFlipped(_, int cardId) -> names.apply(cardId) + " flips face up.";
            case SpecialPlayed(int player, _, int cardId) -> who(player) + " play" + (player == viewer ? "" : "s")
                    + " " + names.apply(cardId) + ".";
            case OrderUsed(int player, int id, _) -> who(player) + " use" + (player == viewer ? "" : "s")
                    + " the order of " + name(state, id) + ".";
            case ChoiceRequested(int player, _, List<Integer> options) -> player == viewer
                    ? "Choose a target with 'choose <n>': " + numbered(state, options) + "."
                    : "The opponent is choosing a target.";
            case Chosen(_, int source, int selection) when selection == PendingChoice.DECLINE ->
                    name(state, source) + ": nothing chosen.";
            case Chosen(_, int source, int selection) -> name(state, source) + " targets " + name(state, selection) + ".";
            case OptionRequested(int player, int source, _) -> player == viewer
                    ? name(state, source) + ": answer with 'choose <n>': 1) yes, 2) no."
                    : "The opponent is deciding.";
            case DeckShuffled(int player) -> (player == viewer ? "Your" : "The opponent's") + " deck is shuffled.";
            case PendingStatusChanged(int id, Status status, boolean gained) -> state.owner(id) == viewer
                    ? name(state, id) + (gained ? " will enter with " : " no longer enters with ")
                    + status.name().charAt(0) + status.name().substring(1).toLowerCase(Locale.ROOT) + "."
                    : "";
            case MemoryChanged _ -> "";
            case RowChoiceRequested(int player, int source, List<Integer> rows) -> player == viewer
                    ? name(state, source) + ": choose a row with 'choose <n>': " + rowRefs(rows) + "."
                    : "The opponent is choosing a row.";
            case CreateRequested(int player, int source, List<Integer> cardIds) -> player == viewer
                    ? name(state, source) + " creates a card; pick one with 'choose <n>': " + offers(cardIds) + "."
                    : "The opponent is creating a card.";
            case CardCreated(int _, int cardId, int player, Zone zone) -> who(player) + " create"
                    + (player == viewer ? "" : "s") + " " + (player != viewer && hidden(zone) ? "a card" : names.apply(cardId))
                    + ".";
            case PlacementRequested(int player, int id, List<Row> rows) -> player == viewer
                    ? "Choose a row for " + name(state, id) + ": " + rowOptions(rows) + "."
                    : "The opponent places a card from their deck.";
            case ShuffledIntoDeck(int id, int owner) -> name(state, id) + " is shuffled into "
                    + (owner == viewer ? "your" : "the opponent's") + " deck.";
            case DeckSorted(int player) -> (player == viewer ? "Your" : "The opponent's") + " deck is sorted by cost.";
            case StatusChanged(int id, Status status, boolean gained) -> name(state, id) + (gained ? " gains " : " loses ")
                    + status.name().charAt(0) + status.name().substring(1).toLowerCase(Locale.ROOT) + ".";
            case CardDestroyed(int id, _, _) -> name(state, id) + " is destroyed.";
            case CardSpawned(_, int cardId, int side, Row row, _) -> names.apply(cardId) + " appears on "
                    + (side == viewer ? "your " : "the opponent's ") + (row == Row.MELEE ? "Melee" : "Ranged") + " row.";
            case PowerChanged(int id, int before, int after, PowerChangeCause cause, _) when cause == PowerChangeCause.DAMAGE ->
                    name(state, id) + " takes " + (before - after) + " damage (" + after + ").";
            case PowerChanged(int id, int before, int after, PowerChangeCause cause, _) when cause == PowerChangeCause.BOOST ->
                    name(state, id) + " is boosted by " + (after - before) + " (" + after + ").";
            case PowerChanged(int id, _, int after, PowerChangeCause cause, _) when cause == PowerChangeCause.SET ->
                    name(state, id) + "'s power becomes " + after + ".";
            case PowerChanged(int id, _, int after, PowerChangeCause cause, _) when cause == PowerChangeCause.HEAL ->
                    name(state, id) + " is healed (" + after + ").";
            case VitalityChanged(int id, int before, int after) when Math.abs(after) > Math.abs(before) ->
                    name(state, id) + (after > 0 ? " gains Vitality (" + after + ")." : " bleeds (" + -after + ").");
            case VitalityChanged _ -> "";
            case CooldownChanged(int id, _, int after) -> name(state, id) + "'s cooldown is now " + after + ".";
            case CardTransformed(_, int before, int after) -> names.apply(before) + " transforms into "
                    + names.apply(after) + ".";
            case ChargesChanged(int id, int before, int after) -> name(state, id) + " gains " + (after - before)
                    + " charge(s) (" + after + ").";
            case CardSummoned(_, int cardId, int side, Row row, _) -> names.apply(cardId) + " is summoned to "
                    + (side == viewer ? "your " : "the opponent's ") + (row == Row.MELEE ? "Melee" : "Ranged") + " row.";
            case CardKept(int id, _, _) -> name(state, id) + " stays on the board (Resilience).";
            case CardMoved(_, _, Zone from, _, Zone to, _) when from.isRow() && to == Zone.GRAVEYARD -> "";
            case CardMoved(int id, _, _, _, Zone to, _) when to == Zone.BANISHED ->
                    name(state, id) + " is banished.";
            case CardMoved(int id, _, Zone from, int toSide, Zone to, _) ->
                    name(state, id) + " moves from " + from + " to " + who(toSide).toLowerCase(Locale.ROOT) + " " + to + ".";
            case RowEffectSpawned(int side, Row row, RowEffect effect, int turns) -> effectName(effect) + " covers "
                    + rowName(side, row) + " for " + turns + " turn(s).";
            case RowEffectTriggered(int side, Row row, RowEffect effect, int left) -> effectName(effect) + " strikes "
                    + rowName(side, row) + (left > 0 ? " (" + left + " turn(s) left)." : ".");
            case RowEffectEnded(int side, Row row, RowEffect effect) -> effectName(effect) + " on " + rowName(side, row)
                    + " ends.";
            case CardsSwapped(int first, int second) -> name(state, first) + " and " + name(state, second)
                    + " swap places.";
            case CardPutInDeck(int id, int owner, Zone from, boolean top) -> (owner == viewer || from.isRow()
                    || from == Zone.GRAVEYARD ? name(state, id) : "A card") + " goes to the " + (top ? "top" : "bottom")
                    + " of " + (owner == viewer ? "your" : "the opponent's") + " deck.";
            case TimerChanged(int id, _, int after) -> name(state, id) + "'s timer is now " + after + ".";
            case CounterChanged(int id, _, int after) -> name(state, id) + "'s counter is now " + after + ".";
            case PatienceTriggered(int id, _, int after) -> name(state, id) + "'s Patience grows to " + after + ".";
            case Infused(int id, _) -> name(state, id) + " is Infused.";
            case CategoryAdded(int id, String category) -> name(state, id) + " becomes a " + category + ".";
            case InfusionRemoved(int id) -> name(state, id) + " loses its infusions.";
            case CardRevealed(_, int cardId, int owner) -> "Revealed from " + (owner == viewer ? "your" : "the opponent's")
                    + " cards: " + names.apply(cardId) + ".";
            case MarkedDoomed(int id) -> name(state, id) + " becomes Doomed.";
            case PowerChanged _, ArmorChanged _, TurnEnded _, AbilityTriggered _, CooldownTicked _, TurnEnding _,
                 CardBanished _ -> "";
            case RowEffectChanged(int side, Row row, RowEffect effect, _, int after) -> effectName(effect) + " on "
                    + rowName(side, row) + " now lasts " + after + " more turn(s).";
            case Passed(int player, boolean automatic) -> automatic
                    ? who(player) + (player == viewer ? " have" : " has") + " no cards left and pass"
                    + (player == viewer ? "." : "es.")
                    : who(player) + " pass" + (player == viewer ? "." : "es.");
            case RoundEnded(int round, int score0, int score1, Outcome outcome, int wins0, int wins1) ->
                    "Round " + round + " over: you " + (viewer == 0 ? score0 : score1) + ", opponent "
                            + (viewer == 0 ? score1 : score0) + ". " + roundVerdict(outcome)
                            + " Rounds won: you " + (viewer == 0 ? wins0 : wins1)
                            + ", opponent " + (viewer == 0 ? wins1 : wins0) + ".";
            case Conceded(int player) -> player == viewer ? "You concede the match." : "The opponent concedes the match.";
            case MatchEnded(Outcome result, _, _) -> "*** Match over: " + matchVerdict(result) + " ***";
        };
    }

    /// `Frost`, `Dragon's Dream`, … for a row effect.
    static String effectName(RowEffect effect) {
        return switch (effect) {
            case FROST -> "Frost";
            case FOG -> "Fog";
            case RAIN -> "Rain";
            case STORM -> "Storm";
            case CATACLYSM -> "Cataclysm";
            case DRAGONS_DREAM -> "Dragon's Dream";
            case BLOOD_MOON -> "Blood Moon";
        };
    }

    private String rowName(int side, Row row) {
        return (side == viewer ? "your " : "the opponent's ") + (row == Row.MELEE ? "Melee" : "Ranged") + " row";
    }

    private static String rowOptions(List<Row> rows) {
        var items = new ArrayList<String>();
        for (int i = 0; i < rows.size(); i++) {
            items.add("'choose " + (i + 1) + "' " + (rows.get(i) == Row.MELEE ? "Melee" : "Ranged"));
        }
        return String.join(", ", items);
    }

    private String rowRefs(List<Integer> codes) {
        var items = new ArrayList<String>();
        for (int i = 0; i < codes.size(); i++) {
            items.add((i + 1) + ") " + rowLabel(codes.get(i), viewer));
        }
        return String.join(", ", items);
    }

    /// `your Melee` / `the opponent's Ranged` for a row choice option.
    static String rowLabel(int code, int viewer) {
        var ref = RowRef.of(code);
        return (ref.side() == viewer ? "your " : "the opponent's ") + (ref.row() == Row.MELEE ? "Melee" : "Ranged");
    }

    private String offers(List<Integer> cardIds) {
        var items = new ArrayList<String>();
        for (int i = 0; i < cardIds.size(); i++) {
            items.add((i + 1) + ") " + names.apply(cardIds.get(i)));
        }
        return String.join(", ", items);
    }

    private String numbered(GameState state, List<Integer> options) {
        var items = new ArrayList<String>();
        for (int i = 0; i < options.size(); i++) {
            int id = options.get(i);
            items.add((i + 1) + ") " + (id == PendingChoice.DECLINE ? "none" : name(state, id) + " " + state.power(id)));
        }
        return String.join(", ", items);
    }

    /// Zones whose cards the opponent doesn't see.
    private static boolean hidden(Zone zone) {
        return zone == Zone.HAND || zone == Zone.DECK;
    }

    private String who(int player) {
        return player == viewer ? "You" : "The opponent";
    }

    private String name(GameState state, int id) {
        return names.apply(state.def(id).id());
    }

    private String roundVerdict(Outcome outcome) {
        if (outcome.isDraw()) {
            return "The round is tied.";
        }
        return outcome.winner() == viewer ? "You win the round." : "The opponent wins the round.";
    }

    private String matchVerdict(Outcome result) {
        if (result.isDraw()) {
            return "it's a draw.";
        }
        return result.winner() == viewer ? "you win!" : "the opponent wins.";
    }

    private static String count(int n) {
        return n == 1 ? "1 card" : n + " cards";
    }
}
