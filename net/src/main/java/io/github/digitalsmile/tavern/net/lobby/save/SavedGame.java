package io.github.digitalsmile.tavern.net.lobby.save;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.series.PlayedMatch;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesMatch;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A hosted Cup as it stood when its host paused it (game-flow 7.5: "The host can pause between Matches and save.
/// Load reopens the lobby; people rejoin with the same code and identity"; ADR 0232). It holds everything the
/// lobby needs to go on: the game, who is in it, the Cup as played, a `run`'s cards and Pot, every Series a person
/// finished and every Series a person had under way. The Characters' Series under way are not kept: they are played
/// again from the Cup's seed, as a single-player Run taken up plays them.
///
/// @param id         the game's id, which names its file; kept from save to save
/// @param setup      the game
/// @param owner      the identity of its host's owner
/// @param people     its people, by their places
/// @param characters the Characters the host added, by id
/// @param cup        the Cup
public record SavedGame(UUID id, GameSetup setup, UUID owner, List<Person> people, List<String> characters,
                        Cup cup) {

    public SavedGame {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(setup, "setup");
        Objects.requireNonNull(owner, "owner");
        people = List.copyOf(people);
        characters = List.copyOf(characters);
        Objects.requireNonNull(cup, "cup");
        if (people.isEmpty()) {
            throw new IllegalArgumentException("a game of nobody");
        }
    }

    /// A person: their identity's id and name, their multiplayer rating as it moved, their Lineup as it stands.
    public record Person(UUID id, String name, int rating, List<Deck> lineup) {

        public Person {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            lineup = List.copyOf(lineup);
        }
    }

    /// A deck of a Lineup: its id, which a pool's deck keeps, its name and its cards as they stand.
    public record Deck(String id, String name, DeckList list) {

        public Deck {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(list, "list");
        }

        public static Deck of(PredefinedDeck deck) {
            return new Deck(deck.id(), deck.name(PredefinedDeck.ENGLISH), deck.list());
        }

        public static List<Deck> of(Lineup lineup) {
            return lineup.decks().stream().map(Deck::of).toList();
        }

        /// The deck again: the pool's deck of its id holding its cards, else a deck built around its leader.
        public PredefinedDeck deck(DeckPool pool, CardCatalog catalog) {
            return pool.find(id).map(found -> found.withList(list)).orElseGet(() -> new PredefinedDeck(id,
                    catalog.require(list.leaderId()).faction(), Map.of(PredefinedDeck.ENGLISH, name), Optional.empty(),
                    List.of(), list));
        }

        /// `decks` as a Lineup again.
        public static Lineup lineup(List<Deck> decks, DeckPool pool, CardCatalog catalog) {
            return new Lineup(decks.stream().map(deck -> deck.deck(pool, catalog)).toList());
        }
    }

    /// The Cup: its seed and entrants in seed order, by their ids (`person-<place>`, a Character's id, `bye`), its
    /// Series as played, a `run`'s cards and Pot, and the people's Series.
    ///
    /// @param seed     the Cup's seed
    /// @param seeded   the entrants in seed order, byes included
    /// @param played   every Series played, in the order recorded
    /// @param holdings what everyone holds, in a `run`
    /// @param pot      what each entrant paid into a `run`'s Pot, in the order paid
    /// @param ended    every Series a person finished
    /// @param underway every Series a person had begun and not finished
    /// @param failures the Characters' Series that broke
    public record Cup(long seed, List<String> seeded, List<Played> played, Optional<Holdings> holdings,
                      List<Paid> pot, List<Ended> ended, List<Underway> underway, List<String> failures) {

        public Cup {
            seeded = List.copyOf(seeded);
            played = List.copyOf(played);
            Objects.requireNonNull(holdings, "holdings");
            pot = List.copyOf(pot);
            ended = List.copyOf(ended);
            underway = List.copyOf(underway);
            failures = List.copyOf(failures);
        }
    }

    /// A Series of the Cup played: its round and slot, and how it ended.
    public record Played(int round, int slot, SeriesOutcome outcome) {

        public Played {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /// What an entrant paid into the Pot.
    public record Paid(String entrant, Stake stake) {

        public Paid {
            Objects.requireNonNull(entrant, "entrant");
            Objects.requireNonNull(stake, "stake");
        }
    }

    /// A Series a person finished, as it ended.
    public record Ended(int round, int slot, SeriesResult result) {

        public Ended {
            Objects.requireNonNull(result, "result");
        }
    }

    /// A Series a person had under way, stopped between its Matches: both Lineups as it began, the Bans, the Matches,
    /// the replays, each side's forfeits and points, what it is played for once settled, and how many Matches were
    /// called.
    public record Underway(int round, int slot, List<Deck> a, List<Deck> b, List<String> bannedA, List<String> bannedB,
                           List<SeriesMatch> matches, List<PlayedMatch> played, List<Replay> replays,
                           Pair<Integer> forfeits, Pair<Integer> points, Optional<Escrow> escrow, int called) {

        public Underway {
            a = List.copyOf(a);
            b = List.copyOf(b);
            bannedA = List.copyOf(bannedA);
            bannedB = List.copyOf(bannedB);
            matches = List.copyOf(matches);
            played = List.copyOf(played);
            replays = List.copyOf(replays);
            Objects.requireNonNull(forfeits, "forfeits");
            Objects.requireNonNull(points, "points");
            Objects.requireNonNull(escrow, "escrow");
            if (called < 0) {
                throw new IllegalArgumentException(called + " Matches called");
            }
        }
    }
}
