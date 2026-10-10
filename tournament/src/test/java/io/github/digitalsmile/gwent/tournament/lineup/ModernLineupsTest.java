package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.DeckBuilding;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.collection.CardCollection;
import io.github.digitalsmile.gwent.tournament.collection.Holding;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.collection.ModernFixtures;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Characters' Lineups in a Modern Run's Cup (game-flow 7.3, ADR 0183).
class ModernLineupsTest {

    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);

    private static CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(),
                ModernFixtures.DECKS.pool(character, ModernFixtures.COLLECTIBLE));
    }

    @Test
    void everyCharactersLineupIsItsClassicDecksRebuiltLegallyFromItsCollection() {
        var characters = Roster.standard().all();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(characters, ModernLineupsTest::collection);
        int changed = 0;
        for (var offFaction : List.of(OffFaction.FREE, OffFaction.NONE)) {
            var lineups = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, holdings, offFaction);
            for (var character : characters) {
                var classic = CharacterLineups.standard().of(character, 2);
                var modern = lineups.of(character, 2);
                assertSame(modern, lineups.of(character, 2), "built once");
                var holding = holdings.of(new Entrant.Seated(character));
                for (int i = 0; i < 2; i++) {
                    var before = classic.decks().get(i);
                    var after = modern.decks().get(i);
                    assertEquals(before.id(), after.id(), character.id());
                    assertEquals(before.list().leaderId(), after.list().leaderId(), character.id());
                    assertEquals(before.list().stratagemId(), after.list().stratagemId(), character.id());
                    if (!DeckBuilding.of(character.tier()).builds()) {
                        assertEquals(before, after, "a " + character.tier() + " plays its decks as they are");
                        continue;
                    }
                    if (after.equals(before)) {
                        continue;
                    }
                    changed++;
                    var rules = new DeckRules(offFaction, holding.allowance());
                    assertEquals(List.of(), VALIDATOR.validate(after.deck(ModernFixtures.DATA.pool()), rules),
                            character.id() + " " + after.id());
                    var stock = CardStock.of(before.list()).plus(holding.collection().unbound());
                    CardStock.of(after.list()).copies().forEach((card, copies) ->
                            assertTrue(copies <= stock.of(card), character.id() + " " + card));
                }
            }
        }
        assertTrue(changed > 0, "the Characters that build rebuild their decks");
    }

    @Test
    void aDeckTheBuilderCannotMakeStaysAsItIs() {
        var builder = Roster.standard().all().stream().filter(found -> DeckBuilding.of(found.tier()).builds())
                .findFirst().orElseThrow();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(List.of(builder), ModernLineupsTest::collection);
        var seated = new Entrant.Seated(builder);
        var poor = new Holdings(holdings.rules(), Map.of(Entrant.PLAYER.id(), holdings.player(), builder.id(),
                new Holding(holdings.of(seated).collection(), 40)));
        var lineup = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, poor, OffFaction.FREE)
                .of(builder, 1);
        assertEquals(builder.deck(), lineup.decks().getFirst(), "no legal deck at 40: the Predefined deck stays");
        var rich = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, holdings, OffFaction.FREE)
                .of(builder, 1);
        assertNotEquals(builder.deck().list(), rich.decks().getFirst().list(), "at its allowance it rebuilds");
    }
}
