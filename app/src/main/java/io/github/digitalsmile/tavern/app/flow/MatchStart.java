package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.app.tournament.WatchedMatch;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.Objects;
import java.util.function.Function;

/// A match the menus start ([FlowScreen]), and how to come back from it.
///
/// @param decks the decks it is played with, as the page shows them
/// @param leave goes back to the menus
/// @param kind  free play's, a Random game's, a Tournament Match or a Characters' Match watched
public record MatchStart(MatchDecks decks, Runnable leave, MatchKind kind) {

    public MatchStart {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(leave, "leave");
        Objects.requireNonNull(kind, "kind");
    }

    /// A Characters' Match played back (ADR 0179): `watched`'s decks, from its first Seat.
    public static MatchStart watching(WatchedMatch watched, String code, Function<PredefinedDeck, Deck> decks,
                                      Runnable leave) {
        var matchDecks = new MatchDecks(decks.apply(watched.firstDeck()), watched.firstDeck().name(code),
                decks.apply(watched.secondDeck()), watched.secondDeck().name(code));
        return new MatchStart(matchDecks, leave, new MatchKind.Watch(watched));
    }
}
