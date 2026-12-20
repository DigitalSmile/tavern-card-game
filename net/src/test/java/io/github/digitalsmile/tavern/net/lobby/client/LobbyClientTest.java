package io.github.digitalsmile.tavern.net.lobby.client;

import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.net.fixture.SeenLobbies;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.HoldingState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.SeriesState;
import io.github.digitalsmile.tavern.net.transport.Frames;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class LobbyClientTest {

    @Test
    void aNewDeckPhaseClearsThePreviousCupAndMatchButKeepsTheHolding() throws Exception {
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1);
        var cup = new CupView(setup.bracket(), setup.format(), List.of(), List.of(), List.of(), -1, true,
                Optional.empty());
        var series = new SeriesView(setup.format(), new Pair<>(List.of(), List.of()),
                new Pair<>(List.of(), List.of()), List.of(), SeriesStep.OVER, Side.A, new Pair<>(false, false),
                Optional.empty(), Optional.empty(), Optional.empty(), new Pair<>(0, 0), Optional.empty());
        var holding = new HoldingView(new CardCollection(CardStock.EMPTY, CardStock.EMPTY), 125, List.of());
        var pass = new Pass();
        var prompt = new Prompt(Seat.FIRST, 1, List.of(pass));
        var views = new SeenLobbies();
        var loopback = InetAddress.getLoopbackAddress();
        try (var host = new ServerSocket(0, 1, loopback);
             var client = LobbyClient.join(Tables.joining(new InetSocketAddress(loopback, host.getLocalPort()),
                     Identity.create("Ann")), views);
             var peer = host.accept(); var output = new DataOutputStream(peer.getOutputStream())) {
            send(output, new Asked(prompt, Optional.of(Duration.ofSeconds(30))), new SeriesState(series),
                    new CupState(cup), new HoldingState(holding), lobby(setup, LobbyPhase.OVER));
            views.await(view -> view.phase() == LobbyPhase.OVER);
            assertEquals(Optional.of(cup), client.cup());
            assertEquals(Optional.of(series), client.series());
            assertEquals(Optional.of(prompt), client.prompt());
            assertTrue(client.deadline().isPresent());
            var pending = client.submit(pass);

            send(output, lobby(setup, LobbyPhase.DECKS));
            views.await(view -> view.phase() == LobbyPhase.DECKS);

            assertTrue(client.cup().isEmpty());
            assertTrue(client.series().isEmpty());
            assertTrue(client.prompt().isEmpty());
            assertTrue(client.deadline().isEmpty());
            assertTrue(pending.isCompletedExceptionally());
            assertEquals(Optional.of(holding), client.holding());
        }
    }

    private static Lobby lobby(GameSetup setup, LobbyPhase phase) {
        return new Lobby(new LobbyView(Optional.empty(), setup, phase, List.of(), -1, Optional.empty()));
    }

    private static void send(DataOutputStream output, ServerMessage... messages) throws IOException {
        var codec = Protocol.codec(Tables.DATA.pool());
        for (var message : messages) {
            var payload = JsonWriter.compact(codec.write(ServerMessage.class, message));
            Frames.write(output, payload.getBytes(StandardCharsets.UTF_8));
        }
    }
}
