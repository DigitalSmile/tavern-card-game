package io.github.digitalsmile.gwent.app.match.history;

import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The history strip's cards (ADR 0058; design system 9.2, "History strip: last 8 played cards as
/// small thumbnails"): every unit and special played by either side, from the events, newest last.
/// Cards a script plays from the deck count; spawned and summoned ones do not, as nobody played them.
public final class PlayHistory {

    /// How many the strip shows.
    public static final int SHOWN = 8;

    private PlayHistory() {
    }

    /// The cards `events` played, in order, with the numbers printed on them as `state` (the state
    /// after the events) defines them.
    public static List<Played> of(List<Event> events, GameState state) {
        var out = new ArrayList<Played>();
        for (var event : events) {
            switch (event) {
                case CardPlayed(int player, int instance, int cardId, var _, int _) ->
                        out.add(new Played(instance, cardId, player, Inspector.printed(state.def(instance))));
                case SpecialPlayed(int player, int instance, int cardId) ->
                        out.add(new Played(instance, cardId, player, Inspector.printed(state.def(instance))));
                default -> {
                }
            }
        }
        return out;
    }

    /// The newest [#SHOWN] of `played` as the strip shows them, oldest first, seen from `viewer`,
    /// their names in the lexicon's language.
    public static List<HistoryCard> strip(List<Played> played, int viewer, Lexicon lexicon) {
        var out = new ArrayList<HistoryCard>();
        for (var entry : played.subList(Math.max(0, played.size() - SHOWN), played.size())) {
            out.add(new HistoryCard(new PickCard(entry.instance(), entry.cardId(), lexicon.name(entry.cardId()),
                    entry.printed(), Optional.empty()), Seat.of(entry.side(), viewer)));
        }
        return out;
    }
}
