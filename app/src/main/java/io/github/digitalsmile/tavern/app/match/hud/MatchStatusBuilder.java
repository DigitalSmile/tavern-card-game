package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Phrase;
import io.github.digitalsmile.tavern.host.view.Question;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/// Builds the [MatchStatus] of a state for the human at `viewer` (ADR 0043), in the language of its
/// [Lexicon] (ADR 0048).
public final class MatchStatusBuilder {

    /// How many log lines the HUD keeps.
    public static final int LOG_LINES = 8;

    private MatchStatusBuilder() {
    }

    /// @param legal    legal actions of the player to act
    /// @param selected the hand card picked up, if any
    /// @param log      every log line so far
    /// @param message  why the last click did nothing
    /// @param watching whether agents play both Seats
    public static MatchStatus of(Snapshot state, int viewer, List<Action> legal, Lexicon lexicon,
                                 OptionalInt selected, List<Phrase> log,
                                 Optional<Phrase> message, boolean watching) {
        boolean mine = !watching && !state.isOver() && state.activePlayer() == viewer;
        var commands = new ArrayList<Command>();
        Optional<String> question = Optional.empty();
        if (mine) {
            for (var action : legal) {
                switch (action) {
                    case EndMulligan _ -> commands.add(new Command(lexicon.get(MatchMsg.COMMAND_DONE), action));
                    case Pass _ -> commands.add(new Command(lexicon.get(MatchMsg.COMMAND_PASS), action));
                    case EndTurn _ -> commands.add(new Command(lexicon.get(MatchMsg.COMMAND_END_TURN), action));
                    case UseLeader _ -> commands.add(new Command(
                            lexicon.get(MatchMsg.COMMAND_LEADER, leaderName(state, viewer, lexicon)), action));
                    case Choose(var selection) when selection.getFirst() == PendingChoice.DECLINE
                            && onTable(state.pendingChoice().orElseThrow()) ->
                            commands.add(new Command(lexicon.get(MatchMsg.OPTION_SKIP), action));
                    default -> {
                    }
                }
            }
            question = state.pendingChoice().map(choice -> question(state, choice, lexicon));
        }
        var result = result(state, viewer, lexicon);
        var lines = log.subList(Math.max(0, log.size() - LOG_LINES), log.size()).stream().map(lexicon::say).toList();
        var prompt = watching && !state.isOver() ? lexicon.get(MatchMsg.PROMPT_WATCHING)
                : prompt(state, viewer, legal, lexicon, selected, question);
        return new MatchStatus(state.round(), prompt, commands, lines, message.map(lexicon::say), result);
    }

    /// The result screen of a finished match; empty while it goes on.
    static Optional<MatchResult> result(Snapshot state, int viewer, Lexicon lexicon) {
        return state.result().map(outcome -> {
            var verdict = outcome.isDraw() ? MatchResult.Verdict.DRAW
                    : outcome.winner() == viewer ? MatchResult.Verdict.VICTORY : MatchResult.Verdict.DEFEAT;
            var rounds = new ArrayList<MatchResult.RoundScore>();
            for (int round = 1; round <= state.round(); round++) {
                rounds.add(new MatchResult.RoundScore(round, state.roundScore(round, viewer), state.roundScore(round, 1 - viewer)));
            }
            return new MatchResult(verdict, lexicon.get(EventLines.matchVerdict(outcome, viewer)), rounds,
                    state.roundWins(viewer), state.roundWins(1 - viewer));
        });
    }

    static String prompt(Snapshot state, int viewer, List<Action> legal, Lexicon lexicon, OptionalInt selected,
                         Optional<String> question) {
        if (state.isOver()) {
            return state.result()
                    .map(outcome -> lexicon.get(MatchMsg.PROMPT_MATCH_OVER, lexicon.get(EventLines.matchVerdict(outcome, viewer))))
                    .orElse("");
        }
        if (state.activePlayer() != viewer) {
            return lexicon.get(state.phase() == Phase.MULLIGAN ? MatchMsg.PROMPT_OPPONENT_MULLIGAN : MatchMsg.PROMPT_OPPONENT_THINKING);
        }
        if (state.phase() == Phase.MULLIGAN) {
            return lexicon.get(MatchMsg.PROMPT_MULLIGAN, state.mulligansLeft(viewer));
        }
        if (question.isPresent()) {
            return question.get();
        }
        if (selected.isPresent()) {
            var def = state.def(selected.getAsInt());
            var name = lexicon.name(def.id());
            return lexicon.get(def.type() == CardType.SPECIAL ? MatchMsg.PROMPT_PLAY_SPECIAL : MatchMsg.PROMPT_PLAY_UNIT, name);
        }
        return lexicon.get(legal.stream().anyMatch(a -> a instanceof EndTurn) ? MatchMsg.PROMPT_ORDERS_OR_END : MatchMsg.PROMPT_YOUR_TURN);
    }

    /// What `choice` asks, in words: `Shupe: choose a card to create`.
    public static String question(Snapshot state, Question choice, Lexicon lexicon) {
        var what = switch (choice.kind()) {
            case TARGET -> choice.remaining() > 1 ? lexicon.get(MatchMsg.CHOOSE_TARGETS, choice.remaining()) : lexicon.get(MatchMsg.CHOOSE_TARGET);
            case ROW -> lexicon.get(MatchMsg.CHOOSE_ROW);
            case CARD -> lexicon.get(MatchMsg.CHOOSE_CARD);
            case OPTION -> lexicon.get(MatchMsg.CHOOSE_YES_NO);
        };
        return state.find(choice.source())
                .map(source -> lexicon.get(MatchMsg.QUESTION_FROM, lexicon.name(source.id()), what))
                .orElseGet(() -> lexicon.get(MatchMsg.QUESTION, what));
    }

    /// Whether `choice` is answered on the table (ADR 0125): a target is clicked where it lies and a
    /// row is clicked on the board, so their Skip is the coin's (and Enter's). Cards off the table, a
    /// Create effect's offers and yes/no are answered on the card picker (ADR 0057), Skip included.
    static boolean onTable(Question choice) {
        return switch (choice.kind()) {
            case TARGET, ROW -> true;
            case CARD, OPTION -> false;
        };
    }

    private static String leaderName(Snapshot state, int viewer, Lexicon lexicon) {
        int leader = state.leaderInstance(viewer);
        return leader < 0 ? lexicon.get(MatchMsg.LEADER_ABILITY) : lexicon.name(state.def(leader).id());
    }

}
