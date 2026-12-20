package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// What a client sends a host (game-flow 7.5, ADR 0197).
public sealed interface ClientMessage {

    /// The first message: who is asking, for a Seat or to watch. The host answers [ServerMessage.Welcome]
    /// or [ServerMessage.Refused].
    ///
    /// @param protocol [Protocol#VERSION] of the client
    /// @param cards    the client's [CardFingerprint]: a View names cards by id, so both sides must
    ///                 mean the same cards
    /// @param watch    whether to watch as a spectator rather than take a Seat
    record Hello(int protocol, Identity identity, String cards, boolean watch) implements ClientMessage {

        public Hello {
            Objects.requireNonNull(identity, "identity");
            Objects.requireNonNull(cards, "cards");
        }
    }

    /// An Intent: `action`, in the Seat's aliases, decided on the View `sequence` of the prompt it
    /// answers. The host answers [ServerMessage.Answered].
    record Act(int sequence, Action action) implements ClientMessage {

        public Act {
            Objects.requireNonNull(action, "action");
        }
    }

    /// The Seat gives the match up.
    record Concede() implements ClientMessage {
    }

    /// In the lobby: the entrant is ready, or not any more (ADR 0199).
    record Ready(boolean ready) implements ClientMessage {
    }

    /// In the lobby: the host's owner starts the game.
    record Start() implements ClientMessage {
    }

    /// In the Deck phase: the entrant's Lineup, which replaces one sent before, and in a `run` what they pay into
    /// the Pot with it, none when they will not (ADR 0231). The host answers [ServerMessage.LineupChecked].
    record SubmitLineup(List<DeckChoice> decks, Optional<Stake> pot) implements ClientMessage {

        public SubmitLineup {
            decks = List.copyOf(decks);
            Objects.requireNonNull(pot, "pot");
        }

        /// A Lineup without a Pot payment.
        public SubmitLineup(List<DeckChoice> decks) {
            this(decks, Optional.empty());
        }
    }

    /// In a Series of a `run`: the entrant stakes `stake`, or declines when empty (ADR 0231).
    record PutStake(Optional<Stake> stake) implements ClientMessage {

        public PutStake {
            Objects.requireNonNull(stake, "stake");
        }
    }

    /// Between the Series of a `run`: the entrant repairs the deck `deck` of their Lineup with `list` (ADR 0231).
    /// The host answers [ServerMessage.LineupChecked].
    record RepairDeck(String deck, DeckList list) implements ClientMessage {

        public RepairDeck {
            Objects.requireNonNull(deck, "deck");
            Objects.requireNonNull(list, "list");
        }
    }

    /// In the lobby: the person's multiplayer rating, as their Record holds it (ADR 0200). It sets
    /// Score's `E`; the host takes it as given, as it takes the identity.
    record Rating(int elo) implements ClientMessage {
    }

    /// In a Series: the entrant bans the deck `deck` of the other's Lineup.
    record Ban(String deck) implements ClientMessage {

        public Ban {
            Objects.requireNonNull(deck, "deck");
        }
    }

    /// In a Series: the entrant plays the deck `deck` of their Lineup in the next Match.
    record Pick(String deck) implements ClientMessage {

        public Pick {
            Objects.requireNonNull(deck, "deck");
        }
    }

    /// After a Series: the entrant plays another, with the same Lineups or building new ones.
    record Again(boolean sameDecks) implements ClientMessage {
    }

    /// A spectator of a multiplayer Cup watches its Series `series`, numbered as the Cup's view lists them,
    /// from its Match under way and through its next ones (ADR 0202).
    record Watch(int series) implements ClientMessage {
    }

    /// To a dedicated host's control channel (ADR 0201): host a game of `setup`, its owner the
    /// identity of this connection's `Hello`. `key` is the host's control key. The host answers
    /// [ServerMessage.Hosted].
    record HostGame(String key, GameSetup setup) implements ClientMessage {

        public HostGame {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(setup, "setup");
        }
    }

    /// In a Cup: the host's owner pauses it, to save it and close the lobby once its Series stop between Matches
    /// (ADR 0232). The lobby answers [ServerMessage.Paused].
    record Pause() implements ClientMessage {
    }

    /// To a dedicated host's control channel: reopen the lobby of the paused game kept as `game` (ADR 0232). The
    /// host answers [ServerMessage.Hosted].
    record LoadGame(String key, String game) implements ClientMessage {

        public LoadGame {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(game, "game");
        }
    }

    /// To a dedicated host's control channel: close the game whose lobby listens on `port`.
    record CloseGame(String key, int port) implements ClientMessage {

        public CloseGame {
            Objects.requireNonNull(key, "key");
        }
    }
}
