package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardBanished;
import io.github.digitalsmile.gwent.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CardSpawned;
import io.github.digitalsmile.gwent.rules.event.Event.CardSummoned;
import io.github.digitalsmile.gwent.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.MatchEnded;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.gwent.rules.event.Event.OrderUsed;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RoundStarted;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.StatusChanged;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Outcome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.IntFunction;

/// The match log of the HUD (ADR 0043): one short line per event the human should notice, from
/// their seat. Hidden information stays hidden: the opponent's mulligans and draws say nothing.
public final class EventLines {

    private EventLines() {
    }

    /// The lines of `events`, in order, read against `state` after them.
    public static List<String> of(List<Event> events, GameState state, int viewer, IntFunction<String> names) {
        var lines = new ArrayList<String>();
        for (var event : events) {
            line(event, state, viewer, names).ifPresent(lines::add);
        }
        return lines;
    }

    static Optional<String> line(Event event, GameState state, int viewer, IntFunction<String> names) {
        return Optional.ofNullable(switch (event) {
            case CoinFlipped(int first) -> first == viewer ? "You go first." : "The opponent goes first.";
            case RoundStarted(int round, int _) -> "Round " + round + ".";
            case MulliganSwapped(int player, int _, int _, int _, int _) -> player == viewer ? "You swap a card." : null;
            case CardPlayed(int player, int _, int cardId, var row, int _) ->
                    who(player, viewer, "play", "plays") + " " + names.apply(cardId) + " on "
                            + (player == viewer ? "your " : "their ") + row.name().toLowerCase(Locale.ROOT) + " row.";
            case SpecialPlayed(int player, int _, int cardId) ->
                    who(player, viewer, "play", "plays") + " " + names.apply(cardId) + ".";
            case OrderUsed(int player, int id, int _) ->
                    who(player, viewer, "use", "uses") + " the order of " + name(state, id, names) + ".";
            case PowerChanged(int id, int before, int after, var cause, int _) when before != after ->
                    name(state, id, names) + " " + before + " → " + after + " (" + cause.name().toLowerCase(Locale.ROOT) + ").";
            case StatusChanged(int id, var status, boolean gained) ->
                    name(state, id, names) + (gained ? " gains " : " loses ") + status.name().toLowerCase(Locale.ROOT) + ".";
            case CardDestroyed(int id, int _, var _) -> name(state, id, names) + " is destroyed.";
            case CardBanished(int id, int _, var _) -> name(state, id, names) + " is banished.";
            case CardSpawned(int _, int cardId, int side, var _, int _) ->
                    names.apply(cardId) + " appears on " + (side == viewer ? "your" : "their") + " side.";
            case CardSummoned(int _, int cardId, int side, var _, int _) ->
                    names.apply(cardId) + " is summoned to " + (side == viewer ? "your" : "their") + " side.";
            case Passed(int player, boolean _) -> player == viewer ? "You pass." : "The opponent passes.";
            case RoundEnded(int round, int score0, int score1, var outcome, int _, int _) ->
                    "Round " + round + ": you " + (viewer == 0 ? score0 : score1) + ", opponent "
                            + (viewer == 0 ? score1 : score0) + " — " + verdict(outcome, viewer, "the round") + ".";
            case MatchEnded(var result, int _, int _) -> verdict(result, viewer, "the match") + "!";
            default -> null;
        });
    }

    /// `You win the round`, `The opponent wins the round` or `The round is a draw`.
    public static String verdict(Outcome outcome, int viewer, String what) {
        if (outcome.isDraw()) {
            return capitalise(what) + " is a draw";
        }
        return outcome.winner() == viewer ? "You win " + what : "The opponent wins " + what;
    }

    private static String who(int player, int viewer, String mine, String theirs) {
        return player == viewer ? "You " + mine : "The opponent " + theirs;
    }

    private static String name(GameState state, int id, IntFunction<String> names) {
        return id >= 0 && id < state.instanceCount() ? names.apply(state.def(id).id()) : "a card";
    }

    private static String capitalise(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
