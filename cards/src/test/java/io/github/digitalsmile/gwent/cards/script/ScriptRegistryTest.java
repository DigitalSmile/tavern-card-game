package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptRegistryTest {

    /// Cards whose text works through other cards' scripts (Odrin counts as a Crew in `Conditions`)
    /// or that have no ability (Chort, a token other cards transform into).
    private static final Set<Integer> PASSIVE = Set.of(NorthernRealmsKeywordCards.ODRIN, NeutralUtilityCards.CHORT);

    private final ScriptRegistry registry = ScriptRegistry.standard();

    @Test
    void referenceDefinitionsMatchTheDumpWhenItIsPresent() throws IOException {
        var cardsJson = Path.of("../dump/card-data/cards.json");
        Assumptions.assumeTrue(Files.exists(cardsJson), "no card-import output in ../dump");
        var pool = CardPool.load(cardsJson, registry);
        assertEquals(List.of(), registry.referenceMismatches(pool));
    }

    @Test
    void everyFactionClassRegistersItsOwnFaction() {
        NeutralCards.all().forEach(c -> assertEquals(Faction.NEUTRAL, c.reference().faction(), "" + c.id()));
        NorthernRealmsCards.all().forEach(c -> assertEquals(Faction.NORTHERN_REALMS, c.reference().faction(), "" + c.id()));
        NilfgaardCards.all().forEach(c -> assertEquals(Faction.NILFGAARD, c.reference().faction(), "" + c.id()));
        NeutralKeywordCards.all().forEach(c -> assertEquals(Faction.NEUTRAL, c.reference().faction(), "" + c.id()));
        NorthernRealmsKeywordCards.all()
                .forEach(c -> assertEquals(Faction.NORTHERN_REALMS, c.reference().faction(), "" + c.id()));
        NilfgaardKeywordCards.all().forEach(c -> assertEquals(Faction.NILFGAARD, c.reference().faction(), "" + c.id()));
        NeutralStandardCards.all().forEach(c -> assertEquals(Faction.NEUTRAL, c.reference().faction(), "" + c.id()));
        NorthernRealmsStandardCards.all()
                .forEach(c -> assertEquals(Faction.NORTHERN_REALMS, c.reference().faction(), "" + c.id()));
        NilfgaardStandardCards.all().forEach(c -> assertEquals(Faction.NILFGAARD, c.reference().faction(), "" + c.id()));
        NeutralUtilityCards.all().forEach(c -> assertEquals(Faction.NEUTRAL, c.reference().faction(), "" + c.id()));
        NorthernRealmsUtilityCards.all()
                .forEach(c -> assertEquals(Faction.NORTHERN_REALMS, c.reference().faction(), "" + c.id()));
        NilfgaardUtilityCards.all().forEach(c -> assertEquals(Faction.NILFGAARD, c.reference().faction(), "" + c.id()));
        NeutralStarterCards.all().forEach(c -> assertEquals(Faction.NEUTRAL, c.reference().faction(), "" + c.id()));
        NorthernRealmsStarterCards.all()
                .forEach(c -> assertEquals(Faction.NORTHERN_REALMS, c.reference().faction(), "" + c.id()));
        NilfgaardStarterCards.all().forEach(c -> assertEquals(Faction.NILFGAARD, c.reference().faction(), "" + c.id()));
        assertEquals(NeutralCards.all().size() + NorthernRealmsCards.all().size() + NilfgaardCards.all().size()
                        + NeutralKeywordCards.all().size() + NorthernRealmsKeywordCards.all().size()
                        + NilfgaardKeywordCards.all().size() + NeutralStandardCards.all().size()
                        + NorthernRealmsStandardCards.all().size() + NilfgaardStandardCards.all().size()
                        + NeutralUtilityCards.all().size() + NorthernRealmsUtilityCards.all().size()
                        + NilfgaardUtilityCards.all().size() + NeutralStarterCards.all().size()
                        + NorthernRealmsStarterCards.all().size() + NilfgaardStarterCards.all().size(),
                registry.cards().size());
    }

    @Test
    void specialsHaveAnEffectAndScriptsDoSomething() {
        for (var card : registry.cards()) {
            var script = card.script();
            if (card.reference().type() == CardType.SPECIAL) {
                assertTrue(script.has(Trigger.DEPLOY), card.id() + " special without an effect");
            }
            assertTrue(PASSIVE.contains(card.id()) || script.statuses() != 0 || script.disloyal()
                    || !script.reactions().isEmpty() || Arrays.stream(Trigger.values()).anyMatch(script::has),
                    card.id() + " does nothing");
        }
    }

    @Test
    void lookupCoverageAndReferences() {
        assertTrue(registry.find(NorthernRealmsCards.BALLISTA).isPresent());
        assertEquals(Optional.empty(), registry.find(1));
        assertTrue(registry.covers(NilfgaardCards.VANHEMAR));
        assertFalse(registry.covers(1));
        assertEquals(4, registry.reference(NorthernRealmsCards.BALLISTA).power());
        assertEquals(registry.reference(NeutralCards.SWALLOW), registry.referenceCatalog().require(NeutralCards.SWALLOW));
        assertThrows(IllegalArgumentException.class, () -> registry.reference(1));
    }

    @Test
    void referenceMismatchesNameEveryStatThatDiffersFromThePool() {
        var ballista = registry.reference(NorthernRealmsCards.BALLISTA);
        var stronger = new CardDef(ballista.id(), ballista.faction(), ballista.type(), ballista.color(), ballista.rarity(),
                ballista.power() + 1, ballista.armor(), ballista.provision(), List.of("Machine"), ballista.keywords(),
                ballista.artId(), ballista.premium(), true);
        var mismatches = registry.referenceMismatches(CardCatalog.of(List.of(stronger)));
        assertEquals(List.of("122301 Ballista: power 4 (pool 5), categories [Machine, Siege Engine] (pool [Machine])"),
                mismatches.stream().filter(m -> m.startsWith("122301")).toList());
        assertTrue(mismatches.stream().anyMatch(m -> m.contains("missing from the pool")));
    }

    @Test
    void duplicateIdsAreRejected() {
        var card = NeutralCards.all().getFirst();
        assertThrows(IllegalArgumentException.class, () -> ScriptRegistry.of(List.of(card, card)));
    }

    @Test
    void theCoverageGateMarksScriptedCardsImplemented() {
        var document = JsonReader.parse("""
                {"schema": 1, "dumpVersion": "14.4.0", "cards": [
                  {"id": %d, "faction": "NEUTRAL", "type": "SPECIAL", "color": "BRONZE", "rarity": "COMMON",
                   "power": 0, "armor": 0, "provision": 4, "artId": 0, "hasAbility": true},
                  {"id": 7, "faction": "NEUTRAL", "type": "SPECIAL", "color": "BRONZE", "rarity": "COMMON",
                   "power": 0, "armor": 0, "provision": 4, "artId": 0, "hasAbility": true}
                ]}
                """.formatted(NeutralCards.SWALLOW)).asObject();
        var pool = CardPool.parse(document, registry);
        assertTrue(pool.require(NeutralCards.SWALLOW).implemented());
        assertFalse(pool.require(7).implemented());
    }
}
