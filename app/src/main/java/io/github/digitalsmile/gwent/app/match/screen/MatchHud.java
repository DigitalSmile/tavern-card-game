package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.match.hud.Command;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;
import io.github.digitalsmile.gwent.app.match.hud.SideStatus;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/// The match screen's overlay (ADR 0043), each part placed by `match.css`:
///
/// - top left, text that lets the pointer through: the round, the prompt, both sides' scores,
///   round wins, passes and card counts;
/// - top right, text: the latest log lines;
/// - bottom left, text: the hovered card;
/// - bottom right, a [HudPanel]: why the last click did nothing, the commands (Done, Pass, End turn,
///   the leader ability) and the choice panel, one button per option;
/// - over everything once the match is over, a panel with the result and a new match.
public final class MatchHud {

    public static final String INFO = "match-info";
    public static final String LOG = "match-log";
    public static final String CARD = "match-card";
    public static final String ACTIONS = "match-actions";
    public static final String RESULT = "match-result";
    public static final String NEW_MATCH = "match-new";

    private MatchHud() {
    }

    /// @param submit   what a command or option button does with its action
    /// @param newMatch what the result panel's button does
    public static List<Widget> of(MatchStatus status, Consumer<Action> submit, Runnable newMatch) {
        var widgets = new ArrayList<Widget>();
        widgets.add(new Column(List.of(
                new Text("Round " + status.round(), Attributes.NONE.classes("match-title")),
                new Text(status.prompt(), Attributes.NONE.classes("match-prompt")),
                new Text(side("You", status.you())),
                new Text(counts(status.you())),
                new Text(side("Opponent", status.opponent())),
                new Text(counts(status.opponent()))),
                Attributes.NONE.id(INFO).classes("match-text")));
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
        if (!panel.isEmpty()) {
            widgets.add(new HudPanel(panel, Attributes.NONE.id(ACTIONS)));
        }
        status.result().ifPresent(result -> widgets.add(new HudPanel(List.of(
                new Text(result, Attributes.NONE.classes("match-result-title")),
                new Button("New match", newMatch).withAttributes(Attributes.NONE.id(NEW_MATCH))),
                Attributes.NONE.id(RESULT))));
        return widgets;
    }

    /// `You 34 · melee 20 · ranged 14 · rounds 1 · passed`.
    static String side(String who, SideStatus side) {
        return who + " " + side.total() + " · melee " + side.melee() + " · ranged " + side.ranged()
                + " · rounds won " + side.roundWins() + (side.passed() ? " · passed" : "");
    }

    /// `hand 7 · deck 12 · graveyard 4`.
    static String counts(SideStatus side) {
        return "  hand " + side.hand() + " · deck " + side.deck() + " · graveyard " + side.graveyard();
    }

    private static List<Widget> buttons(List<Command> commands, Consumer<Action> submit) {
        return commands.stream()
                .<Widget>map(command -> new Button(command.label(), () -> submit.accept(command.action())))
                .toList();
    }
}
