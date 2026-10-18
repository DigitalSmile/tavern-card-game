package io.github.digitalsmile.gwent.tournament.run.store;

import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.collection.CardCollection;
import io.github.digitalsmile.gwent.tournament.collection.ModernFixtures;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.cup.TierRange;
import io.github.digitalsmile.gwent.tournament.run.CurrentCup;
import io.github.digitalsmile.gwent.tournament.run.FinishedCup;
import io.github.digitalsmile.gwent.tournament.run.MatchInProgress;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.CupStakes;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;
import io.github.digitalsmile.gwent.tournament.stake.Payout;
import io.github.digitalsmile.gwent.tournament.stake.Pot;
import io.github.digitalsmile.gwent.tournament.stake.Stake;
import io.github.digitalsmile.gwent.tournament.stake.StakeRules;
import io.github.digitalsmile.gwent.tournament.stake.Transfer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Run file (ADR 0168): a Run reads back as it was written, at the hub and inside a Match.
@Tag("data")
class RunCodecTest {

    private static final RunCodec CODEC = new RunCodec(Roster.standard(), DeckPool.standard());

    @TempDir
    Path dir;

    private static Lineup lineup(String... ids) {
        return new Lineup(List.of(ids).stream().map(id -> DeckPool.standard().find(id).orElseThrow()).toList());
    }

    /// A Run with a finished Cup, and in a High Stakes Cup with a Series half played and a Match in progress.
    static Run sample() {
        var roster = Roster.standard();
        var calibration = Calibration.standard();
        var first = Cup.create(new CupRules(4, new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2),
                Optional.of(Faction.NILFGAARD)), BracketKind.LEAGUE, SeriesFormat.BO1), roster, calibration, 3);
        while (!first.over()) {
            for (var fixture : first.bracket().pending()) {
                first = first.record(fixture, new SeriesOutcome(Side.A, 1, 0, 150, 20));
            }
        }
        var run = Run.classic(42).enter(CurrentCup.entered(first, lineup("st-elves")))
                .played(new RunMatch(Faction.SCOIATAEL, 20, false));
        run = run.withCurrent(run.current().orElseThrow().withCup(first)).finishCup();
        var cup = Cup.create(CupPreset.HIGH_STAKES.rules(), roster, calibration, run.nextCupSeed());
        var other = cup.othersPending().getFirst();
        cup = cup.record(other, new SeriesOutcome(Side.B, 1, 2, 300, 340));
        var series = Series.of(SeriesFormat.BO3, lineup("mo-swarm", "sk-pirates"), lineup("nr-siege", "ng-knights"))
                .play(new SeriesMatch("mo-swarm", "nr-siege", Optional.of(Side.B)));
        var replay = new Replay(99, DeckPool.standard().find("ng-knights").orElseThrow().list(),
                DeckPool.standard().find("mo-swarm").orElseThrow().list(), List.of());
        var current = CurrentCup.entered(cup, lineup("nr-siege", "ng-knights")).withSeries(series, 160, 0)
                .withMatch(Optional.of(new MatchInProgress("ng-knights", "mo-swarm", replay)));
        return run.enter(current).played(new RunMatch(Faction.NORTHERN_REALMS, 160, true));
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
        var josta = new Entrant.Seated(Roster.standard().find("josta").orElseThrow());
        var seeded = List.<Entrant>of(josta, new Entrant.Person(0), new Entrant.Person(1), Entrant.BYE);
        var cup = Cup.gathered(new CupRules(4, new FieldRule.Gathered(), BracketKind.KNOCKOUT, SeriesFormat.BO1), 7,
                seeded);
        cup = cup.record(cup.peoplesPending().getFirst(), new SeriesOutcome(Side.B, 0, 1, 0, 120));
        var run = Run.classic(5).enter(CurrentCup.entered(cup, lineup("st-elves")));
        assertEquals(run, CODEC.read(JsonReader.parse(JsonWriter.pretty(CODEC.write(run)))));
    }

    /// A Modern Run in its first Cup under `free`: the Characters' Collections taken up, a Series of built decks
    /// half played and a Match in progress.
    static Run modern() {
        var siege = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var knights = ModernFixtures.starting("ng-knights", OffFaction.FREE);
        var cup = Cup.create(CupPreset.HIGH_STAKES.rules(), Roster.standard(), Calibration.standard(), 5);
        var holdings = ModernFixtures.start(siege, knights).entered(cup.characters(), character ->
                CardCollection.character(character.deck().list(), ModernFixtures.DECKS.pool(character,
                        ModernFixtures.COLLECTIBLE)));
        var lineup = new Lineup(List.of(siege, knights));
        var theirs = new Lineup(List.of(ModernFixtures.starting("mo-swarm", OffFaction.FREE),
                DeckPool.standard().find("sk-pirates").orElseThrow()));
        var series = Series.of(SeriesFormat.BO3, theirs, lineup)
                .play(new SeriesMatch("mo-swarm", "nr-siege", Optional.of(Side.B)));
        var replay = new Replay(99, knights.list(), theirs.decks().getFirst().list(), List.of());
        var current = CurrentCup.entered(cup, lineup, OffFaction.FREE).withSeries(series, 160, 0)
                .withMatch(Optional.of(new MatchInProgress("ng-knights", "mo-swarm", replay)));
        return Run.modern(77, holdings).enter(current).played(new RunMatch(Faction.NORTHERN_REALMS, 160, true));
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
