package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.roster.build.search.SearchSettings;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.play.SeatAgents;
import io.github.digitalsmile.tavern.tournament.run.store.FileRunStore;
import io.github.digitalsmile.tavern.tournament.run.store.RunCodec;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;

/// The headless table the Run tests play the player's Matches on: a Character stands in for the player in
/// the first Seat, at a fiftieth of its Budget like the Characters across.
final class RunFixtures {

    static final CardData DATA = CardData.standard();
    static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    static final double EFFORT = 0.02;
    static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();

    private RunFixtures() {
    }

    static CharacterProfile character(String id) {
        return Roster.standard().find(id).orElseThrow();
    }

    /// A Match of `plan` with `standIn` in the player's Seat, from its saved start when it has one, played
    /// for at most `actions` actions.
    static MatchHost host(MatchPlan plan, CharacterProfile standIn) {
        var catalog = ENGINE.catalog();
        var setup = new MatchSetup(RuleSet.STANDARD, plan.seed(), plan.playerDeck().deck(catalog),
                plan.opponentDeck().deck(catalog));
        return MatchHost.builder(ENGINE, setup)
                .seat(Seat.FIRST, new CharacterOccupant(standIn.withDeck(plan.playerDeck()).agent(ENGINE, plan.seed() + 1,
                        Dossier.EMPTY, EFFORT, null)))
                .seat(Seat.SECOND, new CharacterOccupant(plan.opponent().agent(ENGINE, plan.seed() + 2, Dossier.EMPTY,
                        EFFORT, null)))
                .resume(plan.resume().map(saved -> saved.replay().actions()).orElse(List.of()))
                .start();
    }

    static DeckPool decks() {
        return DeckPool.standard();
    }

    /// The Run store beside a profile in `dir`.
    static FileRunStore store(Path dir) {
        return FileRunStore.beside(dir.resolve("profile.json"), new RunCodec(Roster.standard(), decks()));
    }

    /// A session of `run` on the game's roster and calibration, keeping its Run in `dir`.
    static RunSession session(Run run, Path dir, ProfileStore profiles, ExecutorService executor,
                              SearchSettings search) {
        var services = new RunServices(ENGINE, Roster.standard(), decks(), Calibration.standard(), EFFORT, profiles,
                store(dir), COLLECTIBLE, search);
        return new RunSession(run, services, executor);
    }

    /// A session as [#session(Run, Path, ProfileStore, ExecutorService, SearchSettings)] whose Characters' Seats in
    /// the Cups' other Series are played by `agents`.
    static RunSession session(Run run, Path dir, ProfileStore profiles, ExecutorService executor,
                              SearchSettings search, SeatAgents agents) {
        var services = new RunServices(ENGINE, Roster.standard(), decks(), Calibration.standard(), agents, profiles,
                store(dir), COLLECTIBLE, search);
        return new RunSession(run, services, executor);
    }

    /// The Unbound cards everyone holds, and the Pot's while it is not paid out: Stakes and the Pot only move them.
    static int unboundAndPot(Run run) {
        int unbound = run.holdings().orElseThrow().entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum();
        int pot = run.current().flatMap(CurrentCup::stakes).map(stakes -> stakes.pot().cards().size()).orElse(0);
        return unbound + pot;
    }
}
