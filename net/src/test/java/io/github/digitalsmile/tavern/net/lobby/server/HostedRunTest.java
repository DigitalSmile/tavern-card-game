package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NoSuchDeck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotOwned;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.OtherLeader;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A multiplayer `run` on its host: the start, the Pot paid in, flagged decks and repairs (ADR 0231).
@Tag("data")
class HostedRunTest {

    private static final GameSetup SETUP = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1);
    private static final Entrant.Person ANN = new Entrant.Person(0);
    private static final Entrant.Person BOB = new Entrant.Person(1);
    private static final CharacterProfile JOSTA = Roster.standard().find("josta").orElseThrow();

    private final Lineup anns = lineup("nr-siege");
    private final Lineup bobs = lineup("ng-knights");
    private final Stake annPays = RunCards.SUPPORT.stakeChoices().options(Band.I,
            RunCards.SUPPORT.person(anns).unbound()).getFirst();

    private static Lineup lineup(String archetype) {
        return assertInstanceOf(Legal.class, RunCards.check().check(SETUP,
                List.of(RunCards.starting(SETUP, archetype)))).lineup();
    }

    /// A connection that is never started: what the run sends to it is queued only.
    private static Connection<ClientMessage, ServerMessage> connection() throws IOException {
        return new Connection<>(new Socket(), Protocol.codec(Tables.DATA.pool()), ClientMessage.class,
                ServerMessage.class, Protocol.CLIENT_FRAME_LIMIT);
    }

    private static Member member(String name, Lineup lineup, Optional<Stake> pot) throws IOException {
        var member = new Member(UUID.randomUUID(), name, connection());
        member.lineup(lineup, pot);
        return member;
    }

    private static int unbound(Holdings holdings) {
        return holdings.entrants().values().stream().mapToInt(holding -> holding.collection().unbound().size()).sum();
    }

    @Test
    void eachPersonStartsWithTheirLineupsCardsEachCharacterWithItsOwnAndThePotIsPaidIn() throws IOException {
        var ann = member("Ann", anns, Optional.of(annPays));
        var bob = member("Bob", bobs, Optional.empty());
        var run = new HostedRun(SETUP, RunCards.SUPPORT, CharacterLineups.standard(), List.of(ann, bob), List.of(JOSTA));
        var holdings = run.opening();
        var allowances = SETUP.terms().allowances();
        assertEquals(allowances.person(), holdings.of(ANN).allowance());
        assertEquals(allowances.person(), holdings.of(BOB).allowance());
        assertEquals(allowances.start(JOSTA.tier(), allowances.person()), holdings.of(JOSTA.id()).allowance());
        assertEquals(RunCards.SUPPORT.person(bobs), holdings.of(BOB).collection(), "Bob paid nothing");
        var annStart = RunCards.SUPPORT.person(anns);
        assertEquals(annStart.unbound().size() - annPays.cards().size(), holdings.of(ANN).collection().unbound().size());
        // the Pot holds what Ann and Josta paid; Bob cannot win it
        var pot = run.pot(entrant -> entrant.equals(ANN) ? 0 : entrant.equals(BOB) ? 1 : 2);
        assertTrue(pot.payers().contains(0));
        assertFalse(pot.payers().contains(1));
        assertTrue(pot.cards().containsAll(annPays.cards()));
        assertEquals(Map.of(), pot.taken(), "nothing paid out before the end");
        // no card made or lost: the Unbound cards are the Pot's or someone's
        int before = annStart.unbound().size() + RunCards.SUPPORT.person(bobs).unbound().size()
                + RunCards.SUPPORT.collection(JOSTA).unbound().size();
        assertEquals(before, unbound(holdings) + pot.cards().size());
        // Ann's deck that held the card she paid was repaired out of what she holds now
        var check = RunCards.SUPPORT.deckCheck();
        for (var deck : ann.lineup().orElseThrow().decks()) {
            assertEquals(List.of(), check.problems(deck.deck(Tables.DATA.pool()), holdings.of(ANN), SETUP.offFaction()));
        }
        var view = run.view(holdings, ann);
        assertEquals(holdings.of(ANN).collection(), view.collection());
        assertEquals(allowances.person(), view.allowance());
        assertTrue(view.decks().stream().noneMatch(deck -> deck.flagged()));
        assertTrue(run.ready(holdings, new Fixture(0, 0, ANN, BOB)));
    }

    @Test
    void withStakesOffNobodyPaysIntoAPot() throws IOException {
        var off = SETUP.withTerms(SETUP.terms().withStakes(StakeRules.OFF));
        var ann = member("Ann", anns, Optional.empty());
        var bob = member("Bob", bobs, Optional.empty());
        var run = new HostedRun(off, RunCards.SUPPORT, CharacterLineups.standard(), List.of(ann, bob), List.of(JOSTA));
        assertEquals(List.of(), run.pot(_ -> 0).cards());
        assertEquals(RunCards.SUPPORT.collection(JOSTA), run.opening().of(JOSTA.id()).collection());
    }

    @Test
    void aDeckHoldingACardItsPersonLostIsFlaggedAndHoldsTheirSeries() throws IOException {
        var ann = member("Ann", anns, Optional.empty());
        var bob = member("Bob", bobs, Optional.empty());
        var run = new HostedRun(SETUP, RunCards.SUPPORT, CharacterLineups.standard(), List.of(ann, bob), List.of());
        var holdings = run.opening();
        var collection = holdings.of(ANN).collection();
        var lost = collection.unbound().copies().keySet().iterator().next();
        var copies = new TreeMap<>(collection.unbound().copies());
        copies.remove(lost);
        var lacking = holdings.with(ANN, new CardCollection(collection.bound(), new CardStock(copies)));
        assertTrue(run.view(lacking, ann).decks().getFirst().flagged());
        assertFalse(run.ready(lacking, new Fixture(0, 0, ANN, BOB)));
        assertTrue(run.ready(lacking, new Fixture(0, 0, new Entrant.Seated(JOSTA), BOB)), "Bob's decks are whole");
    }

    @Test
    void aRepairKeepsTheDecksLeaderAndWhatItsPersonHolds() throws IOException {
        var ann = member("Ann", anns, Optional.empty());
        var bob = member("Bob", bobs, Optional.empty());
        var run = new HostedRun(SETUP, RunCards.SUPPORT, CharacterLineups.standard(), List.of(ann, bob), List.of());
        var holdings = run.opening();
        var deck = ann.lineup().orElseThrow().decks().getFirst();
        var list = deck.list();
        assertEquals(List.of(new NoSuchDeck("nope")), run.repair(holdings, ann, "nope", list));
        var bobsLeader = bobs.decks().getFirst().list().leaderId();
        assertEquals(List.of(new OtherLeader(0)), run.repair(holdings, ann,
                deck.id(), new DeckList(bobsLeader, list.stratagemId(), list.cardIds())));
        var held = holdings.of(ANN).collection().all();
        var foreign = Tables.COLLECTIBLE.stream().map(card -> card.id()).filter(id -> held.of(id) == 0)
                .filter(id -> RunCards.SUPPORT.catalog().require(id).faction() == deck.faction())
                .findFirst().orElseThrow();
        var cards = new ArrayList<>(list.cardIds());
        cards.set(0, foreign);
        var problems = run.repair(holdings, ann, deck.id(), new DeckList(list.leaderId(), list.stratagemId(), cards));
        assertTrue(problems.stream().anyMatch(problem -> problem instanceof NotOwned(int at, int card, int _, int _)
                && at == 0 && card == foreign), problems.toString());
        assertEquals(List.of(), run.repair(holdings, ann, deck.id(), list));
        assertEquals(list, ann.lineup().orElseThrow().decks().getFirst().list());
    }
}
