package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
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
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeLeaderCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeMasterMirrorCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeMerchantsOfOfirCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligePriceOfPowerCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeThronebreakerCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeUroborosCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeVeteranCards;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeWayOfTheWitcherCards;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;
import java.util.stream.Stream;

/// Every scripted card, by card id (plan section 5: "registered by card id"). The engine reads
/// it as [CardScripts]; the card pool's coverage gate reads it as [AbilityScripts]. Card values
/// are not here: they come from the dump at runtime (ADR 0017).
public final class ScriptRegistry implements CardScripts, AbilityScripts {

    private static final Map<Integer, CardScript> INFUSIONS = Infusions.all();

    private final SequencedMap<Integer, ScriptedCard> cards;
    private final Map<Integer, CardScript> scripts;
    private final Set<Zone> reactionZones;

    private ScriptRegistry(SequencedMap<Integer, ScriptedCard> cards) {
        this.cards = cards;
        var byId = new LinkedHashMap<Integer, CardScript>();
        cards.forEach((id, card) -> byId.put(id, card.script()));
        this.scripts = Collections.unmodifiableMap(byId);
        this.reactionZones = CardScripts.reactionZones(scripts.values());
    }

    /// The scripts shipped with the game: Neutral, Northern Realms and Nilfgaard, the Monsters, Skellige
    /// and Scoia'tael base sets (starter decks, leaders, Blood Moon, Veteran and Ambush included), the
    /// three factions' Crimson Curse, Thronebreaker, Way of the Witcher, Iron Judgment, Merchants of Ofir,
    /// Master Mirror, Price of Power, Uroboros and Cursed Toad sets, and the Monsters, Skellige and Scoia'tael
    /// tokens their cards create: every card of the five factions and Neutral.
    public static ScriptRegistry standard() {
        return of(Stream.of(NeutralCards.all(), NorthernRealmsCards.all(), NilfgaardCards.all(),
                        NeutralKeywordCards.all(), NorthernRealmsKeywordCards.all(), NilfgaardKeywordCards.all(),
                        NeutralStandardCards.all(), NorthernRealmsStandardCards.all(), NilfgaardStandardCards.all(),
                        NeutralUtilityCards.all(), NorthernRealmsUtilityCards.all(), NilfgaardUtilityCards.all(),
                        NeutralStarterCards.all(), NorthernRealmsStarterCards.all(), NilfgaardStarterCards.all(),
                        NeutralProgressCards.all(), NorthernRealmsProgressCards.all(), NilfgaardProgressCards.all(),
                        NeutralInfusedCards.all(), NorthernRealmsInfusedCards.all(), NilfgaardInfusedCards.all(),
                        NeutralLeaderCards.all(), NorthernRealmsLeaderCards.all(), NilfgaardLeaderCards.all(),
                        NeutralBaseSetCards.all(), ShupeCards.all(),
                        NorthernRealmsBaseSetCards.all(), NilfgaardBaseSetCards.all(),
                        NeutralCrimsonCurseCards.all(), NorthernRealmsCrimsonCurseCards.all(),
                        NilfgaardCrimsonCurseCards.all(),
                        NeutralWayOfTheWitcherCards.all(), NorthernRealmsWayOfTheWitcherCards.all(),
                        NilfgaardWayOfTheWitcherCards.all(),
                        NeutralIronJudgmentCards.all(), NorthernRealmsIronJudgmentCards.all(),
                        NilfgaardIronJudgmentCards.all(),
                        NeutralPriceOfPowerCards.all(), NorthernRealmsPriceOfPowerCards.all(),
                        NilfgaardPriceOfPowerCards.all(),
                        NorthernRealmsUroborosCards.all(), NilfgaardUroborosCards.all(), MonstersTokenCards.all(),
                        NeutralCursedToadCards.all(), NorthernRealmsCursedToadCards.all(),
                        NilfgaardCursedToadCards.all(), NeutralThronebreakerCards.all(),
                        NorthernRealmsThronebreakerCards.all(), NilfgaardThronebreakerCards.all(),
                        NeutralMasterMirrorCards.all(), NorthernRealmsMasterMirrorCards.all(),
                        NilfgaardMasterMirrorCards.all(), NeutralMerchantsOfOfirCards.all(),
                        MonstersStarterCards.all(), MonstersLeaderCards.all(), MonstersBaseSetCards.all(),
                        SkelligeStarterCards.all(), SkelligeTokenCards.all(), SkelligeLeaderCards.all(),
                        SkelligeBaseSetCards.all(), ScoiataelStarterCards.all(), ScoiataelTokenCards.all(),
                        ScoiataelLeaderCards.all(), ScoiataelBaseSetCards.all(), MonstersBloodMoonCards.all(),
                        SkelligeVeteranCards.all(), ScoiataelAmbushCards.all(), MonstersCrimsonCurseCards.all(),
                        MonstersThronebreakerCards.all(), SkelligeCrimsonCurseCards.all(),
                        SkelligeThronebreakerCards.all(), ScoiataelCrimsonCurseCards.all(),
                        ScoiataelThronebreakerCards.all(), ScoiataelWayOfTheWitcherCards.all(),
                        ScoiataelIronJudgmentCards.all(), ScoiataelMerchantsOfOfirCards.all(),
                        MonstersWayOfTheWitcherCards.all(), MonstersIronJudgmentCards.all(),
                        MonstersMerchantsOfOfirCards.all(), SkelligeWayOfTheWitcherCards.all(),
                        SkelligeIronJudgmentCards.all(), SkelligeMerchantsOfOfirCards.all(),
                        ScoiataelMasterMirrorCards.all(), ScoiataelPriceOfPowerCards.all(),
                        ScoiataelUroborosCards.all(), ScoiataelCursedToadCards.all(),
                        MonstersMasterMirrorCards.all(), MonstersPriceOfPowerCards.all(),
                        SkelligeMasterMirrorCards.all(), SkelligePriceOfPowerCards.all(),
                        SkelligeUroborosCards.all(), SkelligeCursedToadCards.all(),
                        MonstersUroborosCards.all(), MonstersCursedToadCards.all())
                .flatMap(List::stream).toList());
    }

    /// @throws IllegalArgumentException if two scripts share a card id
    public static ScriptRegistry of(Collection<ScriptedCard> cards) {
        var byId = new LinkedHashMap<Integer, ScriptedCard>();
        for (var card : cards) {
            if (byId.putIfAbsent(card.id(), card) != null) {
                throw new IllegalArgumentException("two scripts for card " + card.id());
            }
        }
        return new ScriptRegistry(byId);
    }

    @Override
    public Map<Integer, CardScript> byCardId() {
        return scripts;
    }

    /// The infused abilities cards give each other ([Infusions]).
    @Override
    public Map<Integer, CardScript> infusions() {
        return INFUSIONS;
    }

    @Override
    public Set<Zone> reactionZones() {
        return reactionZones;
    }

    @Override
    public boolean covers(int cardId) {
        return cards.containsKey(cardId);
    }

    /// Scripted cards in registration order.
    public List<ScriptedCard> cards() {
        return List.copyOf(cards.values());
    }
}
