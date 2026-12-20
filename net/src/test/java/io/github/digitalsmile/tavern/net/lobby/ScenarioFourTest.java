package io.github.digitalsmile.tavern.net.lobby;

import io.github.digitalsmile.tavern.net.fixture.OpenOneOnOne;
import io.github.digitalsmile.tavern.net.fixture.ScenarioFourChecks;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.server.LobbyServer;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Game-flow's scenario 4, "Open 1×1", headless between two clients on an embedded host (ADR 0200):
///
/// > The player picks New game → Multiplayer → Host, Modern Mode, rule set `open`, Bo3 Conquest with one
/// > Ban, and shares the lobby code. A Remote player joins. Both build Lineups from the full card pool at
/// > the standard allowance; the Deck validator … checks them. Each bans one deck. Clients send Intents
/// > and render only their own View. One player drops in Round 2, reconnects inside the grace period and
/// > receives a View snapshot. After the Series both receive the replays and their Score with the `E`
/// > factor. There is no Stake, no Collection, and no Dossier is written.
///
/// The same on a dedicated `tavern-host` is `:dedicated`'s `ScenarioFourOnTavernHostTest` (ADR 0201).
@Tag("data")
class ScenarioFourTest {

    @Test
    void openOneOnOneOnAnEmbeddedHost() throws Exception {
        var ann = Identity.create("Ann");
        var bob = Identity.create("Bob");
        assertEquals(MultiplayerRules.OPEN, OpenOneOnOne.SETUP.rules());
        // Ann hosts in her own process
        try (var host = LobbyServer.builder(OpenOneOnOne.SETUP, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD,
                ann.id()).cards(Tables.FINGERPRINT).verifyViews(true).grace(Duration.ofSeconds(60)).start()) {
            var played = OpenOneOnOne.play(host.address(), host.code().orElseThrow(), () -> host.series(0), ann, bob,
                    Transport.PLAIN);
            ScenarioFourChecks.check(played);
        }
    }
}
