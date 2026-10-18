package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The scripts against the dump: since card values are no longer written next to the scripts
/// (ADR 0017), these checks make sure each script id names the card the script was written for.
@Tag("data")
class ScriptRegistryTest {

    /// Cards whose text works through other cards' scripts (Odrin counts as a Crew in `Conditions`)
    /// or that have no ability (Chort and Elder Bear, which other cards transform into; Knickers, whose
    /// text names no mechanic; Ice Giant and Old Speartip, which Jotunn and Old Speartip: Asleep name;
    /// Treant Mantis: Strike, which Treant Mantis: Stalk becomes; Call of the Depths, which Dagon's worshippers count
    /// on).
    private static final Set<Integer> PASSIVE = Set.of(NorthernRealmsKeywordCards.ODRIN, NeutralUtilityCards.CHORT,
            NeutralPriceOfPowerCards.ELDER_BEAR, NeutralIronJudgmentCards.KNICKERS, MonstersBaseSetCards.ICE_GIANT,
            MonstersBaseSetCards.OLD_SPEARTIP, ScoiataelTokenCards.TREANT_MANTIS_STRIKE,
            MonstersTokenCards.CALL_OF_THE_DEPTHS);

    private final ScriptRegistry registry = ScriptRegistry.standard();
    private final CardData data = CardData.standard();

    @Test
    void everyCardConstantNamesItsDumpCard() {
        var wrong = new ArrayList<String>();
        for (var source : ScriptSources.ALL) {
            for (var field : cardConstants(source.type())) {
                int id = constant(field);
                var name = data.name(id);
                if (!letters(field.getName()).equals(letters(name))) {
                    wrong.add(source.type().getSimpleName() + "." + field.getName() + " = " + id + " is " + name);
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void lettersIgnoreCaseAccentsAndPunctuation() {
        assertEquals("SILEDETANSARVILLE", letters("Síle de Tansarville"));
        assertEquals("SAERQUAN", letters("Saer'Qu'an"));
        assertEquals(letters("GAUNTER_ODIMM"), letters("Gaunter O'Dimm"));
    }

    @Test
    void everyScriptBelongsToItsClassFactionAndIsAnImplementedPoolCard() {
        int total = 0;
        for (var source : ScriptSources.ALL) {
            for (var card : source.all().get()) {
                var def = data.pool().require(card.id());
                assertEquals(source.faction(), def.faction(), source.type().getSimpleName() + " " + card.id());
                assertTrue(def.implemented(), card.id() + " is implemented");
                total++;
            }
        }
        assertEquals(total, registry.cards().size(), "every class is registered");
    }

    @Test
    void everyCardConstantHasAScript() {
        var ids = new HashSet<Integer>();
        ScriptSources.ALL.forEach(source -> cardConstants(source.type()).forEach(field -> ids.add(constant(field))));
        assertEquals(Set.of(), ids.stream().filter(id -> !registry.covers(id)).collect(Collectors.toSet()));
    }

    @Test
    void specialsHaveAnEffectAndScriptsDoSomething() {
        for (var card : registry.cards()) {
            var script = card.script();
            if (data.pool().require(card.id()).type() == CardType.SPECIAL) {
                assertTrue(script.has(Trigger.DEPLOY), card.id() + " special without an effect");
            }
            assertTrue(PASSIVE.contains(card.id()) || script.statuses() != 0 || script.disloyal()
                    || !script.reactions().isEmpty() || !script.zoneReactions().isEmpty()
                    || script.patience().isPresent() || script.fixedPower() || script.powerIsArmor()
                    || script.bleedsInstead() || script.boostBlock().isPresent()
                    || Arrays.stream(Trigger.values()).anyMatch(script::has),
                    card.id() + " does nothing");
        }
    }

    @Test
    void lookupAndCoverage() {
        assertTrue(registry.find(NorthernRealmsCards.BALLISTA).isPresent());
        assertEquals(Optional.empty(), registry.find(1));
        assertTrue(registry.covers(NilfgaardCards.VANHEMAR));
        assertFalse(registry.covers(1));
    }

    @Test
    void theCoverageGateMarksScriptedCardsImplemented() {
        assertTrue(data.pool().require(NeutralCards.SWALLOW).implemented());
        // ADR 0115: every card of the five factions and Neutral is scripted
        assertEquals(List.of(), data.pool().entries().filter(e -> !e.def().implemented()).map(e -> e.def().id()).toList(),
                "every card of the pool is scripted");
        data.pool().entries().filter(e -> e.def().implemented())
                .forEach(e -> assertTrue(registry.covers(e.def().id()) || !e.hasAbility(), e.def().id() + ""));
    }

    @Test
    void duplicateIdsAreRejected() {
        var card = NeutralCards.all().getFirst();
        assertThrows(IllegalArgumentException.class, () -> ScriptRegistry.of(List.of(card, card)));
    }

    /// The card ids a script class declares: its `public static final int` constants.
    private static List<Field> cardConstants(Class<?> type) {
        return Arrays.stream(type.getFields())
                .filter(f -> f.getType() == int.class && Modifier.isStatic(f.getModifiers()))
                .toList();
    }

    private static int constant(Field field) {
        try {
            return field.getInt(null);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    /// Upper-case letters and digits without accents: `Síle de Tansarville` → `SILEDETANSARVILLE`.
    private static String letters(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}
