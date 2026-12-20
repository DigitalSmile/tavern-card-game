package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Localized;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// What each person sees of a lobby (ADR 0199, ADR 0202): the [LobbyView] with its code, setup and phase, every
/// entrant with their ready state, Lineup and rating, then the Characters the host added at their calibrated
/// Elos, the deck timer's time left and the viewer's own place; and once a Cup started, the Cup as they see it.
/// The identities' ids never go into it. Used on the lobby's thread only.
final class LobbyViews {

    private final Supplier<Optional<String>> code;
    private final GameSetup setup;
    private final LobbyGathering gathering;
    private final Calibration calibration;
    private final DeckPhase decks;
    private final GameLauncher launcher;

    /// @param code the code to share, known once the lobby is bound
    LobbyViews(Supplier<Optional<String>> code, GameSetup setup, LobbyGathering gathering, Calibration calibration,
               DeckPhase decks, GameLauncher launcher) {
        this.code = Objects.requireNonNull(code, "code");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.gathering = Objects.requireNonNull(gathering, "gathering");
        this.calibration = Objects.requireNonNull(calibration, "calibration");
        this.decks = Objects.requireNonNull(decks, "decks");
        this.launcher = Objects.requireNonNull(launcher, "launcher");
    }

    /// Every entrant and spectator gets the lobby, and the Cup once it started, as they see them.
    void broadcast() {
        for (var entrant : gathering.entrants()) {
            show(entrant::send, Optional.of(entrant));
        }
        for (var spectator : gathering.spectators()) {
            show(spectator::send, Optional.empty());
        }
    }

    /// Sends `to` the lobby, and the Cup once it started, as `you` see them: an entrant, or a spectator when
    /// empty.
    void show(Consumer<ServerMessage> to, Optional<Member> you) {
        to.accept(lobby(you));
        if (gathering.phase() != LobbyPhase.DECKS) {
            launcher.cup().ifPresent(open -> to.accept(new CupState(open.view(you))));
        }
    }

    /// The lobby as `you` see it: an entrant, or a spectator when empty.
    Lobby lobby(Optional<Member> you) {
        var views = new ArrayList<EntrantView>();
        gathering.entrants().forEach(entrant -> views.add(new EntrantView(entrant.name(), gathering.owner(entrant),
                entrant.present(), entrant.ready(), decks.submitted(entrant), entrant.rating(), Optional.empty())));
        gathering.characters().forEach(character -> views.add(new EntrantView(
                character.name().in(Localized.ENGLISH), false, true, true, true, calibration.eloOf(character),
                Optional.of(character.id()))));
        return new Lobby(new LobbyView(code.get(), setup, gathering.phase(), views,
                you.map(gathering.entrants()::indexOf).orElse(-1), decks.left()));
    }
}
