package io.github.digitalsmile.gwent.net.protocol;

import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.List;
import java.util.Objects;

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

    /// In the Deck phase: the entrant's Lineup, which replaces one sent before. The host answers
    /// [ServerMessage.LineupChecked].
    record SubmitLineup(List<DeckChoice> decks) implements ClientMessage {

        public SubmitLineup {
            decks = List.copyOf(decks);
        }
    }
}
