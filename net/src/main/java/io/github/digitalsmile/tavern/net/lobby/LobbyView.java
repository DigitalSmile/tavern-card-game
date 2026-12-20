package io.github.digitalsmile.tavern.net.lobby;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The lobby as one client sees it (game-flow 7.5, ADR 0199).
///
/// @param code         the lobby's code, empty for a host without one
/// @param setup        the game
/// @param phase        where it stands
/// @param entrants     everyone, in the order they came
/// @param you          the client's place in `entrants`, −1 for a spectator
/// @param deckTimeLeft the time left to build, while the Lineups are built under a timer
public record LobbyView(Optional<String> code, GameSetup setup, LobbyPhase phase, List<EntrantView> entrants, int you,
                        Optional<Duration> deckTimeLeft) {

    public LobbyView {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(setup, "setup");
        Objects.requireNonNull(phase, "phase");
        entrants = List.copyOf(entrants);
        Objects.requireNonNull(deckTimeLeft, "deckTimeLeft");
        if (you < -1 || you >= entrants.size()) {
            throw new IllegalArgumentException("entrant " + you + " of " + entrants.size());
        }
    }
}
