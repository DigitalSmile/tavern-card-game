package io.github.digitalsmile.tavern.app.flow;

import java.util.Objects;
import java.util.Optional;

/// Where the game is on game-flow's screen map (7.1; ADR 0096), outside a match's own panels.
///
/// ```
/// Main menu ─┬─ New game ─┬─ Random game  (Classic, ADR 0101)
///            │            ├─ Tournament ── the Run hub ─┬─ a Series ── its Matches   (ADR 0169)
///            │            │                            └─ a Cup's result ── the next Cup
///            │            ├─ Multiplayer  (cannot be pressed until M13 slice 5)
///            │            └─ Free play
///            ├─ Decks ─┬─ a deck in the builder                (ADR 0190)
///            │         └─ New deck: the faction and the leader ── the builder
///            ├─ Load       (ADR 0102, ADR 0170)
///            ├─ Settings
///            └─ Quit
/// ```
public sealed interface Flow {

    /// The profile cannot be read; it may be set aside for a new one.
    record Unreadable(String reason) implements Flow {
        public Unreadable {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /// The main menu: New game, Decks, Load, Settings, Quit.
    record Main() implements Flow {
    }

    /// What kind of game to start.
    record NewGame() implements Flow {
    }

    /// Free play's setup and its decks (ADR 0078): the sandbox under New game.
    record FreePlay() implements Flow {
    }

    /// New game → Random game (game-flow 7.4, ADR 0101): the filters, the roll, the deck, Play.
    record RandomGame() implements Flow {
    }

    /// New game → Tournament (game-flow 7.3, ADR 0169): a Run under way, or the next Cup's setup.
    record Tournament() implements Flow {
    }

    /// The Run hub between Series (ADR 0169).
    record RunHub() implements Flow {
    }

    /// The player's Series: its Bans, a deck per Match, how it ended (ADR 0169).
    record RunSeries() implements Flow {
    }

    /// A Characters' Series to watch, Match by Match (ADR 0179).
    record RunWatch() implements Flow {
    }

    /// A Cup's result, then the next Cup or the Run's end (ADR 0169).
    record CupResult() implements Flow {
    }

    /// The deck library on the main menu: the free-play decks as tiles, a new one, the builder (ADR 0190).
    record Decks() implements Flow {
    }

    /// A new free-play deck: its faction and its leader are chosen first (ADR 0077, ADR 0190).
    record NewDeck() implements Flow {
    }

    /// The deck builder (ADR 0077).
    record Building() implements Flow {
    }

    /// Saved games and records.
    record Load() implements Flow {
    }

    /// The game's settings.
    record Settings() implements Flow {
    }

    /// A match is on.
    record Playing(MatchDecks decks) implements Flow {
        public Playing {
            Objects.requireNonNull(decks, "decks");
        }
    }

    /// Where Esc and a page's cross go from `flow`, if anywhere: one step up the map. Not out of the
    /// deck builder, whose Cancel loses its changes, out of a match, which has its own menu, or out
    /// of the main menu.
    static Optional<Flow> up(Flow flow) {
        return switch (flow) {
            case NewGame _, Load _, Settings _, Decks _ -> Optional.of(new Main());
            case FreePlay _, RandomGame _, Tournament _ -> Optional.of(new NewGame());
            case RunSeries _, RunWatch _ -> Optional.of(new RunHub());
            case NewDeck _ -> Optional.of(new Decks());
            case Main _, Unreadable _, Building _, Playing _, RunHub _, CupResult _ -> Optional.empty();
        };
    }
}
