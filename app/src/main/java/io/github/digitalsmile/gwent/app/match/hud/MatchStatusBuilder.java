package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Phrase;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.host.view.Question;
import io.github.digitalsmile.gwent.host.view.Snapshot;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;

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
    /// @param hovered  the hovered card's view, if any
    /// @param log      every log line so far
    /// @param message  why the last click did nothing
    public static MatchStatus of(Snapshot state, int viewer, List<Action> legal, Lexicon lexicon,
                                 OptionalInt selected, Optional<CardView> hovered, List<Phrase> log,
                                 Optional<Phrase> message) {
        boolean mine = !state.isOver() && state.activePlayer() == viewer;
        var commands = new ArrayList<Command>();
        var options = new ArrayList<Command>();
        Optional<String> question = Optional.empty();
        if (mine) {
            for (var action : legal) {
                switch (action) {
                    case EndMulligan _ -> commands.add(new Command(lexicon.get(Msg.COMMAND_DONE), action));
                    case Pass _ -> commands.add(new Command(lexicon.get(Msg.COMMAND_PASS), action));
                    case EndTurn _ -> commands.add(new Command(lexicon.get(Msg.COMMAND_END_TURN), action));
                    case UseLeader _ -> commands.add(new Command(
                            lexicon.get(Msg.COMMAND_LEADER, leaderName(state, viewer, lexicon)), action));
                    case Choose(var selection) when panelled(state.pendingChoice().orElseThrow(), selection.getFirst()) ->
                            options.add(new Command(option(state, viewer, state.pendingChoice().orElseThrow(),
                                    selection.getFirst(), lexicon), action));
                    default -> {
                    }
                }
            }
            question = state.pendingChoice().map(choice -> question(state, choice, lexicon));
        }
        var result = result(state, viewer, lexicon);
        var lines = log.subList(Math.max(0, log.size() - LOG_LINES), log.size()).stream().map(lexicon::say).toList();
        return new MatchStatus(state.round(), prompt(state, viewer, legal, lexicon, selected, question), commands, question,
                options, hovered.map(view -> describe(view, lexicon)).orElse(List.of()), lines, message.map(lexicon::say),
                result);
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
                    .map(outcome -> lexicon.get(Msg.PROMPT_MATCH_OVER, lexicon.get(EventLines.matchVerdict(outcome, viewer))))
                    .orElse("");
        }
        if (state.activePlayer() != viewer) {
            return lexicon.get(state.phase() == Phase.MULLIGAN ? Msg.PROMPT_OPPONENT_MULLIGAN : Msg.PROMPT_OPPONENT_THINKING);
        }
        if (state.phase() == Phase.MULLIGAN) {
            return lexicon.get(Msg.PROMPT_MULLIGAN, state.mulligansLeft(viewer));
        }
        if (question.isPresent()) {
            return question.get();
        }
        if (selected.isPresent()) {
            var def = state.def(selected.getAsInt());
            var name = lexicon.name(def.id());
            return lexicon.get(def.type() == CardType.SPECIAL ? Msg.PROMPT_PLAY_SPECIAL : Msg.PROMPT_PLAY_UNIT, name);
        }
        return lexicon.get(legal.stream().anyMatch(a -> a instanceof EndTurn) ? Msg.PROMPT_ORDERS_OR_END : Msg.PROMPT_YOUR_TURN);
    }

    /// What `choice` asks, in words: `Shupe: choose a card to create`.
    public static String question(Snapshot state, Question choice, Lexicon lexicon) {
        var what = switch (choice.kind()) {
            case TARGET -> choice.remaining() > 1 ? lexicon.get(Msg.CHOOSE_TARGETS, choice.remaining()) : lexicon.get(Msg.CHOOSE_TARGET);
            case ROW -> lexicon.get(Msg.CHOOSE_ROW);
            case CARD -> lexicon.get(Msg.CHOOSE_CARD);
            case OPTION -> lexicon.get(Msg.CHOOSE_YES_NO);
        };
        return state.find(choice.source())
                .map(source -> lexicon.get(Msg.QUESTION_FROM, lexicon.name(source.id()), what))
                .orElseGet(() -> lexicon.get(Msg.QUESTION, what));
    }

    /// Whether `option` of `choice` is a button of the action panel (ADR 0059): rows and yes/no
    /// always, and Skip. A target is clicked where it lies on the table, and cards off the table and
    /// a Create effect's offers are pressed on the card picker (ADR 0057).
    static boolean panelled(Question choice, int option) {
        return switch (choice.kind()) {
            case ROW, OPTION -> true;
            case TARGET, CARD -> option == PendingChoice.DECLINE;
        };
    }

    /// The label of one option of `choice`.
    static String option(Snapshot state, int viewer, Question choice, int option, Lexicon lexicon) {
        if (option == PendingChoice.DECLINE && choice.kind() == ChoiceKind.TARGET) {
            return lexicon.get(Msg.OPTION_SKIP);
        }
        return switch (choice.kind()) {
            case TARGET -> lexicon.get(Msg.OPTION_TARGET, lexicon.name(state.def(option).id()), where(state, viewer, option, lexicon));
            case ROW -> lexicon.get(choice.placement() ? rowName(Row.values()[option]) : rowName(RowRef.of(option), viewer));
            case CARD -> lexicon.name(option);
            case OPTION -> lexicon.get(option == 1 ? Msg.OPTION_YES : Msg.OPTION_NO);
        };
    }

    static String where(Snapshot state, int viewer, int id, Lexicon lexicon) {
        return lexicon.get(state.sideOf(id) == viewer ? Msg.WHERE_YOURS : Msg.WHERE_ENEMY,
                lexicon.get(Texts.zone(state.zoneOf(id))));
    }

    static List<String> describe(CardView view, Lexicon lexicon) {
        if (view.hidden()) {
            return List.of(lexicon.get(view.zone().isRow() ? Msg.FACE_DOWN_CARD : Msg.HIDDEN_CARD));
        }
        var card = view.card().orElseThrow();
        var lines = new ArrayList<String>();
        lines.add(card.name());
        var def = card.def();
        var stats = new ArrayList<String>();
        stats.add(lexicon.get(Texts.type(def.type())));
        if (def.type() == CardType.UNIT) {
            var power = lexicon.get(Msg.STAT_POWER, card.power());
            stats.add(card.power() != def.power() ? power + " " + lexicon.get(Msg.STAT_BASE, def.power()) : power);
        }
        if (card.armor() > 0) {
            stats.add(lexicon.get(Msg.STAT_ARMOR, card.armor()));
        }
        if (card.charges() > 0) {
            stats.add(lexicon.get(Msg.STAT_CHARGES, card.charges()));
        }
        if (card.cooldown() > 0) {
            stats.add(lexicon.get(Msg.STAT_COOLDOWN, card.cooldown()));
        }
        stats.add(lexicon.get(Msg.STAT_PROVISION, def.provision()));
        lines.add(String.join(" · ", stats));
        if (!card.statuses().isEmpty()) {
            lines.add(lexicon.get(Msg.STATUS_LINE,
                    String.join(", ", card.statuses().stream().map(status -> lexicon.get(Texts.status(status))).toList())));
        }
        if (!card.ability().isBlank()) {
            lines.add(card.ability());
        }
        return lines;
    }

    private static String leaderName(Snapshot state, int viewer, Lexicon lexicon) {
        int leader = state.leaderInstance(viewer);
        return leader < 0 ? lexicon.get(Msg.LEADER_ABILITY) : lexicon.name(state.def(leader).id());
    }

    private static Msg rowName(Row row) {
        return row == Row.MELEE ? Msg.ROW_MELEE : Msg.ROW_RANGED;
    }

    private static Msg rowName(RowRef row, int viewer) {
        boolean yours = row.side() == viewer;
        return row.row() == Row.MELEE
                ? yours ? Msg.ROW_YOUR_MELEE : Msg.ROW_ENEMY_MELEE
                : yours ? Msg.ROW_YOUR_RANGED : Msg.ROW_ENEMY_RANGED;
    }
}
