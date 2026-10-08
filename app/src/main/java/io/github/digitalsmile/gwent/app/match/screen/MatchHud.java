package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.hud.Command;
import io.github.digitalsmile.gwent.app.match.hud.MatchResult;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/// The match screen's widgets (ADR 0043, ADR 0046), each part placed by `match.css`. Scores, crowns,
/// the coin, counts and plaques are drawn on the board by the overlay (`SignPainter`), not here.
///
/// - top left, text that lets the pointer through: the round and the prompt;
/// - left edge, text: the latest log lines (the history strip's place, design system 9.2);
/// - right side, text: the hovered card (the info panel's place);
/// - right side, lower, a [HudPanel]: why the last click did nothing, the commands (Done, Pass,
///   End turn, the leader ability) and the choice panel, one button per option;
/// - once the match is over and its last action shown, a scrim over everything with the result
///   banner: the verdict on the side's cloth, the rounds' scores, and a new match.
public final class MatchHud {

    public static final String INFO = "match-info";
    public static final String HINT = "match-hint";
    public static final String LOG = "match-log";
    public static final String CARD = "match-card";
    public static final String ACTIONS = "match-actions";
    public static final String RESULT = "match-result";
    public static final String BANNER = "match-banner";
    public static final String NEW_MATCH = "match-new";
    /// The result's booked lines, `-0`, `-1` … (ADR 0101).
    public static final String NOTE = "match-result-note";

    private MatchHud() {
    }

    /// @param texts    the current language's texts (ADR 0048)
    /// @param submit   what a command or option button does with its action
    /// @param newMatch what the result screen's button does
    /// @param playing  whether an action is being shown: the result waits for it to end
    /// @param picking  whether the card picker is up (ADR 0057): it has the commands and options then
    public static List<Widget> of(MatchStatus status, Texts texts, Consumer<Action> submit, Runnable newMatch,
                                  boolean playing, boolean picking) {
        var widgets = new ArrayList<Widget>();
        widgets.add(new Column(List.of(
                new Text(texts.get(Msg.ROUND, status.round()), Attributes.NONE.classes("match-title")),
                new Text(status.prompt(), Attributes.NONE.classes("match-prompt"))),
                Attributes.NONE.id(INFO).classes("match-text")));
        // The hint on a line of its own at the bottom left, out of the prompt's way.
        widgets.add(new Text(texts.get(Msg.INSPECT_HINT), Attributes.NONE.id(HINT).classes("match-text", "match-hint")));
        widgets.add(new Column(status.log().stream().<Widget>map(Text::new).toList(),
                Attributes.NONE.id(LOG).classes("match-text")));
        if (!status.hovered().isEmpty()) {
            var lines = new ArrayList<Widget>();
            for (int i = 0; i < status.hovered().size(); i++) {
                lines.add(new Text(status.hovered().get(i), Attributes.NONE.classes(i == 0 ? "match-title" : "match-line")));
            }
            widgets.add(new Column(lines, Attributes.NONE.id(CARD).classes("match-text")));
        }
        var panel = new ArrayList<Widget>();
        status.message().ifPresent(message -> panel.add(new Text(message, Attributes.NONE.classes("match-message"))));
        status.question().ifPresent(question -> panel.add(new Text(question, Attributes.NONE.classes("match-title"))));
        if (!status.options().isEmpty()) {
            panel.add(new Column(buttons(status.options(), submit), Attributes.NONE.classes("match-options")));
        }
        if (!status.commands().isEmpty()) {
            panel.add(new Row(buttons(status.commands(), submit), Attributes.NONE.classes("match-buttons")));
        }
        if (!panel.isEmpty() && !picking) {
            widgets.add(new HudPanel(panel, Attributes.NONE.id(ACTIONS)));
        }
        if (!playing) {
            status.result().ifPresent(result -> widgets.add(result(result, texts, newMatch)));
        }
        return widgets;
    }

    /// The result screen: a scrim that stops the pointer, and the banner on it.
    static Widget result(MatchResult result, Texts texts, Runnable newMatch) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(result.verdict().title()).toUpperCase(texts.language().locale()),
                Attributes.NONE.classes("match-result-title")));
        lines.add(new Text(result.summary(), Attributes.NONE.classes("match-result-line")));
        for (var round : result.rounds()) {
            lines.add(new Text(round(round, texts), Attributes.NONE.classes("match-result-line")));
        }
        lines.add(new Text(texts.get(Msg.RESULT_ROUNDS_WON, result.playerWins(), result.opponentWins()),
                Attributes.NONE.classes("match-result-line")));
        for (int i = 0; i < result.notes().size(); i++) {
            lines.add(new Text(result.notes().get(i), Attributes.NONE.id(NOTE + "-" + i).classes("match-result-line")));
        }
        lines.add(new Button(texts.get(Msg.NEW_MATCH), newMatch).withAttributes(Attributes.NONE.id(NEW_MATCH)));
        var banner = new Column(lines, Attributes.NONE.id(BANNER).classes(cloth(result.verdict())));
        return new HudPanel(List.of(banner), Attributes.NONE.id(RESULT));
    }

    /// `Round 2   34 – 28`.
    static String round(MatchResult.RoundScore round, Texts texts) {
        return texts.get(Msg.RESULT_ROUND, round.round(), round.player(), round.opponent());
    }

    /// The banner's class: the victory cloth, the opponent's colour, or plain.
    static String cloth(MatchResult.Verdict verdict) {
        return switch (verdict) {
            case VICTORY -> "result-victory";
            case DEFEAT -> "result-defeat";
            case DRAW -> "result-draw";
        };
    }

    private static List<Widget> buttons(List<Command> commands, Consumer<Action> submit) {
        return commands.stream()
                .<Widget>map(command -> new Button(command.label(), () -> submit.accept(command.action())))
                .toList();
    }
}
