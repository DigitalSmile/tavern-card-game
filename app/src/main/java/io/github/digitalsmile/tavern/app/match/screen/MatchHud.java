package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.character.AvatarView;
import io.github.digitalsmile.tavern.app.character.SeatedCharacter;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.MenuMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.hud.MatchResult;
import io.github.digitalsmile.tavern.app.match.hud.MatchStatus;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The match screen's widgets (ADR 0043, ADR 0046), each part placed by `match.css`. Scores, crowns,
/// the coin, counts and plaques are drawn on the board by the overlay (`SignPainter`), not here.
///
/// - top left, text that lets the pointer through: the round and the prompt;
/// - left edge, text: the latest log lines (the history strip's place, design system 9.2);
/// - top right, under the far hand's count: the Character across the table, its avatar over its name
///   and title (ADR 0136); nothing against a plain AI;
/// - bottom middle, large red text: why the last click did nothing (ADR 0125). There is no command
///   panel: a row is chosen by clicking it, the coin ends the turn, skips and passes (`TurnCoin`),
///   the leader card uses its ability, and yes/no is asked on the card picker;
/// - once the match is over and its last action shown, a scrim over everything with the result
///   banner: the verdict on the side's cloth, the rounds' scores, and a new match.
public final class MatchHud {

    public static final String INFO = "match-info";
    public static final String LOG = "match-log";
    public static final String MESSAGE = "match-message";
    public static final String RESULT = "match-result";
    public static final String BANNER = "match-banner";
    public static final String NEW_MATCH = "match-new";
    /// The result's only button in a Tournament's Match (ADR 0169).
    public static final String CONTINUE = "match-result-continue";
    /// The result's way back to the main menu (ADR 0159).
    public static final String LEAVE = "match-result-leave";
    /// The result's rounds won.
    public static final String ROUNDS_WON = "match-result-rounds";
    /// The result's booked lines, `-0`, `-1` … (ADR 0101).
    public static final String NOTE = "match-result-note";
    /// The Character across the table (ADR 0136): the column, its avatar, its name and its title.
    public static final String OPPONENT = "match-opponent";
    public static final String OPPONENT_AVATAR = "match-opponent-avatar";
    public static final String OPPONENT_NAME = "match-opponent-name";
    public static final String OPPONENT_TITLE = "match-opponent-title";
    /// What the Character across the table says (ADR 0158): the bubble and its line.
    public static final String SPEECH = "match-speech";
    public static final String SPEECH_LINE = "match-speech-line";

    private MatchHud() {
    }

    /// @param texts    the current language's texts (ADR 0048)
    /// @param newMatch what the result screen's button does
    /// @param playing  whether an action is being shown: the result waits for it to end
    /// @param picking  whether the card picker is up (ADR 0057): it covers the message
    /// @param opponent the Character across the table, if one sits there (ADR 0136)
    /// @param leave    what the result's Main menu does, when there is a menu to go back to (ADR 0159)
    public static List<Widget> of(MatchStatus status, Texts texts, Runnable newMatch, boolean playing,
                                  boolean picking, Optional<SeatedCharacter> opponent, Optional<Runnable> leave) {
        return of(status, texts, newMatch, playing, picking, opponent, leave, true);
    }

    /// Like [#of(MatchStatus, Texts, Runnable, boolean, boolean, Optional, Optional)]; without `again` the
    /// result offers only Continue, which leaves: a Tournament's Match (ADR 0169), whose Series goes on
    /// from its page.
    public static List<Widget> of(MatchStatus status, Texts texts, Runnable newMatch, boolean playing,
                                  boolean picking, Optional<SeatedCharacter> opponent, Optional<Runnable> leave,
                                  boolean again) {
        var widgets = new ArrayList<Widget>();
        opponent.ifPresent(seated -> widgets.add(opponent(seated, texts)));
        widgets.add(new Column(List.of(
                new Text(texts.get(MatchMsg.ROUND, status.round()), Attributes.NONE.classes(Css.MATCH_TITLE)),
                new Text(status.prompt(), Attributes.NONE.classes("match-prompt"))),
                Attributes.NONE.id(INFO).classes(Css.MATCH_TEXT, Css.MATCH_PLATE)));
        widgets.add(new Column(status.log().stream().<Widget>map(Text::new).toList(),
                Attributes.NONE.id(LOG).classes(Css.MATCH_TEXT, Css.MATCH_PLATE)));
        // The hovered card is told by the card itself: its name above it, its ability below (ADR 0123,
        // ADR 0124). Why a click did nothing stands centred at the bottom, large (ADR 0125).
        if (!picking) {
            status.message().ifPresent(message -> widgets.add(new Row(
                    List.of(new Text(message, Attributes.NONE.classes("match-message"))),
                    Attributes.NONE.id(MESSAGE))));
        }
        if (!playing) {
            status.result().ifPresent(result -> widgets.add(result(result, texts, newMatch, leave, again)));
        }
        return widgets;
    }

    /// The Character across the table: its avatar when there is one, its name and its title.
    static Widget opponent(SeatedCharacter seated, Texts texts) {
        var code = texts.language().code();
        var character = seated.character();
        var name = character.name().in(code);
        var lines = new ArrayList<Widget>();
        seated.avatar().ifPresent(file -> lines.add(AvatarView.of(file, name, OPPONENT_AVATAR, "match-avatar")));
        // Its name and title on a plate (ADR 0160).
        lines.add(new Column(List.of(
                new Text(name, Attributes.NONE.id(OPPONENT_NAME).classes(Css.MATCH_TITLE)),
                new Text(character.title().in(code), Attributes.NONE.id(OPPONENT_TITLE).classes("match-opponent-title"))),
                Attributes.NONE.classes(Css.MATCH_PLATE, "match-opponent-plate")));
        return new Column(lines, Attributes.NONE.id(OPPONENT).classes(Css.MATCH_TEXT));
    }

    /// What the Character across the table says now, in a bubble beside its avatar pointing at it
    /// (ADR 0158). Text that lets the pointer through.
    static Widget speech(String line) {
        return new Row(List.of(new Text(line, Attributes.NONE.id(SPEECH_LINE).classes("match-speech-line"))),
                Attributes.NONE.id(SPEECH).classes(Css.MATCH_TEXT, "match-speech"));
    }

    /// The result screen (ADR 0046, ADR 0159): a scrim that stops the pointer, and on it the banner in
    /// the verdict's cloth: the verdict large over a gold rule, what it means, each round's scores in a
    /// table with the winner's in gold, the rounds won large, what the match booked, and two ways on:
    /// play again, or back to the main menu when there is one.
    static Widget result(MatchResult result, Texts texts, Runnable newMatch, Optional<Runnable> leave) {
        return result(result, texts, newMatch, leave, true);
    }

    /// The result screen, with Continue alone (leaving) in place of its two ways on when not `again`.
    static Widget result(MatchResult result, Texts texts, Runnable newMatch, Optional<Runnable> leave, boolean again) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(result.verdict().title()).toUpperCase(texts.language().locale()),
                Attributes.NONE.classes("match-result-title")));
        lines.add(new Text(result.summary(), Attributes.NONE.classes("match-result-summary")));
        var rounds = new ArrayList<Widget>();
        for (var round : result.rounds()) {
            rounds.add(new Row(List.of(
                    new Text(texts.get(MatchMsg.RESULT_ROUND_NAME, round.round()),
                            Attributes.NONE.classes("match-result-round")),
                    score(round.player(), round.player() > round.opponent()),
                    new Text("–", Attributes.NONE.classes("match-result-dash")),
                    score(round.opponent(), round.opponent() > round.player())),
                    Attributes.NONE.classes("match-result-row")));
        }
        if (!rounds.isEmpty()) {
            lines.add(new Column(rounds, Attributes.NONE.classes("match-result-table")));
        }
        lines.add(new Text(texts.get(MatchMsg.RESULT_ROUNDS_WON, result.playerWins(), result.opponentWins()),
                Attributes.NONE.id(ROUNDS_WON).classes("match-result-won")));
        for (int i = 0; i < result.notes().size(); i++) {
            lines.add(new Text(result.notes().get(i), Attributes.NONE.id(NOTE + "-" + i).classes("match-result-line")));
        }
        var buttons = new ArrayList<Widget>();
        if (again || leave.isEmpty()) {
            buttons.add(Ui.primary(texts.get(MatchMsg.RESULT_PLAY_AGAIN), newMatch, NEW_MATCH));
            leave.ifPresent(back -> buttons.add(new Button(texts.get(MenuMsg.MENU_LEAVE), back)
                    .withAttributes(Attributes.NONE.id(LEAVE))));
        } else {
            buttons.add(Ui.primary(texts.get(MatchMsg.RESULT_CONTINUE), leave.get(), CONTINUE));
        }
        lines.add(new Row(buttons, Attributes.NONE.classes("match-result-buttons")));
        var banner = new Column(lines, Attributes.NONE.id(BANNER).classes(cloth(result.verdict())));
        return new HudPanel(List.of(banner), Attributes.NONE.id(RESULT));
    }

    /// A round's score in the table, gold when it took the round.
    private static Widget score(int points, boolean won) {
        return new Text(Integer.toString(points), Attributes.NONE.classes(won ? "match-result-score-won"
                : "match-result-score"));
    }

    /// `Round 2   34 – 28`.
    static String round(MatchResult.RoundScore round, Texts texts) {
        return texts.get(MatchMsg.RESULT_ROUND, round.round(), round.player(), round.opponent());
    }

    /// The banner's class: the victory cloth, the opponent's colour, or plain.
    static String cloth(MatchResult.Verdict verdict) {
        return switch (verdict) {
            case VICTORY -> "result-victory";
            case DEFEAT -> "result-defeat";
            case DRAW -> "result-draw";
        };
    }
}
