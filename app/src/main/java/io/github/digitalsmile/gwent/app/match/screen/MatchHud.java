package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.character.SeatedCharacter;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.hud.MatchResult;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;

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
    public static final String HINT = "match-hint";
    public static final String LOG = "match-log";
    public static final String MESSAGE = "match-message";
    public static final String RESULT = "match-result";
    public static final String BANNER = "match-banner";
    public static final String NEW_MATCH = "match-new";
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
    public static List<Widget> of(MatchStatus status, Texts texts, Runnable newMatch, boolean playing,
                                  boolean picking, Optional<SeatedCharacter> opponent) {
        var widgets = new ArrayList<Widget>();
        opponent.ifPresent(seated -> widgets.add(opponent(seated, texts)));
        widgets.add(new Column(List.of(
                new Text(texts.get(Msg.ROUND, status.round()), Attributes.NONE.classes("match-title")),
                new Text(status.prompt(), Attributes.NONE.classes("match-prompt"))),
                Attributes.NONE.id(INFO).classes("match-text")));
        // The hint on a line of its own at the bottom left, out of the prompt's way.
        widgets.add(new Text(texts.get(Msg.INSPECT_HINT), Attributes.NONE.id(HINT).classes("match-text", "match-hint")));
        widgets.add(new Column(status.log().stream().<Widget>map(Text::new).toList(),
                Attributes.NONE.id(LOG).classes("match-text")));
        // The hovered card is told by the card itself: its name above it, its ability below (ADR 0123,
        // ADR 0124). Why a click did nothing stands centred at the bottom, large (ADR 0125).
        if (!picking) {
            status.message().ifPresent(message -> widgets.add(new Row(
                    List.of(new Text(message, Attributes.NONE.classes("match-message"))),
                    Attributes.NONE.id(MESSAGE))));
        }
        if (!playing) {
            status.result().ifPresent(result -> widgets.add(result(result, texts, newMatch)));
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
        lines.add(new Text(name, Attributes.NONE.id(OPPONENT_NAME).classes("match-title")));
        lines.add(new Text(character.title().in(code), Attributes.NONE.id(OPPONENT_TITLE).classes("match-opponent-title")));
        return new Column(lines, Attributes.NONE.id(OPPONENT).classes("match-text"));
    }

    /// What the Character across the table says now, in a bubble beside its avatar pointing at it
    /// (ADR 0158). Text that lets the pointer through.
    static Widget speech(String line) {
        return new Row(List.of(new Text(line, Attributes.NONE.id(SPEECH_LINE).classes("match-speech-line"))),
                Attributes.NONE.id(SPEECH).classes("match-text", "match-speech"));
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
}
