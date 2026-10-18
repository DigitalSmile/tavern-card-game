package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.GreedyBuilder;
import io.github.digitalsmile.gwent.roster.build.search.SearchSettings;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.collection.ModernFixtures;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.gwent.tournament.lineup.ModernLineups;
import io.github.digitalsmile.gwent.tournament.run.store.FileRunStore;
import io.github.digitalsmile.gwent.tournament.run.store.RunCodec;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.Side;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;
import io.github.digitalsmile.gwent.tournament.stake.Stake;
import io.github.digitalsmile.gwent.tournament.stake.StakeChoices;
import io.github.digitalsmile.gwent.tournament.stake.StakeRules;
import io.github.digitalsmile.gwent.tournament.stake.Transfer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.ToDoubleFunction;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/// M12's exit criterion (plan v1.0, ADR 0188): "game-flow scenarios 2 and 3 run as tests, and a whole Modern Cup
/// runs headless". The starting allowance is checked against the Starter pool in `StartingAllowanceTest`.
///
/// The player's Matches are played on Match Hosts as the match screen plays them. The player's Seat holds a
/// strong stand-in where the scenario has the player win, and one that passes at once where it has them lose.
/// The Run is played through its session, as the pages play it.
class M12ExitTest {

    @TempDir
    Path dir;

    private final ProfileStore profiles = ProfileStore.inMemory();

    private static final CupRules TAVERN = CupPreset.TAVERN_CUP.rules();
    private static final StakeChoices CHOICES = new StakeChoices(ModernFixtures.DECKS);
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);
    private static final int START = ModernFixtures.ALLOWANCE.person();
    /// The candidate Run seeds scenario 3 tries, in order, until one plays as the scenario tells. Every change to
    /// the Characters' strength or decks moves the Cups, so the walk starts at the candidate that played it last
    /// ([#SCENARIO_3_FROM]) and goes on past it when that one no longer does.
    private static final int TRIES = 40;
    /// The first candidate that played scenario 3 on the fourth calibration's Budgets and Elos (2026-10-12, ADR 0107);
    /// in the three before it Irina loses before the semi-final. ADR 0203's start, 13,851,445, no longer seeds the Cup
    /// the scenario needs.
    private static final long SCENARIO_3_FROM = 13_858_155L;

    private RunSession session(Run run, ExecutorService executor, SearchSettings search) {
        var store = FileRunStore.beside(dir.resolve("profile.json"), new RunCodec(Roster.standard(), RunFixtures.decks()));
        var services = new RunServices(RunFixtures.ENGINE, Roster.standard(), RunFixtures.decks(), Calibration.standard(),
                RunFixtures.EFFORT, profiles, store, RunFixtures.COLLECTIBLE, search);
        return new RunSession(run, services, executor);
    }

    private static CardDef card(int id) {
        return RunFixtures.DATA.pool().require(id);
    }

    private static long offFaction(Deck deck) {
        var home = deck.leader().faction();
        return deck.cards().stream().filter(card -> card.faction() != home && card.faction() != Faction.NEUTRAL).count();
    }

    /// Scenario 2's starting deck: "from the Starter pool under the starting Provision allowance, with Home faction
    /// Northern Realms and six Off-faction cards". The greedy pass around Northern Realms' starter leader, the
    /// Off-faction cards first: under `limited` it takes six, each a provision dearer than under `free`.
    static PredefinedDeck startingDeck() {
        var archetype = DeckPool.standard().find("nr-starter").orElseThrow();
        var own = archetype.deck(RunFixtures.DATA.pool());
        var ratings = ModernFixtures.DECKS.ratings();
        ToDoubleFunction<CardDef> value = found -> (found.faction() != Faction.NORTHERN_REALMS
                && found.faction() != Faction.NEUTRAL ? 1_000 : 0) + ratings.of(archetype.id(), found.id());
        var built = new GreedyBuilder(RunFixtures.DATA.pool(), RuleSet.STANDARD).build(own.leader(), own.stratagem(),
                ModernFixtures.STARTER.stock(RuleSet.STANDARD), new DeckRules(OffFaction.LIMITED, START), value).orElseThrow();
        return archetype.withList(DeckList.of(built));
    }

    /// The Run seeds whose Tavern Cup draws Zyvik as the player's first opponent and Irina Renarde in the next
    /// quarter-final, and whose whole field can pay a band I card into the Pot.
    static LongStream candidates() {
        return candidates(0);
    }

    /// The candidates from `from` on.
    static LongStream candidates(long from) {
        var holdings = ModernFixtures.start(startingDeck());
        return LongStream.iterate(from, seed -> seed + 1).filter(seed -> {
            var cup = Cup.create(TAVERN, Roster.standard(), Calibration.standard(), Run.modern(seed, holdings).nextCupSeed());
            var first = cup.bracket().fixtures().stream().filter(fixture -> fixture.round() == 0).toList();
            var mine = first.stream().filter(fixture -> fixture.has(Entrant.PLAYER)).findFirst().orElseThrow();
            if (!PlayerSeries.opponent(mine).id().equals("zyvik")) {
                return false;
            }
            var next = first.get(mine.slot() ^ 1);
            if (!next.a().id().equals("irina-renarde") && !next.b().id().equals("irina-renarde")) {
                return false;
            }
            return cup.characters().stream().allMatch(M12ExitTest::pays);
        });
    }

    /// Whether `character` can pay a band I card into the Pot out of the Unbound pool it enters with.
    private static boolean pays(CharacterProfile character) {
        var unbound = CardStock.EMPTY.plus(ModernFixtures.DECKS.pool(character, ModernFixtures.COLLECTIBLE).stream()
                .map(CardDef::id).toList());
        return CHOICES.pot(character, Band.I, unbound).isPresent();
    }

    /// A Match host for the player's Match of `plan`, `player` in the first Seat.
    private static MatchHost host(MatchPlan plan, Agent player) {
        var catalog = RunFixtures.ENGINE.catalog();
        var setup = new MatchSetup(RuleSet.STANDARD, plan.seed(), plan.playerDeck().deck(catalog),
                plan.opponentDeck().deck(catalog));
        return MatchHost.builder(RunFixtures.ENGINE, setup)
                .seat(Seat.FIRST, new CharacterOccupant(player))
                .seat(Seat.SECOND, new CharacterOccupant(plan.opponent().agent(RunFixtures.ENGINE, plan.seed() + 2,
                        Dossier.EMPTY, RunFixtures.EFFORT, null)))
                .start();
    }

    /// A Match of `plan` the player wins: a Master stands in for them, from another seed until it wins.
    private static Replay won(MatchPlan plan) {
        var master = Roster.standard().all().stream().filter(found -> found.tier() == StrengthTier.T4).findFirst()
                .orElseThrow().withDeck(plan.playerDeck());
        double effort = 300.0 / master.thinking().iterations();
        for (int attempt = 0; attempt < 12; attempt++) {
            var host = host(plan, master.agent(RunFixtures.ENGINE, plan.seed() * 7 + attempt, Dossier.EMPTY, effort, null));
            host.run(5_000);
            if (host.over() && host.result().orElseThrow().winner() == 0) {
                return host.replay();
            }
        }
        return fail("the stand-in won no Match of seed " + plan.seed());
    }

    /// A Match of `plan` the player loses: they pass at once, every Round.
    private static Replay lost(MatchPlan plan) {
        var host = host(plan, (state, legal) -> legal.stream().filter(action -> action instanceof Action.EndMulligan
                || action instanceof Action.Pass).findFirst().orElse(legal.getFirst()));
        host.run(5_000);
        assertTrue(host.over());
        assertTrue(host.result().orElseThrow().winner() != 0, "the player lost");
        return host.replay();
    }

    /// Plays the player's Series under way to its end, winning or losing it.
    private static void playSeries(RunSession session, boolean win) {
        var fixture = session.playerFixture().orElseThrow();
        var side = PlayerSeries.side(fixture);
        while (session.playerFixture().filter(fixture::equals).isPresent()) {
            var plan = session.nextMatch(session.series().remaining(side).decks().getFirst());
            session.played(plan, win ? won(plan) : lost(plan), Difficulty.NORMAL);
        }
    }

    /// The Unbound cards everyone holds, and the Pot's while it is not paid out: Stakes and the Pot only move them.
    private static int unboundAndPot(Run run) {
        int unbound = run.holdings().orElseThrow().entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum();
        int pot = run.current().flatMap(CurrentCup::stakes).map(stakes -> stakes.pot().cards().size()).orElse(0);
        return unbound + pot;
    }

    /// The player's deck `deck` with `card` fitted in for the first card it can replace legally.
    private static DeckList fitted(RunSession session, PredefinedDeck deck, int card) {
        var list = deck.list();
        for (int i = 0; i < list.cardIds().size(); i++) {
            var cards = new ArrayList<>(list.cardIds());
            cards.set(i, card);
            var candidate = new DeckList(list.leaderId(), list.stratagemId(), cards);
            if (session.problems(deck.withList(candidate), OffFaction.FREE).isEmpty()) {
                return candidate;
            }
        }
        return fail("no card of " + deck.id() + " makes room for " + card);
    }

    /// Scenario 2 up to the player's first Series won and the card fitted, on the Run seeded `seed`.
    private record Opening(RunSession session, int stake, int won, PredefinedDeck deck) {
    }

    private Opening opening(long seed, ExecutorService executor) {
        // The player builds a starting deck from the Starter pool under the starting Provision allowance, with Home
        // faction Northern Realms and six Off-faction cards; the Deck validator accepts it under off-faction = free.
        var deck = startingDeck();
        var built = deck.deck(RunFixtures.DATA.pool());
        assertEquals(Faction.NORTHERN_REALMS, built.leader().faction());
        assertEquals(6, offFaction(built));
        assertTrue(built.cards().stream().allMatch(found -> ModernFixtures.STARTER.contains(found.id())));
        assertEquals(List.of(), VALIDATOR.validate(built, new DeckRules(OffFaction.FREE, START)));
        // The deck becomes the Collection.
        var start = ModernFixtures.start(deck);
        assertEquals(CardStock.of(deck.list()), start.player().collection().all());
        var session = session(Run.modern(seed, start), executor, SearchSettings.OFF);
        // All eight entrants pay a band I card into the Pot.
        var stakes = StakeRules.standard(TAVERN);
        assertEquals(Band.I, stakes.pot());
        var pot = CHOICES.cheapest(Band.I, start.player().collection().unbound()).orElseThrow();
        session.enter(TAVERN, OffFaction.FREE, stakes, Lineup.of(deck), Optional.of(pot));
        var paid = session.run().current().orElseThrow().stakes().orElseThrow().pot();
        assertEquals(8, paid.paid().size(), "all eight pay");
        paid.paid().values().forEach(stake -> assertEquals(List.of(Band.I), stake.cards().stream()
                .map(found -> Band.of(card(found).provision()).orElseThrow()).toList()));
        // In the Run hub the Bracket shows Zyvik first.
        var fixture = session.playerFixture().orElseThrow();
        var zyvik = PlayerSeries.opponent(fixture);
        assertEquals("zyvik", zyvik.id());
        // The Stake band is II: the player stakes an Unbound card, a starter gold; Zyvik stakes his Signature card,
        // and both are held in escrow.
        session.series();
        var offer = session.stakeOffer().orElseThrow();
        assertTrue(offer.bands().contains(Band.II), offer.bands().toString());
        int gold = offer.offered().copies().keySet().stream()
                .filter(found -> card(found).color() == CardColor.GOLD && Band.of(card(found).provision()).equals(Optional.of(Band.II)))
                .min(Comparator.naturalOrder()).orElseThrow();
        assertTrue(ModernFixtures.STARTER.contains(gold), "a starter gold");
        session.stake(Band.II, Stake.of(gold));
        var held = (Escrow.Held) session.escrow().orElseThrow();
        var side = PlayerSeries.side(fixture);
        var theirs = side == Side.A ? held.b() : held.a();
        var signature = ModernFixtures.DECKS.signature(zyvik, ModernFixtures.COLLECTIBLE).orElseThrow().id();
        assertEquals(Stake.of(signature), theirs, "Zyvik stakes his Signature card");
        int cards = unboundAndPot(session.run());
        // The player wins the Series: Zyvik's Stake moves into the player's Collection, the allowance rises by 2.
        playSeries(session, true);
        var after = session.run();
        assertEquals(1, after.holdings().orElseThrow().player().collection().unbound().of(signature));
        assertEquals(START + 2, after.allowance(Entrant.PLAYER).orElseThrow());
        assertEquals(cards, unboundAndPot(after), "the Stake only moved");
        // Back in the Run hub the player fits the new card into the deck.
        var lineup = after.current().orElseThrow().lineup().decks().getFirst();
        session.repair(lineup.id(), fitted(session, lineup, signature));
        var repaired = session.run().current().orElseThrow().lineup().decks().getFirst();
        assertTrue(repaired.list().cardIds().contains(signature));
        assertEquals(List.of(), session.flagged());
        return new Opening(session, gold, signature, repaired);
    }

    @Test
    void scenario2TheStartOfAModernRun() {
        profiles.save(Profile.empty());
        try (var executor = Executors.newFixedThreadPool(2)) {
            opening(candidates().findFirst().orElseThrow(), executor).session().stop();
        }
    }

    @Test
    void scenario3ALostSeriesAndTheNextCup() throws Exception {
        var tried = new ArrayList<String>();
        for (long seed : candidates(SCENARIO_3_FROM).limit(TRIES).toArray()) {
            profiles.save(Profile.empty());
            try (var executor = Executors.newFixedThreadPool(2)) {
                var why = scenario3(seed, executor);
                if (why.isEmpty()) {
                    return;
                }
                tried.add(seed + ": " + why.get());
            }
        }
        fail("no Run seed played scenario 3: " + tried);
    }

    /// Scenario 3 on the Run seeded `seed`; why it did not play as the scenario tells, if it did not.
    private Optional<String> scenario3(long seed, ExecutorService executor) throws InterruptedException {
        var opening = opening(seed, executor);
        var session = opening.session();
        try {
            // In the semi-final of the same Tavern Cup Irina Renarde plays a deck her Deck builder (AI) assembled
            // from her Collection.
            session.awaitOthers();
            var fixture = session.playerFixture().orElseThrow();
            var irina = PlayerSeries.opponent(fixture);
            if (!irina.id().equals("irina-renarde")) {
                return Optional.of("the semi-final against " + irina.id());
            }
            var side = PlayerSeries.side(fixture);
            var series = session.series();
            var hers = series.lineup(side.other()).decks().getFirst();
            var holdings = session.run().holdings().orElseThrow();
            var holding = holdings.of(irina.id());
            var stock = CardStock.of(irina.deck().list()).plus(holding.collection().unbound());
            assertEquals(List.of(), VALIDATOR.validate(hers.deck(RunFixtures.DATA.pool()),
                    new DeckRules(OffFaction.FREE, holding.allowance())), "a legal deck");
            CardStock.of(hers.list()).copies().forEach((found, copies) -> assertTrue(copies <= stock.of(found),
                    "from her Collection: " + found));
            // The player loses the Series and the Stake: a card of a cost they hold no spare of, the one Irina values
            // most.
            var offer = session.stakeOffer().orElseThrow();
            var collection = holdings.player().collection();
            var uses = new HashMap<Integer, Integer>();
            opening.deck().list().cardIds().forEach(found -> uses.merge(found, 1, Integer::sum));
            var spareCosts = collection.all().copies().entrySet().stream()
                    .filter(entry -> entry.getValue() > uses.getOrDefault(entry.getKey(), 0))
                    .map(entry -> card(entry.getKey()).provision()).toList();
            var value = ModernFixtures.DECKS.value(irina);
            var lost = offer.offered().copies().keySet().stream()
                    .filter(found -> !spareCosts.contains(card(found).provision()))
                    .filter(found -> Band.of(card(found).provision()).filter(offer.bands()::contains).isPresent())
                    .max(Comparator.comparingDouble((Integer found) -> value.applyAsDouble(card(found)))
                            .thenComparing(Comparator.reverseOrder())).orElseThrow();
            var band = Band.of(card(lost).provision()).orElseThrow();
            session.stake(band, Stake.of(lost));
            var paidIn = session.run().current().orElseThrow().stakes().orElseThrow().pot().paid().get(Entrant.PLAYER.id());
            playSeries(session, false);
            // The Cup is over for the player; the entry Stake stays in the Pot, and with no spare card of that cost the
            // hole in the deck is filled with a Conscript, a Bound card.
            assertTrue(session.playerFixture().isEmpty(), "out of the Cup");
            var now = session.run();
            assertEquals(paidIn, now.current().orElseThrow().stakes().orElseThrow().pot().paid().get(Entrant.PLAYER.id()));
            assertEquals(1, now.holdings().orElseThrow().wonFrom(irina.id(), Entrant.PLAYER.id()).getOrDefault(lost, 0));
            var deck = now.current().orElseThrow().lineup().decks().getFirst();
            assertFalse(deck.list().cardIds().contains(lost), "the lost card left the deck");
            var bound = now.holdings().orElseThrow().player().collection().bound();
            var counts = new HashMap<Integer, Integer>();
            deck.list().cardIds().forEach(found -> counts.merge(found, 1, Integer::sum));
            opening.deck().list().cardIds().forEach(found -> counts.merge(found, -1, Integer::sum));
            var conscript = counts.entrySet().stream().filter(entry -> entry.getValue() > 0).map(entry -> entry.getKey())
                    .toList();
            assertEquals(1, conscript.size(), "one card filled the hole: " + conscript);
            assertTrue(ModernFixtures.STARTER.isConscript(conscript.getFirst()), "a Conscript");
            assertTrue(bound.of(conscript.getFirst()) > 0, "Bound");
            assertEquals(List.of(), session.flagged(), "repaired at once");
            // The Tournament Controller finishes the other Series; Irina wins the Cup, picks her five cards from the Pot
            // of eight before the runner-up and third place, and her deck is rebuilt.
            session.awaitOthers();
            assertTrue(session.cupOver());
            var standings = session.run().current().orElseThrow().cup().bracket().standings();
            if (!standings.getFirst().id().equals(irina.id())) {
                return Optional.of(standings.getFirst().id() + " won the Cup");
            }
            var finished = session.finishCup();
            assertEquals(8, finished.pot().size());
            assertEquals(irina.id(), finished.pot().getFirst().to(), "the winner picks first");
            assertEquals(5, finished.pot().stream().filter(transfer -> transfer.to().equals(irina.id())).count());
            assertEquals(2, finished.pot().stream().filter(transfer -> transfer.to().equals(standings.get(1).id())).count());
            var ended = session.run().holdings().orElseThrow();
            var richer = ended.of(irina.id()).collection().unbound();
            finished.pot().stream().filter(transfer -> transfer.to().equals(irina.id()))
                    .forEach(transfer -> assertTrue(richer.of(transfer.card()) > 0, "her Collection holds " + transfer.card()));
            var rebuilt = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, ended, OffFaction.FREE)
                    .of(irina, 1).decks().getFirst();
            var richerStock = CardStock.of(irina.deck().list()).plus(richer);
            CardStock.of(rebuilt.list()).copies().forEach((found, copies) -> assertTrue(copies <= richerStock.of(found)));
            // The player enters a custom Cup in the same Run: a league of six, Bo3 Conquest, Lineups of two decks
            // (Northern Realms and Nilfgaard) without Bans. Collections and allowances carry over.
            var field = new ArrayList<CharacterProfile>();
            field.add(irina);
            standings.stream().filter(entrant -> entrant instanceof Entrant.Seated && !entrant.id().equals(irina.id()))
                    .limit(4).forEach(entrant -> field.add(((Entrant.Seated) entrant).character()));
            var custom = new CupRules(6, new FieldRule.HandPicked(field), BracketKind.LEAGUE, SeriesFormat.BO3);
            assertEquals(0, custom.format().bans());
            int allowance = session.run().allowance(Entrant.PLAYER).orElseThrow();
            var mine = session.run().holdings().orElseThrow().player();
            var nilfgaard = ModernFixtures.MODERN.player(DeckPool.standard().find("ng-starter").orElseThrow(),
                    mine.collection().all(), new DeckRules(OffFaction.FREE, allowance)).orElseThrow();
            var lineup = new Lineup(List.of(deck, DeckPool.standard().find("ng-starter").orElseThrow()
                    .withList(DeckList.of(nilfgaard))));
            var customStakes = StakeRules.standard(custom);
            var pot = CHOICES.cheapest(customStakes.pot(), mine.collection().unbound());
            var irinaBefore = session.run().holdings().orElseThrow().of(irina.id());
            session.enter(custom, OffFaction.FREE, customStakes, lineup, pot);
            var entered = session.run();
            assertEquals(allowance, entered.allowance(Entrant.PLAYER).orElseThrow(), "the allowance carries over");
            assertEquals(irinaBefore.allowance(), entered.holdings().orElseThrow().of(irina.id()).allowance());
            var irinaPaid = entered.current().orElseThrow().stakes().orElseThrow().pot().paid().get(irina.id());
            var irinaNow = entered.holdings().orElseThrow().of(irina.id()).collection().unbound();
            var expected = irinaBefore.collection().unbound().copies();
            expected.forEach((found, copies) -> assertEquals(copies - (irinaPaid == null ? 0
                    : (int) irinaPaid.cards().stream().filter(paid -> paid.equals(found)).count()), irinaNow.of(found),
                    "her Collection carries over: " + found));
            // And Irina must stake the card she took first.
            while (true) {
                session.awaitOthers();
                var next = session.playerFixture();
                if (next.isEmpty()) {
                    return Optional.of("the league never brought Irina");
                }
                var opponent = PlayerSeries.opponent(next.get());
                var begun = session.series();
                var stakeOffer = session.stakeOffer();
                if (!opponent.id().equals(irina.id())) {
                    if (stakeOffer.isPresent()) {
                        session.declineStake();
                    }
                    playSeries(session, false);
                    continue;
                }
                if (session.run().holdings().orElseThrow().wonFrom(irina.id(), Entrant.PLAYER.id()).isEmpty()) {
                    return Optional.of("Irina lost the card she took before she met the player again");
                }
                // she stakes out of her Lineup (game-flow 4.3: "one Unbound card of that band from its Lineup")
                var hersLineup = begun.lineup(PlayerSeries.side(next.get()).other());
                if (hersLineup.decks().stream().noneMatch(held -> held.list().cardIds().contains(lost))) {
                    return Optional.of("Irina's rebuilt Lineup left out the card she took");
                }
                var bands = stakeOffer.orElseThrow().bands();
                assertTrue(bands.contains(band), "both cover the band of the card she took: " + bands);
                session.stake(band, CHOICES.cheapest(band, stakeOffer.get().offered()).orElseThrow());
                var escrow = (Escrow.Held) session.escrow().orElseThrow();
                var hersNow = PlayerSeries.side(next.get()) == Side.A ? escrow.b() : escrow.a();
                assertEquals(Stake.of(lost), hersNow, "Irina stakes the card she took first");
                return Optional.empty();
            }
        } finally {
            session.stop();
        }
    }

    @Test
    void aWholeModernCupRunsHeadless() throws Exception {
        profiles.save(Profile.empty());
        try (var executor = Executors.newFixedThreadPool(2)) {
            // given: a Modern Run whose player starts with two decks from the Starter pool, entering High Stakes with
            // Stakes, its T3 Characters searching their swaps
            var northern = ModernFixtures.starting("nr-siege", OffFaction.FREE);
            var nilfgaard = ModernFixtures.starting("ng-tactics", OffFaction.FREE);
            var start = ModernFixtures.start(northern, nilfgaard);
            var session = session(Run.modern(12, start), executor, new SearchSettings(2, 0.1, 20, 2, 2));
            var rules = CupPreset.HIGH_STAKES.rules();
            var stakes = StakeRules.standard(rules);
            var pot = CHOICES.cheapest(stakes.pot(), start.player().collection().unbound());
            session.enter(rules, OffFaction.FREE, stakes, new Lineup(List.of(northern, nilfgaard)), pot);
            assertTrue(session.run().current().orElseThrow().cup().characters().stream()
                    .anyMatch(character -> character.tier() == StrengthTier.T3), "a T3 searches");
            int cards = unboundAndPot(session.run());
            var standIn = RunFixtures.character("aldert-geert");
            // when: the player's Series are played, each staked at the highest band, and the Cup to its end
            while (true) {
                session.awaitOthers();
                if (session.playerFixture().isEmpty()) {
                    break;
                }
                assertTrue(session.flagged().isEmpty(), "the player's decks are repaired");
                var fixture = session.playerFixture().get();
                var side = PlayerSeries.side(fixture);
                session.series();
                session.stakeOffer().ifPresent(offer -> session.stake(offer.bands().getFirst(),
                        CHOICES.cheapest(offer.bands().getFirst(), offer.offered()).orElseThrow()));
                while (session.playerFixture().filter(fixture::equals).isPresent()) {
                    var plan = session.nextMatch(session.series().remaining(side).decks().getFirst());
                    var host = RunFixtures.host(plan, standIn);
                    host.run(5_000);
                    assertTrue(host.over());
                    session.played(plan, host.replay(), Difficulty.NORMAL);
                }
                assertEquals(cards, unboundAndPot(session.run()), "Stakes only move cards");
            }
            session.awaitOthers();
            assertTrue(session.cupOver());
            assertEquals(cards, unboundAndPot(session.run()), "the Characters' Stakes only move cards");
            assertTrue(session.run().holdings().orElseThrow().ledger().stream()
                    .anyMatch(transfer -> !transfer.from().equals(Transfer.POT) && !transfer.to().equals(Transfer.POT)),
                    "Stakes changed hands");
            // then: the Pot is paid out, every card is where the ledger says, and the Run reads back as it is
            for (var played : session.watched().values()) {
                assertFalse(played.replays().isEmpty());
            }
            var paid = session.run().current().orElseThrow().stakes().orElseThrow().pot();
            var finished = session.finishCup();
            assertEquals(paid.cards().size(), finished.pot().size());
            assertEquals(cards, unboundAndPot(session.run()), "the Pot is all paid out");
            var store = FileRunStore.beside(dir.resolve("profile.json"), new RunCodec(Roster.standard(), RunFixtures.decks()));
            assertEquals(session.run(), store.load().orElseThrow());
            session.stop();
        }
    }
}
