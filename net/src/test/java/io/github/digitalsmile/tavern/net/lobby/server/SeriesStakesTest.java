package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.ModernSeries;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Stake step of a person's Series in a multiplayer `run` (game-flow 4.3, ADR 0231).
@Tag("data")
class SeriesStakesTest {

    private static final GameSetup SETUP = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1);
    private static final Entrant.Person ANN = new Entrant.Person(0);
    private static final Entrant.Person BOB = new Entrant.Person(1);

    private final Lineup anns = lineup("nr-siege");
    private final Lineup bobs = lineup("ng-knights");
    private final ModernSeries modern = new ModernSeries(CharacterLineups.standard(), RunCards.SUPPORT.decks(),
            OffFaction.FREE, SETUP.terms().stakes(), Optional.empty());
    private final Holdings holdings = Holdings.people(SETUP.terms().allowances(), Map.of(ANN.id(),
                    RunCards.SUPPORT.person(anns), BOB.id(), RunCards.SUPPORT.person(bobs)))
            .entered(List.of(Roster.standard().find("josta").orElseThrow()), RunCards.SUPPORT::collection,
                    SETUP.terms().allowances().person());

    private static Lineup lineup(String archetype) {
        return assertInstanceOf(Legal.class, RunCards.check().check(SETUP,
                List.of(RunCards.starting(SETUP, archetype)))).lineup();
    }

    private SeriesStakes people() {
        return SeriesStakes.open(modern, holdings, new Fixture(0, 0, ANN, BOB), new Pair<>(anns, bobs));
    }

    @Test
    void bothPeopleStakeACardOfTheHighestBandTheyCoverAndSeeTheOthersOnceBothAreIn() {
        var stakes = people();
        var view = stakes.view(Side.A);
        assertFalse(stakes.settled());
        var band = view.band().orElseThrow();
        var choices = RunCards.SUPPORT.stakeChoices();
        assertEquals(choices.bands(view.offered(), stakes.view(Side.B).offered()).getFirst(), band, "the highest");
        assertEquals(choices.offered(RunCards.SUPPORT.person(anns), anns), view.offered());
        assertEquals(choices.options(band, view.offered()), view.options());
        assertEquals(new Pair<>(false, false), view.chosen());
        var notHers = Stake.of(RunCards.SUPPORT.person(anns).bound().copies().keySet().iterator().next());
        assertFalse(stakes.put(Side.A, Optional.of(notHers)), "a Bound card is no Stake");
        var hers = view.options().getFirst();
        assertTrue(stakes.put(Side.A, Optional.of(hers)));
        assertFalse(stakes.put(Side.A, Optional.of(hers)), "staked already");
        var bobSees = stakes.view(Side.B);
        assertEquals(new Pair<>(true, false), bobSees.chosen());
        assertEquals(Optional.empty(), bobSees.yours());
        assertEquals(Optional.empty(), bobSees.escrow(), "Ann's Stake stays hidden until both are in");
        var his = bobSees.options().getFirst();
        assertTrue(stakes.put(Side.B, Optional.of(his)));
        assertEquals(Optional.of(new Escrow.Held(band, hers, his)), stakes.escrow());
        assertEquals(stakes.escrow(), stakes.view(Side.B).escrow(), "both shown before the first Match");
    }

    @Test
    void aPersonWhoDeclinesSettlesTheSeriesWithoutStakes() {
        var stakes = people();
        assertTrue(stakes.put(Side.B, Optional.empty()));
        assertEquals(Optional.of(new Escrow.Unstaked(Escrow.Why.DECLINED)), stakes.escrow());
        assertTrue(stakes.escrow().orElseThrow().declined());
        assertFalse(stakes.put(Side.A, Optional.of(stakes.view(Side.A).options().getFirst())), "settled");
    }

    @Test
    void whenTheTimeRunsOutWhoeverHasNotStakedPutsTheCheapestStake() {
        var stakes = people();
        var view = stakes.view(Side.A);
        var band = view.band().orElseThrow();
        var hers = view.options().getLast();
        stakes.put(Side.A, Optional.of(hers));
        stakes.timeout();
        var choices = RunCards.SUPPORT.stakeChoices();
        assertEquals(Optional.of(new Escrow.Held(band, hers,
                choices.cheapest(band, stakes.view(Side.B).offered()).orElseThrow())), stakes.escrow());
    }

    @Test
    void aCharacterStakesAtOnceByItsOrder() {
        var josta = Roster.standard().find("josta").orElseThrow();
        var hers = modern.lineups(holdings).of(josta, 1);
        var fixture = new Fixture(0, 0, ANN, new Entrant.Seated(josta));
        var stakes = SeriesStakes.open(modern, holdings, fixture, new Pair<>(anns, hers));
        var view = stakes.view(Side.A);
        if (view.band().isEmpty()) {
            assertEquals(Optional.of(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND)), stakes.escrow());
            return;
        }
        assertEquals(new Pair<>(false, true), view.chosen(), "the Character staked");
        assertTrue(stakes.put(Side.A, Optional.of(view.options().getFirst())));
        var held = assertInstanceOf(Escrow.Held.class, stakes.escrow().orElseThrow());
        assertEquals(modern.stake(holdings, josta, hers, ANN, view.band().get()), held.b());
    }

    @Test
    void entrantsWhoShareNoBandPlayForNothingAtFullScore() {
        var offered = RunCards.SUPPORT.stakeChoices().offered(RunCards.SUPPORT.person(anns), anns);
        var stakes = new SeriesStakes(RunCards.SUPPORT.stakeChoices(), new Pair<>(CardStock.EMPTY, offered), Map.of());
        assertTrue(stakes.settled());
        assertEquals(Optional.of(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND)), stakes.escrow());
        assertFalse(stakes.escrow().orElseThrow().declined());
        assertEquals(Optional.empty(), stakes.view(Side.B).band());
        assertEquals(List.of(), stakes.view(Side.B).options());
    }
}
