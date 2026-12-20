package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// What the entrants of a Modern Run hold, and how their allowances grow (game-flow 4.3, 4.4; ADR 0183).
@Tag("data")
class HoldingsTest {

    private static CharacterProfile character(String id) {
        return Roster.standard().find(id).orElseThrow();
    }

    private static CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(),
                ModernFixtures.DECKS.pool(character, ModernFixtures.COLLECTIBLE));
    }

    /// A knockout of four in which the higher seed wins every Series.
    private static Cup cup() {
        var rules = new CupRules(4, new FieldRule.HandPicked(List.of(character("velerad"), character("zyvik"),
                character("dodger"))), BracketKind.KNOCKOUT, SeriesFormat.BO1);
        return Cup.create(rules, Roster.standard(), Calibration.standard(), 3);
    }

    @Test
    void charactersJoinWithTheirCollectionAndTiersAllowanceOnce() {
        var start = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE));
        assertEquals(130, start.player().allowance());
        var cup = cup();
        var entered = start.entered(cup.characters(), HoldingsTest::collection);
        for (var character : cup.characters()) {
            var holding = entered.of(new Entrant.Seated(character));
            assertEquals(collection(character), holding.collection(), character.id());
            assertEquals(ModernFixtures.ALLOWANCE.start(character.tier(), 130), holding.allowance(), character.id());
        }
        var zyvik = new Entrant.Seated(character("zyvik"));
        var changed = new Holdings(entered.rules(), Map.of(Entrant.PLAYER.id(), entered.player(), zyvik.id(),
                new Holding(entered.of(zyvik).collection(), 141)));
        assertEquals(141, changed.entered(cup.characters(), HoldingsTest::collection).of(zyvik).allowance(),
                "a Character met before keeps what it holds");
        assertThrows(IllegalArgumentException.class, () -> start.of(zyvik));
    }

    @Test
    void aMultiplayerRunsPeopleStartAtAPersonsAllowance() {
        var ann = new Entrant.Person(0);
        var bob = new Entrant.Person(1);
        var siege = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE)).player().collection();
        var knights = ModernFixtures.start(ModernFixtures.starting("ng-knights", OffFaction.FREE)).player().collection();
        var people = Holdings.people(ModernFixtures.ALLOWANCE, Map.of(ann.id(), siege, bob.id(), knights));
        assertEquals(new Holding(siege, ModernFixtures.ALLOWANCE.person()), people.of(ann));
        assertEquals(new Holding(knights, ModernFixtures.ALLOWANCE.person()), people.of(bob));
        assertThrows(IllegalArgumentException.class, people::player, "a multiplayer run has no player");
        var zyvik = character("zyvik");
        var entered = people.entered(List.of(zyvik), HoldingsTest::collection, ModernFixtures.ALLOWANCE.person());
        assertEquals(new Holding(collection(zyvik), ModernFixtures.ALLOWANCE.start(zyvik.tier(), 0)),
                entered.of(zyvik.id()), "a Character at its Tier's start");
        assertEquals(people.of(ann), entered.of(ann));
    }

    @Test
    void aSeriesWonAddsToTheAllowanceAsItEndsAndTheCupAtItsEnd() {
        var cup = cup();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(cup.characters(), HoldingsTest::collection);
        var before = cup.bracket().seeded().stream().map(entrant -> holdings.of(entrant).allowance()).toList();
        var after = holdings;
        assertThrows(IllegalStateException.class, () -> holdings.afterCup(cup().bracket()));
        while (!cup.over()) {
            for (var fixture : cup.bracket().pending()) {
                cup = cup.record(fixture, new SeriesOutcome(Side.A, 1, 0, 100, 0));
                after = after.afterSeries(fixture.a());
            }
        }
        var seeded = cup.bracket().seeded();
        assertEquals(before.get(0) + 2 + 2, after.of(seeded.get(0)).allowance(), "two Series");
        after = after.afterCup(cup.bracket());
        assertEquals(before.get(0) + 2 + 2 + 4, after.of(seeded.get(0)).allowance(), "and the Cup");
        assertEquals(before.get(1) + 2, after.of(seeded.get(1)).allowance(), "the other semi-final");
        assertEquals(before.get(2), after.of(seeded.get(2)).allowance());
        assertEquals(before.get(3), after.of(seeded.get(3)).allowance());
        assertEquals(holdings.of(seeded.get(0)).collection(), after.of(seeded.get(0)).collection());
    }

    @Test
    void cardsMoveBetweenUnboundCardsAndTheLedgerRemembersWhoWonWhatFromWhom() {
        var cup = cup();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(cup.characters(), HoldingsTest::collection);
        var zyvik = character("zyvik");
        int card = holdings.of(zyvik.id()).collection().unbound().copies().keySet().iterator().next();
        var moved = holdings.move(List.of(new Transfer(card, zyvik.id(), Entrant.PLAYER.id())));
        assertEquals(holdings.of(zyvik.id()).collection().unbound().of(card) - 1,
                moved.of(zyvik.id()).collection().unbound().of(card));
        assertEquals(holdings.player().collection().unbound().of(card) + 1, moved.player().collection().unbound().of(card));
        assertEquals(Map.of(card, 1), moved.wonFrom(Entrant.PLAYER.id(), zyvik.id()));
        assertEquals(Map.of(), moved.wonFrom(zyvik.id(), Entrant.PLAYER.id()));
        var potted = moved.move(List.of(new Transfer(card, Entrant.PLAYER.id(), Transfer.POT)));
        assertEquals(holdings.player().collection(), potted.player().collection(), "into the Pot");
        assertEquals(Map.of(), potted.wonFrom(Entrant.PLAYER.id(), zyvik.id()), "won, but no longer held");
        assertEquals(2, potted.ledger().size());
        var bound = holdings.player().collection().bound().copies().keySet().iterator().next();
        assertThrows(IllegalArgumentException.class, () -> holdings.move(List.of(new Transfer(bound,
                Entrant.PLAYER.id(), zyvik.id()))), "a Bound card cannot move");
    }
}
