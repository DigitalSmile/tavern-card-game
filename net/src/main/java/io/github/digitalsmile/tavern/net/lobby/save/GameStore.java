package io.github.digitalsmile.tavern.net.lobby.save;

import java.util.List;

/// Where a host keeps its paused games (game-flow 7.3: "Local file in single-player, host file in multiplayer";
/// ADR 0232), each by a name it chooses.
public interface GameStore {

    /// Keeps `game`, in place of the one of its id kept before; returns its name.
    ///
    /// @throws GameStoreException when it cannot be kept
    String save(SavedGame game);

    /// The game kept as `name`.
    ///
    /// @throws GameStoreException when there is none, or it cannot be read
    SavedGame load(String name);

    /// The names of the games kept, in name order.
    List<String> names();
}
