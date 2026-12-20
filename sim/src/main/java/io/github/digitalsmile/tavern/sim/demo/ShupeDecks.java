package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ANGOULEME;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.CIRI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.COMMANDERS_HORN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DOPPLER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ENRAGED_IFRIT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GERALT_IGNI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.IHUARRAQUAX;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.IRIS_COMPANIONS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.OCVIST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.PRIMORDIAL_DAO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.REGIS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ROACH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRISS_MERIGOLD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VILLENTRETENMERTH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WYVERN_SCALE_SHIELD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.IMPENETRABLE_FOG;
import static io.github.digitalsmile.tavern.cards.script.neutral.shupe.ShupeCards.SHUPES_DAY_OFF;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.FIRE_SCORPION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MANGONEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.KNIGHT_CHALLENGER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_TORTOISE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.ANGRY_MOB;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.MAGE_INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.HUNTING_PACK;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALCHEMIST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.VICOVARO_NOVICE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.AEDIRNIAN_MAULER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.CURSED_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.DUN_BANNER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SIEGE_SUPPORT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VES;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BLUE_STRIPES_SCOUT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.DANDELION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.QUEEN_MEVE;

/// Two singleton ("highlander") decks around Shupe's Day Off (ADR 0022): no card twice,
/// so the Day Off always sends Shupe on an adventure and the fuzzing batch plays every Shupe unit.
///
/// Northern Realms "Shupe's Travels": Shupe's Day Off, Ciri, Geralt: Igni, Regis, Triss Merigold,
/// Roach, Dandelion, Queen Meve, Ves, Commander's Horn and fifteen bronzes once each; 25 cards.
/// Nilfgaard "Shupe at Court": Shupe's Day Off, Villentretenmerth, Ocvist, Iris' Companions, Enraged
/// Ifrit, Primordial D'ao, Ihuarraquax, Angoulême, Doppler and sixteen bronzes once each; 25 cards.
/// Both with Tactical Advantage.
public final class ShupeDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE, List.of(),
            List.of(SHUPES_DAY_OFF, CIRI, GERALT_IGNI, REGIS, TRISS_MERIGOLD, ROACH, DANDELION, QUEEN_MEVE, VES,
                    COMMANDERS_HORN, KAEDWENI_KNIGHT, LYRIAN_SCYTHEMAN, REDANIAN_KNIGHT, CINTRIAN_KNIGHT, BALLISTA,
                    FIELD_MEDIC, AEDIRNIAN_MAULER, TRIDAM_INFANTRY, BLUE_STRIPES_SCOUT, LYRIAN_CAVALRY,
                    KAEDWENI_CAVALRY, DUN_BANNER, BITING_FROST, SIEGE_SUPPORT, CURSED_KNIGHT));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE, List.of(),
            List.of(SHUPES_DAY_OFF, VILLENTRETENMERTH, OCVIST, IRIS_COMPANIONS, ENRAGED_IFRIT, PRIMORDIAL_DAO,
                    IHUARRAQUAX, ANGOULEME, DOPPLER, IMPERA_BRIGADE, RECRUIT, FANGS_OF_THE_EMPIRE, DAERLAN_SOLDIER,
                    SLAVE_HUNTER, VICOVARO_NOVICE, ALCHEMIST, KNIGHT_CHALLENGER, ARD_FEAINN_TORTOISE,
                    MAGE_INFILTRATOR, ANGRY_MOB, MANGONEL, FIRE_SCORPION, HUNTING_PACK, IMPENETRABLE_FOG,
                    WYVERN_SCALE_SHIELD));

    private ShupeDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
