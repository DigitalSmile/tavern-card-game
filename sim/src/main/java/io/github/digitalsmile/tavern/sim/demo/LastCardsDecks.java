package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ALE_OF_THE_ANCESTORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.MAHAKAM_ALE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SUMMONING_CIRCLE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.MYSTERIOUS_PUZZLE_BOX;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.KNICKERS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.LIVING_ARMOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.OLGIERD_IMMORTAL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.MAXII_VAN_DEKKAR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ALBA_SPEARMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.COMBAT_ENGINEER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.FIRE_SCORPION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MANGONEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.PROPHET;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.TORRES_VAR_EMREIS_FOUNDER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.AMNESTY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.ANGRY_MOB;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.MAGE_TORTURER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.ARTAUD_TERRANOVA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.THANEDD_TURNCOAT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.VILGEFORTZ_RENEGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.HENRY_VAR_ATTRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VYPPER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.RONVID_THE_INCESSANT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_ENVOY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.ILDIKO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.ARETUZA_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.TISSAIA_DE_VRIES;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.KING_DEMAVEND_III;

/// Two legal decks built around the last Neutral, Northern Realms and Nilfgaard cards scripted
/// (ADR 0034), so that the fuzzing batch exercises them.
///
/// Northern Realms "Last Stand": Ronvid the Incessant, Tissaia de Vries with Ildiko and Aretuza
/// Students, King Demavend III, Cintrian Envoys, and every Neutral card of ADR 0034 (Summoning Circle,
/// Ale of the Ancestors with Mahakam Ales, Knickers, Olgierd: Immortal, Living Armor, Maxii van Dekkar,
/// Mysterious Puzzle Box), with Soldiers for Ronvid; 25 cards (152 of 165 provisions). Nilfgaard
/// "Torres's Conclave": Combat Engineers with Fire Scorpions and Mangonels, Vypper, Artaud Terranova
/// with the cards that give Spying, Vilgefortz: Renegade, Prophet, Torres var Emreis: Founder and
/// Henry var Attre; 25 cards (148 of 166). Both with Tactical Advantage.
public final class LastCardsDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(CINTRIAN_ENVOY, MAHAKAM_ALE, KAEDWENI_KNIGHT, TRIDAM_INFANTRY, ARETUZA_STUDENT, REDANIAN_KNIGHT,
                    FIELD_MEDIC),
            List.of(RONVID_THE_INCESSANT, TISSAIA_DE_VRIES, KING_DEMAVEND_III, ILDIKO, SUMMONING_CIRCLE,
                    ALE_OF_THE_ANCESTORS, KNICKERS, OLGIERD_IMMORTAL, LIVING_ARMOR, MAXII_VAN_DEKKAR, MYSTERIOUS_PUZZLE_BOX));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(COMBAT_ENGINEER, FIRE_SCORPION, MANGONEL, MAGE_TORTURER, THANEDD_TURNCOAT, FANGS_OF_THE_EMPIRE,
                    INFILTRATOR),
            List.of(VYPPER, ARTAUD_TERRANOVA, VILGEFORTZ_RENEGADE, PROPHET, TORRES_VAR_EMREIS_FOUNDER, HENRY_VAR_ATTRE,
                    ALBA_SPEARMAN, ANGRY_MOB, AMNESTY, IMPERA_BRIGADE, SLAVE_HUNTER));

    private LastCardsDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
