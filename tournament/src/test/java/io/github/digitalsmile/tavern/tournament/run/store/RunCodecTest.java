package io.github.digitalsmile.tavern.tournament.run.store;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.run.CurrentCup;
import io.github.digitalsmile.tavern.tournament.run.FinishedCup;
import io.github.digitalsmile.tavern.tournament.run.Run;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.CupStakes;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Payout;
import io.github.digitalsmile.tavern.tournament.stake.Pot;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Run file (ADR 0168): a Run reads back as it was written, at the hub and inside a Match.
@Tag("data")
class RunCodecTest {

    private static final RunCodec CODEC = new RunCodec(Roster.standard(), DeckPool.standard());

    @TempDir
    Path dir;

    private static Run sample() {
        return RunSaves.classicMatch();
    }

    private static Run modern() {
        return RunSaves.modernMatch();
    }

    @Test
    void aRunReadsBackAsItWasWritten() {
        var run = sample();
        assertEquals(run, CODEC.read(JsonReader.parse(JsonWriter.pretty(CODEC.write(run)))));
        var hub = run.withCurrent(run.current().orElseThrow().withMatch(Optional.empty()));
        assertEquals(hub, CODEC.read(CODEC.write(hub)), "at the hub, no Match in progress");
    }

    @Test
    void aGatheredCupsPeopleByesAndRuleReadBack() {
        // a multiplayer Cup (ADR 0202): two people, a Character and a bye, one Series played
        var run = RunSaves.gathered();
        assertEquals(run, CODEC.read(JsonReader.parse(JsonWriter.pretty(CODEC.write(run)))));
    }

    @Test
    void aModernRunReadsBackWithItsCollectionsAllowancesAndBuiltDecks() {
        var run = modern();
        var json = JsonWriter.pretty(CODEC.write(run));
        assertTrue(json.contains("\"offFaction\": \"free\""), json);
        assertTrue(json.contains("\"modern\""), json);
        var read = CODEC.read(JsonReader.parse(json));
        assertEquals(run, read);
        assertEquals(run.holdings(), read.holdings());
        assertEquals(run.current().orElseThrow().series().orElseThrow().lineupA().decks().getFirst().list(),
                read.current().orElseThrow().series().orElseThrow().lineupA().decks().getFirst().list(),
                "a built deck keeps its list and order");
        var limited = run.withCurrent(new CurrentCup(
                run.current().orElseThrow().cup(), run.current().orElseThrow().lineup(), Optional.empty(), 0, 0,
                Optional.empty(), OffFaction.LIMITED, Optional.empty()));
        assertEquals(limited, CODEC.read(CODEC.write(limited)));
    }

    @Test
    void aModernCupsStakesPotEscrowLedgerAndPayoutReadBack() {
        var run = modern();
        var current = run.current().orElseThrow();
        var holdings = run.holdings().orElseThrow();
        var zyvik = current.cup().characters().getFirst().id();
        int card = holdings.of(zyvik).collection().unbound().copies().keySet().iterator().next();
        var moved = holdings.move(List.of(new Transfer(card, zyvik, Transfer.POT)));
        var pot = Pot.EMPTY.with(zyvik, Stake.of(card));
        var rules = new StakeRules(true, Band.II, Payout.WINNER_TAKES_ALL);
        for (var escrow : List.<Escrow>of(new Escrow.Held(Band.II, Stake.of(1), Stake.tradeUp(2, 3)),
                new Escrow.Unstaked(Escrow.Why.DECLINED), new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND))) {
            var staked = run.withHoldings(moved).withCurrent(new CurrentCup(current.cup(), current.lineup(),
                    current.series(), current.playerPoints(), current.opponentPoints(), current.match(),
                    current.offFaction(), Optional.of(new CupStakes(rules, pot, Optional.of(escrow)))));
            assertEquals(staked, CODEC.read(JsonReader.parse(JsonWriter.pretty(CODEC.write(staked)))), escrow.toString());
        }
        var unset = run.withCurrent(current.withoutSeries().withMatch(Optional.empty()));
        var waiting = unset.withCurrent(new CurrentCup(current.cup(), current.lineup(), Optional.empty(), 0, 0,
                Optional.empty(), current.offFaction(), Optional.of(CupStakes.entered(rules, pot))));
        assertEquals(waiting, CODEC.read(CODEC.write(waiting)), "the Stakes not set yet");
        var finished = new FinishedCup(current.cup().rules(), 4, List.of("player"), Placing.WINNER, 100,
                List.of(new Transfer(card, Transfer.POT, "player")));
        var paidOut = new Run(run.seed(), run.mode(), List.of(finished), run.current(), run.matches(), run.holdings());
        assertEquals(paidOut, CODEC.read(CODEC.write(paidOut)));
    }

    /// The enums' words, as every Run file so far has them.
    @Test
    void theEnumsAreWrittenAsTheirWords() {
        var classic = JsonWriter.compact(CODEC.write(sample()));
        for (var word : List.of("\"mode\":\"classic\"", "\"faction\":\"scoiatael\"", "\"faction\":\"northern-realms\"",
                "\"faction\":\"nilfgaard\"", "\"bracket\":\"league\"", "\"bracket\":\"knockout\"")) {
            assertTrue(classic.contains(word), word + " in " + classic);
        }
        assertTrue(classic.matches(".*\"placing\":\"(winner|finalist|semifinalist|none)\".*"), classic);
        var run = modern();
        var current = run.current().orElseThrow();
        var staked = run.withCurrent(new CurrentCup(current.cup(), current.lineup(), current.series(),
                current.playerPoints(), current.opponentPoints(), current.match(), current.offFaction(),
                Optional.of(new CupStakes(new StakeRules(true, Band.II, Payout.WINNER_TAKES_ALL), Pot.EMPTY,
                        Optional.of(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND))))));
        var modern = JsonWriter.compact(CODEC.write(staked));
        for (var word : List.of("\"mode\":\"modern\"", "\"payout\":\"winner-takes-all\"",
                "\"why\":\"no-shared-band\"")) {
            assertTrue(modern.contains(word), word + " in " + modern);
        }
    }

    @Test
    void aSchemaOneRunStillReads() {
        var json = JsonWriter.compact(CODEC.write(sample()));
        assertTrue(json.contains("\"schema\":3"), json);
        assertEquals(sample(), CODEC.read(JsonReader.parse(json.replace("\"schema\":3", "\"schema\":1"))));
        assertTrue(!json.contains("offFaction") && !json.contains("modern"), "a Classic Run writes as before");
    }

    @Test
    void aBrokenRunIsRefused() {
        var json = JsonWriter.compact(CODEC.write(sample()));
        for (var broken : List.of(json.replace("\"schema\": 3", "\"schema\": 9").replace("\"schema\":3", "\"schema\":9"),
                json.replace("nr-siege", "nr-nowhere"), json.replace("\"velerad\"", "\"nobody\""))) {
            if (!broken.equals(json)) {
                assertThrows(JsonException.class, () -> CODEC.read(JsonReader.parse(broken)), broken);
            }
        }
        // read as the record codec reads (ADR 0229): a member it does not know, a pair of three, a kind of none
        for (var broken : List.of(json.replace("\"seed\":42", "\"seed\":42,\"extra\":1"),
                json.replace("\"wins\":[1,2]", "\"wins\":[1,2,0]"), json.replace("\"kind\":\"tier\"", "\"kind\":\"rank\""),
                json.replace("\"winner\":\"b\"", "\"winner\":\"B\""))) {
            assertTrue(!broken.equals(json), broken);
            assertThrows(JsonException.class, () -> CODEC.read(JsonReader.parse(broken)), broken);
        }
    }

    @Test
    void anOlderSchemaIsMigratedByWhatItLacks() {
        var classic = (JsonObject) CODEC.write(sample());
        var one = new LinkedHashMap<>(classic.members());
        one.put("schema", JsonValue.of(1));
        assertEquals(classic, RunCodec.migrate(new JsonObject(one)), "a Classic Run of schema 1 only says so");
        var modern = (JsonObject) CODEC.write(modern());
        var two = new LinkedHashMap<>(modern.members());
        two.put("schema", JsonValue.of(2));
        var world = new LinkedHashMap<>(modern.object("modern").members());
        assertEquals(new JsonArray(List.of()), world.remove("ledger"));
        two.put("modern", new JsonObject(world));
        assertEquals(modern, RunCodec.migrate(new JsonObject(two)), "a schema 2 world has moved no card");
        assertSame(modern, RunCodec.migrate(modern));
    }

    @Test
    void theFileStoreKeepsDeletesAndRefusesAnUnreadableRun() throws IOException {
        var store = FileRunStore.beside(dir.resolve("profile.json"), CODEC);
        assertEquals(dir.resolve(FileRunStore.FILE), store.file());
        assertTrue(store.load().isEmpty());
        store.save(sample());
        assertEquals(Optional.of(sample()), store.load());
        store.delete();
        assertTrue(store.load().isEmpty());
        Files.writeString(store.file(), "{");
        assertThrows(RunStoreException.class, store::load);
    }
}
