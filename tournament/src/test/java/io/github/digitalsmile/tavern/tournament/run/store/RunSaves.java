package io.github.digitalsmile.tavern.tournament.run.store;

import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.ModernFixtures;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.cup.TierRange;
import io.github.digitalsmile.tavern.tournament.run.CurrentCup;
import io.github.digitalsmile.tavern.tournament.run.FinishedCup;
import io.github.digitalsmile.tavern.tournament.run.MatchInProgress;
import io.github.digitalsmile.tavern.tournament.run.Run;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.SeriesMatch;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.CupStakes;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Payout;
import io.github.digitalsmile.tavern.tournament.stake.Pot;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/// The Runs of the saved Run files under `saves/` (ADR 0229): Classic and Modern Runs at every stage the game
/// saves them, each built here the way the game builds it. The files were written by the Run codec of schema 3
/// as it stood before it was rewritten over the record codec; the `schema-1-` and `schema-2-` files are those
/// Runs as the codecs of schemas 1 and 2 wrote them.
final class RunSaves {

    /// The current schema's files by name, each with its Run.
    static final Map<String, Supplier<Run>> CURRENT = current();
    /// The older schemas' files by name, each with the Run of the current file it was made from.
    static final Map<String, Supplier<Run>> OLDER = Map.of(
            "schema-1-classic-match", RunSaves::classicMatch,
            "schema-1-classic-finished", RunSaves::classicFinished,
            "schema-2-modern-match", RunSaves::modernMatch,
            "schema-2-modern-limited", RunSaves::modernLimited);

    private RunSaves() {
    }

    private static Map<String, Supplier<Run>> current() {
        var saves = new LinkedHashMap<String, Supplier<Run>>();
        saves.put("classic-new", () -> Run.classic(42));
        saves.put("classic-entered", RunSaves::classicEntered);
        saves.put("classic-finished", RunSaves::classicFinished);
        saves.put("classic-match", RunSaves::classicMatch);
        saves.put("classic-hub", RunSaves::classicHub);
        saves.put("gathered", RunSaves::gathered);
        saves.put("modern-new", RunSaves::modernNew);
        saves.put("modern-match", RunSaves::modernMatch);
        saves.put("modern-limited", RunSaves::modernLimited);
        saves.put("modern-stakes-waiting", RunSaves::modernStakesWaiting);
        saves.put("modern-escrow-held", () -> modernStaked(new Escrow.Held(Band.II, Stake.of(1), Stake.tradeUp(2, 3))));
        saves.put("modern-escrow-declined", () -> modernStaked(new Escrow.Unstaked(Escrow.Why.DECLINED)));
        saves.put("modern-escrow-no-shared-band", () -> modernStaked(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND)));
        saves.put("modern-paid-out", RunSaves::modernPaidOut);
        return Map.copyOf(saves);
    }

    static Lineup lineup(String... ids) {
        return new Lineup(List.of(ids).stream().map(id -> DeckPool.standard().find(id).orElseThrow()).toList());
    }

    /// A League of four over: every Series to the higher seed.
    private static Cup firstCup() {
        var first = Cup.create(new CupRules(4, new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2),
                Optional.of(Faction.NILFGAARD)), BracketKind.LEAGUE, SeriesFormat.BO1), Roster.standard(),
                Calibration.standard(), 3);
        while (!first.over()) {
            for (var fixture : first.bracket().pending()) {
                first = first.record(fixture, new SeriesOutcome(Side.A, 1, 0, 150, 20));
            }
        }
        return first;
    }

    /// A Classic Run in its first Cup, nothing played yet.
    static Run classicEntered() {
        var cup = Cup.create(CupPreset.HIGH_STAKES.rules(), Roster.standard(), Calibration.standard(), 9);
        return Run.classic(42).enter(CurrentCup.entered(cup, lineup("nr-siege", "ng-knights")));
    }

    /// A Classic Run back at the hub after its first Cup, in none.
    static Run classicFinished() {
        var run = Run.classic(42).enter(CurrentCup.entered(firstCup(), lineup("st-elves")))
                .played(new RunMatch(Faction.SCOIATAEL, 20, false));
        return run.withCurrent(run.current().orElseThrow().withCup(firstCup())).finishCup();
    }

    /// A Run with a finished Cup, and in a High Stakes Cup with a Series half played and a Match in progress.
    static Run classicMatch() {
        var roster = Roster.standard();
        var run = classicFinished();
        var cup = Cup.create(CupPreset.HIGH_STAKES.rules(), roster, Calibration.standard(), run.nextCupSeed());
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

    /// [#classicMatch] at the hub, no Match in progress.
    static Run classicHub() {
        var run = classicMatch();
        return run.withCurrent(run.current().orElseThrow().withMatch(Optional.empty()));
    }

    /// A multiplayer Cup (ADR 0202): two people, a Character and a bye, one Series played.
    static Run gathered() {
        var josta = new Entrant.Seated(Roster.standard().find("josta").orElseThrow());
        var seeded = List.<Entrant>of(josta, new Entrant.Person(0), new Entrant.Person(1), Entrant.BYE);
        var cup = Cup.gathered(new CupRules(4, new FieldRule.Gathered(), BracketKind.KNOCKOUT, SeriesFormat.BO1), 7,
                seeded);
        cup = cup.record(cup.peoplesPending().getFirst(), new SeriesOutcome(Side.B, 0, 1, 0, 120));
        return Run.classic(5).enter(CurrentCup.entered(cup, lineup("st-elves")));
    }

    /// A Modern Run before its first Cup: the player's starting Collection.
    static Run modernNew() {
        return Run.modern(77, ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE),
                ModernFixtures.starting("ng-knights", OffFaction.FREE)));
    }

    /// A Modern Run in its first Cup under `free`: the Characters' Collections taken up, a Series of built decks
    /// half played and a Match in progress.
    static Run modernMatch() {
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

    /// [#modernMatch]'s Cup under `limited`, no Series begun.
    static Run modernLimited() {
        var run = modernMatch();
        var current = run.current().orElseThrow();
        return run.withCurrent(new CurrentCup(current.cup(), current.lineup(), Optional.empty(), 0, 0,
                Optional.empty(), OffFaction.LIMITED, Optional.empty()));
    }

    private static final StakeRules STAKES = new StakeRules(true, Band.II, Payout.WINNER_TAKES_ALL);

    /// The first Character's Unbound card.
    private static int card(Run run) {
        var zyvik = run.current().orElseThrow().cup().characters().getFirst().id();
        return run.holdings().orElseThrow().of(zyvik).collection().unbound().copies().keySet().stream()
                .min(Integer::compare).orElseThrow();
    }

    private static String zyvik(Run run) {
        return run.current().orElseThrow().cup().characters().getFirst().id();
    }

    /// [#modernMatch] with Stakes on: the first Character paid a card into the Pot, the ledger says so, and the
    /// player's Series has `escrow`.
    static Run modernStaked(Escrow escrow) {
        var run = modernMatch();
        var current = run.current().orElseThrow();
        int card = card(run);
        var moved = run.holdings().orElseThrow().move(List.of(new Transfer(card, zyvik(run), Transfer.POT)));
        var pot = Pot.EMPTY.with(zyvik(run), Stake.of(card));
        return run.withHoldings(moved).withCurrent(new CurrentCup(current.cup(), current.lineup(), current.series(),
                current.playerPoints(), current.opponentPoints(), current.match(), current.offFaction(),
                Optional.of(new CupStakes(STAKES, pot, Optional.of(escrow)))));
    }

    /// [#modernMatch]'s Cup with Stakes before the player's Series' are set.
    static Run modernStakesWaiting() {
        var run = modernMatch();
        var current = run.current().orElseThrow();
        var pot = Pot.EMPTY.with(zyvik(run), Stake.of(card(run)));
        return run.withCurrent(new CurrentCup(current.cup(), current.lineup(), Optional.empty(), 0, 0,
                Optional.empty(), current.offFaction(), Optional.of(CupStakes.entered(STAKES, pot))));
    }

    /// [#modernMatch] with a finished Cup whose Pot was paid out to the player.
    static Run modernPaidOut() {
        var run = modernMatch();
        var current = run.current().orElseThrow();
        var finished = new FinishedCup(current.cup().rules(), 4, List.of("player"), Placing.WINNER, 100,
                List.of(new Transfer(card(run), Transfer.POT, "player")));
        return new Run(run.seed(), run.mode(), List.of(finished), run.current(), run.matches(), run.holdings());
    }
}
