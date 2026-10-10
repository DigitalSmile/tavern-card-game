package io.github.digitalsmile.gwent.tournament.collection;

import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// What the entrants of a Modern Run hold, and how their allowances grow (game-flow 4.3, 4.4; ADR 0183).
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
        assertThrows(IllegalArgumentException.class, () -> new Holdings(ModernFixtures.ALLOWANCE, Map.of()));
    }

    @Test
    void aCupsSeriesAndItsWinAddToTheAllowancesAtItsEnd() {
        var cup = cup();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(cup.characters(), HoldingsTest::collection);
        var before = cup.bracket().seeded().stream().map(entrant -> holdings.of(entrant).allowance()).toList();
        var first = cup.bracket().pending().getFirst();
        cup = cup.record(first, new SeriesOutcome(Side.A, 1, 0, 100, 0));
        assertEquals(before.getFirst() + 2, holdings.allowance(first.a(), cup.bracket()), "a Series won counts at once");
        assertThrows(IllegalStateException.class, () -> holdings.afterCup(cup().bracket()));
        while (!cup.over()) {
            for (var fixture : cup.bracket().pending()) {
                cup = cup.record(fixture, new SeriesOutcome(Side.A, 1, 0, 100, 0));
            }
        }
        var after = holdings.afterCup(cup.bracket());
        var seeded = cup.bracket().seeded();
        assertEquals(before.get(0) + 2 + 2 + 4, after.of(seeded.get(0)).allowance(), "two Series and the Cup");
        assertEquals(before.get(1) + 2, after.of(seeded.get(1)).allowance(), "the other semi-final");
        assertEquals(before.get(2), after.of(seeded.get(2)).allowance());
        assertEquals(before.get(3), after.of(seeded.get(3)).allowance());
        assertEquals(holdings.of(seeded.get(0)).collection(), after.of(seeded.get(0)).collection());
    }
}
