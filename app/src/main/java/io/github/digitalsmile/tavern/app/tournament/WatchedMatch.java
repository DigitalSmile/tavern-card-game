package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// A Match of a Characters' Series to watch (game-flow 7.3: "Every Match is watchable as a replay", ADR
/// 0179): its replay, and who sat where with which deck. The table is seen from the first Seat.
///
/// @param replay     the Match as it was played
/// @param first      the Character in the first Seat
/// @param second     the Character across
/// @param firstDeck  the first Seat's deck
/// @param secondDeck the second Seat's deck
public record WatchedMatch(Replay replay, CharacterProfile first, CharacterProfile second, PredefinedDeck firstDeck,
                           PredefinedDeck secondDeck) {

    public WatchedMatch {
        Objects.requireNonNull(replay, "replay");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        Objects.requireNonNull(firstDeck, "firstDeck");
        Objects.requireNonNull(secondDeck, "secondDeck");
    }

    /// The Matches of `played`, the Series of `fixture`, in the order played; the decks from `decks`.
    ///
    /// @throws IllegalArgumentException when a deck is not in the pool, or the player plays the Series
    public static List<WatchedMatch> of(Fixture fixture, PlayedSeries played, DeckPool decks) {
        var matches = new ArrayList<WatchedMatch>();
        for (int i = 0; i < played.replays().size(); i++) {
            var side = PlayedSeries.firstSeat(i);
            var match = played.series().matches().get(i);
            matches.add(new WatchedMatch(played.replays().get(i), character(fixture.entrant(side)),
                    character(fixture.entrant(side.other())), deck(decks, match.deck(side)),
                    deck(decks, match.deck(side.other()))));
        }
        return List.copyOf(matches);
    }

    private static CharacterProfile character(Entrant entrant) {
        if (entrant instanceof Entrant.Seated(var character)) {
            return character;
        }
        throw new IllegalArgumentException("the player's Series is not watched");
    }

    private static PredefinedDeck deck(DeckPool decks, String id) {
        return decks.find(id).orElseThrow(() -> new IllegalArgumentException("no deck " + id + " in the pool"));
    }
}
