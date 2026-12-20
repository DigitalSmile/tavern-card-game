package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.LogMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;
import io.github.digitalsmile.tavern.app.i18n.Phrase;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.rules.event.Event.CardBanished;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The match log of the HUD (ADR 0043): one short line per event the human should notice, from
/// their seat. Hidden information stays hidden: the opponent's mulligans and draws say nothing.
///
/// Lines are [Phrase]s, said in the current language when shown (ADR 0048).
public final class EventLines {

    private EventLines() {
    }

    /// The lines of `events`, in order, read against `state` after them.
    public static List<Phrase> of(List<Event> events, Snapshot state, int viewer) {
        var lines = new ArrayList<Phrase>();
        int faceDown = -1;
        for (var event : events) {
            if (event instanceof FacedDown(int id)) {
                faceDown = id;
            }
            line(event, state, viewer, faceDown).ifPresent(lines::add);
        }
        return lines;
    }

    static Optional<Phrase> line(Event event, Snapshot state, int viewer) {
        return line(event, state, viewer, -1);
    }

    /// @param faceDown the card the last `FacedDown` named: its play is a face-down set (ADR 0111)
    static Optional<Phrase> line(Event event, Snapshot state, int viewer, int faceDown) {
        return Optional.ofNullable(switch (event) {
            case CardPlayed(int player, int id, int cardId, var row, int _) when id == faceDown -> player == viewer
                    ? Phrase.of(LogMsg.LOG_YOU_SET_FACE_DOWN, Phrase.card(cardId), Phrase.of(rowIn(row)))
                    : Phrase.of(LogMsg.LOG_OPPONENT_SETS_FACE_DOWN, Phrase.of(rowIn(row)));
            case CardFlipped(int _, int cardId) -> Phrase.of(LogMsg.LOG_FLIPPED, Phrase.card(cardId));
            case CoinFlipped(int first) -> Phrase.of(first == viewer ? LogMsg.LOG_YOU_FIRST : LogMsg.LOG_OPPONENT_FIRST);
            case RoundStarted(int round, int _) -> Phrase.of(LogMsg.LOG_ROUND, round);
            case MulliganSwapped(int player, int _, int _, int _, int _) -> player == viewer ? Phrase.of(LogMsg.LOG_YOU_SWAP) : null;
            case CardPlayed(int player, int _, int cardId, var row, int _) ->
                    Phrase.of(player == viewer ? LogMsg.LOG_YOU_PLAY_ON_ROW : LogMsg.LOG_OPPONENT_PLAYS_ON_ROW,
                            Phrase.card(cardId), Phrase.of(row == Row.MELEE ? LogMsg.ROW_IN_MELEE : LogMsg.ROW_IN_RANGED));
            case SpecialPlayed(int player, int _, int cardId) ->
                    Phrase.of(player == viewer ? LogMsg.LOG_YOU_PLAY : LogMsg.LOG_OPPONENT_PLAYS, Phrase.card(cardId));
            case OrderUsed(int player, int id, int _) ->
                    Phrase.of(player == viewer ? LogMsg.LOG_YOU_USE_ORDER : LogMsg.LOG_OPPONENT_USES_ORDER, name(state, id));
            case PowerChanged(int id, int before, int after, var cause, int _) when before != after ->
                    Phrase.of(LogMsg.LOG_POWER, name(state, id), before, after, Phrase.of(Texts.cause(cause)));
            case StatusChanged(int id, var status, boolean gained) ->
                    Phrase.of(gained ? LogMsg.LOG_GAINS : LogMsg.LOG_LOSES, name(state, id), Phrase.of(Texts.status(status)));
            case CardDestroyed(int id, int _, var _) -> Phrase.of(LogMsg.LOG_DESTROYED, name(state, id));
            case CardBanished(int id, int _, var _) -> Phrase.of(LogMsg.LOG_BANISHED, name(state, id));
            case CardSpawned(int _, int cardId, int side, var _, int _) ->
                    Phrase.of(side == viewer ? LogMsg.LOG_APPEARS_YOURS : LogMsg.LOG_APPEARS_THEIRS, Phrase.card(cardId));
            case CardSummoned(int _, int cardId, int side, var _, int _) ->
                    Phrase.of(side == viewer ? LogMsg.LOG_SUMMONED_YOURS : LogMsg.LOG_SUMMONED_THEIRS, Phrase.card(cardId));
            case Passed(int player, boolean _) -> Phrase.of(player == viewer ? LogMsg.LOG_YOU_PASS : LogMsg.LOG_OPPONENT_PASSES);
            case Conceded(int player) -> Phrase.of(player == viewer ? LogMsg.LOG_YOU_CONCEDE : LogMsg.LOG_OPPONENT_CONCEDES);
            case RoundEnded(int round, int score0, int score1, var outcome, int _, int _) ->
                    Phrase.of(LogMsg.LOG_ROUND_ENDED, round, viewer == 0 ? score0 : score1, viewer == 0 ? score1 : score0,
                            Phrase.of(roundVerdict(outcome, viewer)));
            case MatchEnded(var result, int _, int _) -> Phrase.of(LogMsg.LOG_MATCH_ENDED, Phrase.of(matchVerdict(result, viewer)));
            default -> null;
        });
    }

    /// `You win the round`, `The opponent wins the round` or `The round is a draw`.
    public static Msg roundVerdict(Outcome outcome, int viewer) {
        if (outcome.isDraw()) {
            return LogMsg.VERDICT_ROUND_DRAW;
        }
        return outcome.winner() == viewer ? LogMsg.VERDICT_YOU_WIN_ROUND : LogMsg.VERDICT_OPPONENT_WINS_ROUND;
    }

    /// `You win the match`, `The opponent wins the match` or `The match is a draw`.
    public static Msg matchVerdict(Outcome outcome, int viewer) {
        if (outcome.isDraw()) {
            return LogMsg.VERDICT_MATCH_DRAW;
        }
        return outcome.winner() == viewer ? LogMsg.VERDICT_YOU_WIN_MATCH : LogMsg.VERDICT_OPPONENT_WINS_MATCH;
    }

    private static Msg rowIn(Row row) {
        return row == Row.MELEE ? LogMsg.ROW_IN_MELEE : LogMsg.ROW_IN_RANGED;
    }

    /// The name of the card instance `id`, as an argument.
    private static Object name(Snapshot state, int id) {
        return state.find(id).<Object>map(def -> Phrase.card(def.id())).orElseGet(() -> Phrase.of(LogMsg.A_CARD));
    }
}
