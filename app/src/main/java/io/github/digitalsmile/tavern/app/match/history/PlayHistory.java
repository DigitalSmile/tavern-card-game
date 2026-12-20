package io.github.digitalsmile.tavern.app.match.history;

import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;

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

    /// The cards `events` played, in order, with the numbers printed on them: the card as the
    /// viewer's snapshot after the events shows it, or as `catalog` defines it when the card is out
    /// of sight again.
    public static List<Played> of(List<Event> events, Snapshot state, CardCatalog catalog) {
        var out = new ArrayList<Played>();
        for (var event : events) {
            switch (event) {
                case CardPlayed(int player, int instance, int cardId, var _, int _) ->
                        printed(state, catalog, instance, cardId).ifPresent(printed ->
                                out.add(new Played(instance, cardId, player, printed)));
                case SpecialPlayed(int player, int instance, int cardId) ->
                        printed(state, catalog, instance, cardId).ifPresent(printed ->
                                out.add(new Played(instance, cardId, player, printed)));
                default -> {
                }
            }
        }
        return out;
    }

    private static Optional<CardDetails.Stats> printed(Snapshot state, CardCatalog catalog, int instance, int cardId) {
        return state.find(instance).filter(def -> def.id() == cardId).or(() -> catalog.find(cardId))
                .map(Inspector::printed);
    }

    /// The newest [#SHOWN] of `played` as the strip shows them, oldest first, seen from `viewer`,
    /// their names in the lexicon's language.
    public static List<HistoryCard> strip(List<Played> played, int viewer, Lexicon lexicon) {
        var out = new ArrayList<HistoryCard>();
        for (var entry : played.subList(Math.max(0, played.size() - SHOWN), played.size())) {
            out.add(new HistoryCard(new PickCard(entry.instance(), entry.cardId(), lexicon.name(entry.cardId()),
                    entry.printed(), Optional.empty()), TableSide.of(entry.side(), viewer)));
        }
        return out;
    }
}
