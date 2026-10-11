package io.github.digitalsmile.gwent.net.fixture;

import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.net.client.Joining;
import io.github.digitalsmile.gwent.net.lobby.EntrantView;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyCode;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.client.LobbyClient;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.net.protocol.Identity;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/// Game-flow's scenario 4, "Open 1×1" (ADR 0200, ADR 0201), played by two clients on a lobby however it
/// is hosted: Ann and Bob join (Bob by the code), build Lineups from the full card pool, ban one deck
/// each and play a best of three; Bob drops in Round 2 of the first Match and comes back. The tests
/// check what [Played] holds.
public final class OpenOneOnOne {

    /// The game: Modern, `open`, best of three in Conquest with one Ban.
    public static final GameSetup SETUP = GameSetup.series(Mode.MODERN, new SeriesFormat(3, 3, 1));
    /// Ann's and Bob's multiplayer ratings.
    public static final int ANNS_RATING = 1000;
    public static final int BOBS_RATING = 1150;

    private OpenOneOnOne() {
    }

    /// What the scenario left.
    ///
    /// @param annsProblems what the validator found in Ann's Lineup
    /// @param bobsProblems and in Bob's
    /// @param lastSeen     the last View Bob saw before he dropped
    public record Played(SeriesResult result, SeriesPlayer ann, SeriesPlayer bob, SeriesPlayer bobBack,
                         List<LineupProblem> annsProblems, List<LineupProblem> bobsProblems, View lastSeen) {
    }

    /// Plays it on the lobby at `address` with `code`, whose first Series `result` gives; Ann is `ann`,
    /// the lobby's owner, and Bob `bob`.
    public static Played play(InetSocketAddress address, String code, Supplier<CompletableFuture<SeriesResult>> result,
                              Identity ann, Identity bob, Transport transport) throws Exception {
        var pool = DeckPool.standard();
        var annPlays = new SeriesPlayer(41);
        var bobPlays = new SeriesPlayer(42, view -> view.snapshot().round() == 2);
        var bobBack = new SeriesPlayer(43);
        try (var annClient = LobbyClient.join(Joining.of(transport, address, ann, Tables.CARDS), ANNS_RATING, annPlays,
                annPlays);
             var bobClient = LobbyClient.join(Joining.of(transport, LobbyCode.parse(code), bob, Tables.CARDS),
                     BOBS_RATING, bobPlays, bobPlays)) {
            annPlays.attach(annClient);
            bobPlays.attach(bobClient);
            annPlays.lobby.await(view -> view.entrants().size() == 2);
            annClient.ready(true);
            bobClient.ready(true);
            annPlays.lobby.await(view -> view.entrants().size() == 2
                    && view.entrants().stream().allMatch(EntrantView::ready));
            annClient.start();
            annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
            var annsProblems = annClient.submit(built(pool, "nr-siege", "ng-knights", "sk-alchemy"))
                    .get(Tables.SECONDS, TimeUnit.SECONDS);
            var bobsProblems = bobClient.submit(built(pool, "mo-carapace", "st-elves", "ng-control"))
                    .get(Tables.SECONDS, TimeUnit.SECONDS);
            for (int i = 0; i < Tables.SECONDS * 50 && !bobPlays.left(); i++) {
                Thread.sleep(20);
            }
            if (!bobPlays.left()) {
                throw new AssertionError("Bob never reached Round 2");
            }
            var lastSeen = bobPlays.views.getLast();
            annPlays.lobby.await(view -> view.entrants().size() == 2 && !view.entrants().get(1).present());
            try (var again = LobbyClient.join(Joining.of(transport, address, bob, Tables.CARDS), BOBS_RATING, bobBack,
                    bobBack)) {
                bobBack.attach(again);
                var played = result.get().get(Tables.SECONDS, TimeUnit.SECONDS);
                annPlays.awaitOver();
                bobBack.awaitOver();
                return new Played(played, annPlays, bobPlays, bobBack, annsProblems, bobsProblems, lastSeen);
            }
        }
    }

    /// Decks built from the full card pool: the Predefined lists `ids`, under names of the player's.
    private static List<DeckChoice> built(DeckPool pool, String... ids) {
        var decks = new ArrayList<DeckChoice>();
        for (var id : ids) {
            decks.add(new Built("My " + id, pool.find(id).orElseThrow().list()));
        }
        return decks;
    }
}
