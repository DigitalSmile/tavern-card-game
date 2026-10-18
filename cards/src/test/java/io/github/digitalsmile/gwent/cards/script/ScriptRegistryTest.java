package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersBloodMoonCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersMerchantsOfOfirCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersUroborosCards;
import io.github.digitalsmile.gwent.cards.script.monsters.MonstersWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralLeaderCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralProgressCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.neutral.shupe.ShupeCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardInfusedCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardLeaderCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUroborosCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsInfusedCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsLeaderCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsProgressCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUroborosCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelAmbushCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelLeaderCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelMerchantsOfOfirCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelPriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelUroborosCards;
import io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeCrimsonCurseCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeIronJudgmentCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeMerchantsOfOfirCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligePriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeVeteranCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeLeaderCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeUroborosCards;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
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
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The scripts against the dump: since card values are no longer written next to the scripts
/// (ADR 0017), these checks make sure each script id names the card the script was written for.
@Tag("data")
class ScriptRegistryTest {

    /// One script class: the faction its cards belong to and its scripts.
    private record Source(Class<?> type, Faction faction, Supplier<List<ScriptedCard>> all) {
    }

    private static final List<Source> SOURCES = List.of(
            new Source(NeutralCards.class, Faction.NEUTRAL, NeutralCards::all),
            new Source(NeutralKeywordCards.class, Faction.NEUTRAL, NeutralKeywordCards::all),
            new Source(NeutralStandardCards.class, Faction.NEUTRAL, NeutralStandardCards::all),
            new Source(NeutralUtilityCards.class, Faction.NEUTRAL, NeutralUtilityCards::all),
            new Source(NeutralStarterCards.class, Faction.NEUTRAL, NeutralStarterCards::all),
            new Source(NeutralProgressCards.class, Faction.NEUTRAL, NeutralProgressCards::all),
            new Source(NeutralInfusedCards.class, Faction.NEUTRAL, NeutralInfusedCards::all),
            new Source(NeutralLeaderCards.class, Faction.NEUTRAL, NeutralLeaderCards::all),
            new Source(NeutralBaseSetCards.class, Faction.NEUTRAL, NeutralBaseSetCards::all),
            new Source(ShupeCards.class, Faction.NEUTRAL, ShupeCards::all),
            new Source(NeutralCrimsonCurseCards.class, Faction.NEUTRAL, NeutralCrimsonCurseCards::all),
            new Source(NeutralWayOfTheWitcherCards.class, Faction.NEUTRAL, NeutralWayOfTheWitcherCards::all),
            new Source(NeutralIronJudgmentCards.class, Faction.NEUTRAL, NeutralIronJudgmentCards::all),
            new Source(NeutralPriceOfPowerCards.class, Faction.NEUTRAL, NeutralPriceOfPowerCards::all),
            new Source(NeutralCursedToadCards.class, Faction.NEUTRAL, NeutralCursedToadCards::all),
            new Source(NeutralThronebreakerCards.class, Faction.NEUTRAL, NeutralThronebreakerCards::all),
            new Source(NeutralMasterMirrorCards.class, Faction.NEUTRAL, NeutralMasterMirrorCards::all),
            new Source(NeutralMerchantsOfOfirCards.class, Faction.NEUTRAL, NeutralMerchantsOfOfirCards::all),
            new Source(NorthernRealmsCards.class, Faction.NORTHERN_REALMS, NorthernRealmsCards::all),
            new Source(NorthernRealmsKeywordCards.class, Faction.NORTHERN_REALMS, NorthernRealmsKeywordCards::all),
            new Source(NorthernRealmsStandardCards.class, Faction.NORTHERN_REALMS, NorthernRealmsStandardCards::all),
            new Source(NorthernRealmsUtilityCards.class, Faction.NORTHERN_REALMS, NorthernRealmsUtilityCards::all),
            new Source(NorthernRealmsStarterCards.class, Faction.NORTHERN_REALMS, NorthernRealmsStarterCards::all),
            new Source(NorthernRealmsProgressCards.class, Faction.NORTHERN_REALMS, NorthernRealmsProgressCards::all),
            new Source(NorthernRealmsInfusedCards.class, Faction.NORTHERN_REALMS, NorthernRealmsInfusedCards::all),
            new Source(NorthernRealmsLeaderCards.class, Faction.NORTHERN_REALMS, NorthernRealmsLeaderCards::all),
            new Source(NorthernRealmsBaseSetCards.class, Faction.NORTHERN_REALMS, NorthernRealmsBaseSetCards::all),
            new Source(NorthernRealmsCrimsonCurseCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsCrimsonCurseCards::all),
            new Source(NorthernRealmsWayOfTheWitcherCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsWayOfTheWitcherCards::all),
            new Source(NorthernRealmsIronJudgmentCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsIronJudgmentCards::all),
            new Source(NorthernRealmsPriceOfPowerCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsPriceOfPowerCards::all),
            new Source(NorthernRealmsUroborosCards.class, Faction.NORTHERN_REALMS, NorthernRealmsUroborosCards::all),
            new Source(NorthernRealmsCursedToadCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsCursedToadCards::all),
            new Source(NorthernRealmsThronebreakerCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsThronebreakerCards::all),
            new Source(NorthernRealmsMasterMirrorCards.class, Faction.NORTHERN_REALMS,
                    NorthernRealmsMasterMirrorCards::all),
            new Source(NilfgaardCards.class, Faction.NILFGAARD, NilfgaardCards::all),
            new Source(NilfgaardKeywordCards.class, Faction.NILFGAARD, NilfgaardKeywordCards::all),
            new Source(NilfgaardStandardCards.class, Faction.NILFGAARD, NilfgaardStandardCards::all),
            new Source(NilfgaardUtilityCards.class, Faction.NILFGAARD, NilfgaardUtilityCards::all),
            new Source(NilfgaardStarterCards.class, Faction.NILFGAARD, NilfgaardStarterCards::all),
            new Source(NilfgaardProgressCards.class, Faction.NILFGAARD, NilfgaardProgressCards::all),
            new Source(NilfgaardInfusedCards.class, Faction.NILFGAARD, NilfgaardInfusedCards::all),
            new Source(NilfgaardLeaderCards.class, Faction.NILFGAARD, NilfgaardLeaderCards::all),
            new Source(NilfgaardBaseSetCards.class, Faction.NILFGAARD, NilfgaardBaseSetCards::all),
            new Source(NilfgaardCrimsonCurseCards.class, Faction.NILFGAARD, NilfgaardCrimsonCurseCards::all),
            new Source(NilfgaardWayOfTheWitcherCards.class, Faction.NILFGAARD, NilfgaardWayOfTheWitcherCards::all),
            new Source(NilfgaardIronJudgmentCards.class, Faction.NILFGAARD, NilfgaardIronJudgmentCards::all),
            new Source(NilfgaardPriceOfPowerCards.class, Faction.NILFGAARD, NilfgaardPriceOfPowerCards::all),
            new Source(NilfgaardUroborosCards.class, Faction.NILFGAARD, NilfgaardUroborosCards::all),
            new Source(NilfgaardCursedToadCards.class, Faction.NILFGAARD, NilfgaardCursedToadCards::all),
            new Source(NilfgaardThronebreakerCards.class, Faction.NILFGAARD, NilfgaardThronebreakerCards::all),
            new Source(NilfgaardMasterMirrorCards.class, Faction.NILFGAARD, NilfgaardMasterMirrorCards::all),
            new Source(MonstersTokenCards.class, Faction.MONSTERS, MonstersTokenCards::all),
            new Source(MonstersStarterCards.class, Faction.MONSTERS, MonstersStarterCards::all),
            new Source(MonstersLeaderCards.class, Faction.MONSTERS, MonstersLeaderCards::all),
            new Source(MonstersBaseSetCards.class, Faction.MONSTERS, MonstersBaseSetCards::all),
            new Source(SkelligeStarterCards.class, Faction.SKELLIGE, SkelligeStarterCards::all),
            new Source(ScoiataelStarterCards.class, Faction.SCOIATAEL, ScoiataelStarterCards::all),
            new Source(ScoiataelTokenCards.class, Faction.SCOIATAEL, ScoiataelTokenCards::all),
            new Source(ScoiataelLeaderCards.class, Faction.SCOIATAEL, ScoiataelLeaderCards::all),
            new Source(ScoiataelBaseSetCards.class, Faction.SCOIATAEL, ScoiataelBaseSetCards::all),
            new Source(SkelligeTokenCards.class, Faction.SKELLIGE, SkelligeTokenCards::all),
            new Source(SkelligeLeaderCards.class, Faction.SKELLIGE, SkelligeLeaderCards::all),
            new Source(SkelligeBaseSetCards.class, Faction.SKELLIGE, SkelligeBaseSetCards::all),
            new Source(MonstersBloodMoonCards.class, Faction.MONSTERS, MonstersBloodMoonCards::all),
            new Source(SkelligeVeteranCards.class, Faction.SKELLIGE, SkelligeVeteranCards::all),
            new Source(ScoiataelAmbushCards.class, Faction.SCOIATAEL, ScoiataelAmbushCards::all),
            new Source(MonstersCrimsonCurseCards.class, Faction.MONSTERS, MonstersCrimsonCurseCards::all),
            new Source(MonstersThronebreakerCards.class, Faction.MONSTERS, MonstersThronebreakerCards::all),
            new Source(ScoiataelCrimsonCurseCards.class, Faction.SCOIATAEL, ScoiataelCrimsonCurseCards::all),
            new Source(ScoiataelThronebreakerCards.class, Faction.SCOIATAEL, ScoiataelThronebreakerCards::all),
            new Source(ScoiataelWayOfTheWitcherCards.class, Faction.SCOIATAEL, ScoiataelWayOfTheWitcherCards::all),
            new Source(ScoiataelIronJudgmentCards.class, Faction.SCOIATAEL, ScoiataelIronJudgmentCards::all),
            new Source(ScoiataelMerchantsOfOfirCards.class, Faction.SCOIATAEL, ScoiataelMerchantsOfOfirCards::all),
            new Source(ScoiataelMasterMirrorCards.class, Faction.SCOIATAEL, ScoiataelMasterMirrorCards::all),
            new Source(ScoiataelPriceOfPowerCards.class, Faction.SCOIATAEL, ScoiataelPriceOfPowerCards::all),
            new Source(ScoiataelUroborosCards.class, Faction.SCOIATAEL, ScoiataelUroborosCards::all),
            new Source(ScoiataelCursedToadCards.class, Faction.SCOIATAEL, ScoiataelCursedToadCards::all),
            new Source(SkelligeCrimsonCurseCards.class, Faction.SKELLIGE, SkelligeCrimsonCurseCards::all),
            new Source(SkelligeThronebreakerCards.class, Faction.SKELLIGE, SkelligeThronebreakerCards::all),
            new Source(MonstersWayOfTheWitcherCards.class, Faction.MONSTERS, MonstersWayOfTheWitcherCards::all),
            new Source(MonstersIronJudgmentCards.class, Faction.MONSTERS, MonstersIronJudgmentCards::all),
            new Source(MonstersMerchantsOfOfirCards.class, Faction.MONSTERS, MonstersMerchantsOfOfirCards::all),
            new Source(SkelligeWayOfTheWitcherCards.class, Faction.SKELLIGE, SkelligeWayOfTheWitcherCards::all),
            new Source(SkelligeIronJudgmentCards.class, Faction.SKELLIGE, SkelligeIronJudgmentCards::all),
            new Source(SkelligeMerchantsOfOfirCards.class, Faction.SKELLIGE, SkelligeMerchantsOfOfirCards::all),
            new Source(MonstersMasterMirrorCards.class, Faction.MONSTERS, MonstersMasterMirrorCards::all),
            new Source(MonstersPriceOfPowerCards.class, Faction.MONSTERS, MonstersPriceOfPowerCards::all),
            new Source(SkelligeMasterMirrorCards.class, Faction.SKELLIGE, SkelligeMasterMirrorCards::all),
            new Source(SkelligePriceOfPowerCards.class, Faction.SKELLIGE, SkelligePriceOfPowerCards::all),
            new Source(SkelligeUroborosCards.class, Faction.SKELLIGE, SkelligeUroborosCards::all),
            new Source(SkelligeCursedToadCards.class, Faction.SKELLIGE, SkelligeCursedToadCards::all),
            new Source(MonstersUroborosCards.class, Faction.MONSTERS, MonstersUroborosCards::all),
            new Source(MonstersCursedToadCards.class, Faction.MONSTERS, MonstersCursedToadCards::all));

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
        for (var source : SOURCES) {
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
        for (var source : SOURCES) {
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
        SOURCES.forEach(source -> cardConstants(source.type()).forEach(field -> ids.add(constant(field))));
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
