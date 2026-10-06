package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

/// Builds the [MatchStatus] of a state for the human at `viewer` (ADR 0043).
public final class MatchStatusBuilder {

    /// How many log lines the HUD keeps.
    public static final int LOG_LINES = 8;

    private MatchStatusBuilder() {
    }

    /// @param legal    legal actions of the player to act
    /// @param selected the hand card picked up, if any
    /// @param hovered  the hovered card's view, if any
    /// @param log      every log line so far
    /// @param message  why the last click did nothing
    public static MatchStatus of(GameState state, int viewer, List<Action> legal, CardNames names,
                                 OptionalInt selected, Optional<CardView> hovered, List<String> log,
                                 Optional<String> message) {
        boolean mine = !state.isOver() && state.activePlayer() == viewer;
        var commands = new ArrayList<Command>();
        var options = new ArrayList<Command>();
        Optional<String> question = Optional.empty();
        if (mine) {
            for (var action : legal) {
                switch (action) {
                    case EndMulligan _ -> commands.add(new Command("Done", action));
                    case Pass _ -> commands.add(new Command("Pass", action));
                    case EndTurn _ -> commands.add(new Command("End turn", action));
                    case UseLeader _ -> commands.add(new Command("Leader: " + leaderName(state, viewer, names), action));
                    case Choose(var selection) -> options.add(new Command(
                            option(state, viewer, state.pendingChoice().orElseThrow(), selection.getFirst(), names), action));
                    default -> {
                    }
                }
            }
            question = state.pendingChoice().map(choice -> question(state, choice, names));
        }
        var result = result(state, viewer);
        return new MatchStatus(state.round(), prompt(state, viewer, legal, names, selected, question), commands, question, options, hovered.map(MatchStatusBuilder::describe).orElse(List.of()),
                log.subList(Math.max(0, log.size() - LOG_LINES), log.size()), message, result);
    }

    /// The result screen of a finished match; empty while it goes on.
    static Optional<MatchResult> result(GameState state, int viewer) {
        return state.result().map(outcome -> {
            var verdict = outcome.isDraw() ? MatchResult.Verdict.DRAW
                    : outcome.winner() == viewer ? MatchResult.Verdict.VICTORY : MatchResult.Verdict.DEFEAT;
            var rounds = new ArrayList<MatchResult.RoundScore>();
            for (int round = 1; round <= state.round(); round++) {
                rounds.add(new MatchResult.RoundScore(round, state.roundScore(round, viewer), state.roundScore(round, 1 - viewer)));
            }
            return new MatchResult(verdict, EventLines.verdict(outcome, viewer, "the match"), rounds,
                    state.roundWins(viewer), state.roundWins(1 - viewer));
        });
    }

    static String prompt(GameState state, int viewer, List<Action> legal, CardNames names, OptionalInt selected,
                         Optional<String> question) {
        if (state.isOver()) {
            return state.result().map(outcome -> EventLines.verdict(outcome, viewer, "the match") + ".").orElse("");
        }
        if (state.activePlayer() != viewer) {
            return state.phase() == Phase.MULLIGAN ? "The opponent is mulliganing…" : "The opponent is thinking…";
        }
        if (state.phase() == Phase.MULLIGAN) {
            return "Mulligan: click a card to swap it (" + state.mulligansLeft(viewer) + " left), then press Done.";
        }
        if (question.isPresent()) {
            return question.get();
        }
        if (selected.isPresent()) {
            var def = state.def(selected.getAsInt());
            var name = names.name().apply(def.id());
            return def.type() == CardType.SPECIAL
                    ? "Click the board to play " + name + ", or another card to change your mind."
                    : "Click a row to play " + name + ", or the card again to put it back.";
        }
        return legal.stream().anyMatch(a -> a instanceof EndTurn)
                ? "You have played a card: use orders, or end your turn."
                : "Your turn: pick up a card from your hand, use an order, or pass.";
    }

    static String question(GameState state, PendingChoice choice, CardNames names) {
        var source = choice.source() >= 0 && choice.source() < state.instanceCount()
                ? names.name().apply(state.def(choice.source()).id()) + ": " : "";
        var what = switch (choice.kind()) {
            case TARGET -> choice.remaining() > 1 ? "choose a target (" + choice.remaining() + " left)" : "choose a target";
            case ROW -> "choose a row";
            case CARD -> "choose a card to create";
            case OPTION -> "yes or no?";
        };
        return source + what + ".";
    }

    /// The label of one option of `choice`.
    static String option(GameState state, int viewer, PendingChoice choice, int option, CardNames names) {
        if (option == PendingChoice.DECLINE && choice.kind() == ChoiceKind.TARGET) {
            return "Skip";
        }
        return switch (choice.kind()) {
            case TARGET -> names.name().apply(state.def(option).id()) + " (" + where(state, viewer, option) + ")";
            case ROW -> choice.placement() ? rowName(Row.values()[option])
                    : (RowRef.of(option).side() == viewer ? "Your " : "Enemy ") + rowName(RowRef.of(option).row()).toLowerCase(Locale.ROOT);
            case CARD -> names.name().apply(option);
            case OPTION -> option == 1 ? "Yes" : "No";
        };
    }

    static String where(GameState state, int viewer, int id) {
        var whose = state.sideOf(id) == viewer ? "your " : "enemy ";
        return whose + switch (state.zoneOf(id)) {
            case DECK -> "deck";
            case HAND -> "hand";
            case MELEE -> "melee";
            case RANGED -> "ranged";
            case GRAVEYARD -> "graveyard";
            case BANISHED -> "banished";
            case COMMAND -> "leader";
        };
    }

    static List<String> describe(CardView view) {
        if (view.hidden()) {
            return List.of("A card in the opponent's hand");
        }
        var card = view.card().orElseThrow();
        var lines = new ArrayList<String>();
        lines.add(card.name());
        var def = card.def();
        var stats = new StringBuilder(def.type().name().toLowerCase(Locale.ROOT).replace('_', ' '));
        if (def.type() == CardType.UNIT) {
            stats.append(" · power ").append(card.power());
            if (card.power() != def.power()) {
                stats.append(" (base ").append(def.power()).append(')');
            }
        }
        if (card.armor() > 0) {
            stats.append(" · armor ").append(card.armor());
        }
        if (card.charges() > 0) {
            stats.append(" · charges ").append(card.charges());
        }
        if (card.cooldown() > 0) {
            stats.append(" · cooldown ").append(card.cooldown());
        }
        stats.append(" · provision ").append(def.provision());
        lines.add(stats.toString());
        if (!card.statuses().isEmpty()) {
            lines.add("Status: " + String.join(", ", card.statuses()));
        }
        if (!card.ability().isBlank()) {
            lines.add(card.ability());
        }
        return lines;
    }

    private static String leaderName(GameState state, int viewer, CardNames names) {
        int leader = state.leaderInstance(viewer);
        return leader < 0 ? "ability" : names.name().apply(state.def(leader).id());
    }

    private static String rowName(Row row) {
        return row == Row.MELEE ? "Melee" : "Ranged";
    }
}
