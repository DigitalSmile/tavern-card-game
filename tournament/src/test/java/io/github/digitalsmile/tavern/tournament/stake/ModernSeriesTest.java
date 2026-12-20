package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.collection.ModernFixtures;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Series of a Modern Cup: its Lineups, its Stakes and what its end moves (game-flow 4.3, ADR 0185).
@Tag("data")
class ModernSeriesTest {

    private static CharacterProfile character(String id) {
        return Roster.standard().find(id).orElseThrow();
    }

    private static CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(),
                ModernFixtures.DECKS.pool(character, ModernFixtures.COLLECTIBLE));
    }

    private static ModernSeries series(StakeRules stakes) {
        return new ModernSeries(CharacterLineups.standard(), ModernFixtures.DECKS, OffFaction.FREE, stakes, Optional.empty());
    }

    private static Holdings holdings(List<CharacterProfile> characters) {
        return ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(characters, ModernSeriesTest::collection);
    }

    @Test
    void twoCharactersStakeAtTheHighestBandBothCoverAndTheWinnerTakesTheLosersStake() {
        var a = character("cedric");
        var b = character("irina-renarde");
        var holdings = holdings(List.of(a, b));
        var stakes = StakeRules.standard(CustomCup.DEFAULT.rules());
        var prepared = series(stakes).prepare(holdings, a, b, 1);
        assertEquals(series(stakes).lineups(holdings).of(a, 1), prepared.a(), "the Lineups rebuilt from their cards");
        var choices = series(stakes).choices();
        var bands = choices.bands(choices.offered(holdings.of(a.id()).collection(), prepared.a()),
                choices.offered(holdings.of(b.id()).collection(), prepared.b()));
        if (bands.isEmpty()) {
            assertEquals(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND), prepared.escrow());
            return;
        }
        var held = assertInstanceOf(Escrow.Held.class, prepared.escrow());
        assertEquals(bands.getFirst(), held.band());
        assertTrue(choices.valid(held.a(), held.band(), choices.offered(holdings.of(a.id()).collection(), prepared.a())));
        // when: B wins
        var fixture = new Fixture(0, 0, new Entrant.Seated(a), new Entrant.Seated(b));
        var aSide = Side.A;
        var winnerSide = Side.B;
        var after = series(stakes).settle(holdings, fixture, held, new SeriesOutcome(winnerSide, 0, 1, 0, 0));
        var lost = aSide == Side.A ? held.a() : held.b();
        for (int card : lost.cards()) {
            assertTrue(after.of(b.id()).collection().unbound().of(card) > holdings.of(b.id()).collection().unbound().of(card));
        }
        assertEquals(holdings.of(b.id()).allowance() + 2, after.of(b.id()).allowance());
        assertEquals(holdings.of(a.id()).allowance(), after.of(a.id()).allowance());
        assertEquals(lost.cards().size(), after.ledger().size());
    }

    @Test
    void withStakesOffNothingIsStakedAndOnlyTheAllowanceMoves() {
        var a = character("cedric");
        var b = character("irina-renarde");
        var holdings = holdings(List.of(a, b));
        var prepared = series(StakeRules.OFF).prepare(holdings, a, b, 1);
        assertEquals(new Escrow.Unstaked(Escrow.Why.STAKES_OFF), prepared.escrow());
        assertTrue(series(StakeRules.OFF).offer(holdings, prepared.a(), b, prepared.b()).isEmpty());
    }

    @Test
    void aCharacterThatDoesNotBuildStakesOutOfAllItsUnboundCards() {
        var t1 = Roster.standard().all().stream().filter(found -> found.tier() == StrengthTier.T1).findFirst().orElseThrow();
        var t2 = character("irina-renarde");
        var holdings = holdings(List.of(t1, t2));
        var series = series(StakeRules.standard(CustomCup.DEFAULT.rules()));
        var lineup = series.lineups(holdings).of(t1, 1);
        assertEquals(holdings.of(t1.id()).collection().unbound(), series.offered(holdings, t1, lineup),
                "its pool, its Signature card first to win");
        var t2Lineup = series.lineups(holdings).of(t2, 1);
        assertEquals(series.choices().offered(holdings.of(t2.id()).collection(), t2Lineup),
                series.offered(holdings, t2, t2Lineup), "a Character that builds stakes from its Lineup");
    }

    @Test
    void aPersonOfAMultiplayerRunStakesFromTheirLineupAndACharacterStakesAgainstThemByItsOrder() {
        var person = new Entrant.Person(0);
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var collection = ModernFixtures.start(deck).player().collection();
        var irina = character("irina-renarde");
        var holdings = Holdings.people(ModernFixtures.ALLOWANCE, Map.of(person.id(), collection))
                .entered(List.of(irina), ModernSeriesTest::collection, ModernFixtures.ALLOWANCE.person());
        var series = series(StakeRules.standard(CustomCup.DEFAULT.rules()));
        var lineup = Lineup.of(deck);
        var mine = series.offered(holdings, person, lineup);
        assertEquals(series.choices().offered(collection, lineup), mine, "the Unbound cards the Lineup holds");
        var theirs = series.lineups(holdings).of(irina, 1);
        var bands = series.choices().bands(mine, series.offered(holdings, new Entrant.Seated(irina), theirs));
        assertTrue(!bands.isEmpty(), "a starting deck and Irina share a band");
        var stake = series.stake(holdings, irina, theirs, person, bands.getFirst());
        assertEquals(series.choices().character(irina, bands.getFirst(), series.offered(holdings, irina, theirs),
                Map.of()), Optional.of(stake));
        assertThrows(IllegalArgumentException.class, () -> series.offered(holdings, Entrant.BYE, lineup));
    }
}
