package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.host.fixture.PassivePlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.fixture.RawClient;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The leak test of ADR 0093 on the wire (ADR 0197): the bytes a Seat's client receives, every frame
/// of them, are the same whatever the cards the other Seat keeps hidden. The first Seat plays at
/// random through a client that reads raw frames; the second keeps its hand and passes.
@Tag("data")
class WireLeakTest {

    private static final int SEEDS = 4;

    private final ScriptRegistry scripts = ScriptRegistry.standard();

    @Test
    void aSeatsBytesDoNotDependOnTheOtherHandOrDeckOrder() throws Exception {
        var theirs = Tables.NILFGAARD;
        for (long seed = 1; seed <= SEEDS; seed++) {
            var plain = play(seed, theirs);
            var reordered = play(seed, new Deck(theirs.leader(), theirs.stratagem(), theirs.cards().reversed()));
            var replaced = play(seed, swapped(theirs, Tables.NORTHERN));
            assertSame(plain, reordered, "seed " + seed + ": the deck order leaks");
            assertSame(plain, replaced, "seed " + seed + ": the other cards leak");
            assertTrue(plain.size() > 20, "seed " + seed + ": " + plain.size() + " frames");
        }
    }

    private static void assertSame(List<byte[]> expected, List<byte[]> actual, String message) {
        for (int i = 0; i < Math.min(expected.size(), actual.size()); i++) {
            assertArrayEquals(expected.get(i), actual.get(i), message + ", frame " + i);
        }
        assertEquals(expected.size(), actual.size(), message + ", frames");
    }

    /// Every frame the first Seat's client got, up to and without the replay, which names both decks.
    private List<byte[]> play(long seed, Deck theirs) throws Exception {
        var engine = Tables.engine();
        try (var server = MatchServer.builder(engine, Tables.setup(seed, theirs)).remote(Seat.FIRST).remote(Seat.SECOND)
                .cards(Tables.FINGERPRINT).viewSeed(seed * 31).verifyViews(true).start();
             var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION, Identity.create("Ann"), Tables.FINGERPRINT, false));
            raw.nextFrame().orElseThrow();
            try (var passive = MatchClient.join(Tables.joining(server.address(), Identity.create("Bob")), new PassivePlayer())) {
                assertEquals(Viewer.SECOND, passive.welcome().get(Tables.SECONDS, TimeUnit.SECONDS));
                return frames(raw, new RandomAgent(seed));
            }
        }
    }

    private static List<byte[]> frames(RawClient raw, RandomAgent random) throws IOException {
        var frames = new ArrayList<byte[]>();
        while (true) {
            var frame = raw.nextFrame().orElseThrow(() -> new AssertionError("closed before the replay"));
            switch (raw.decode(frame)) {
                case Released _ -> {
                    return frames;
                }
                case Asked(var prompt, var _) -> raw.send(new Act(prompt.sequence(), random.pick(prompt.legalActions())));
                default -> {
                }
            }
            frames.add(frame);
        }
    }

    /// `deck` with every card replaced by one of `other`'s, except the cards that act at the start of the
    /// game: those show from the deck (their creations change the deck's size, which is public).
    private Deck swapped(Deck deck, Deck other) {
        var replacements = other.cards().stream().filter(card -> !actsAtTheStart(card)).iterator();
        var cards = new ArrayList<CardDef>();
        for (var card : deck.cards()) {
            cards.add(actsAtTheStart(card) || !replacements.hasNext() ? card : replacements.next());
        }
        return new Deck(deck.leader(), deck.stratagem(), cards);
    }

    private boolean actsAtTheStart(CardDef card) {
        var script = scripts.byCardId().get(card.id());
        return script != null && (script.has(Trigger.GAME_START) || script.has(Trigger.START_PLACEMENT));
    }
}
