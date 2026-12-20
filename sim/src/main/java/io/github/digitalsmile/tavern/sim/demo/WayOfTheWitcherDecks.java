package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ESKEL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.LAMBERT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VESEMIR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.MOON_DUST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.RED_HAZE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.ALZUR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.COSIMO_MALASPINA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.GERALT_QUEN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.IDARRAN_OF_ULIVO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.MADOC;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.SELECTIVE_MUTATION;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.SNOWDROP;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.COATED_WEAPONS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.GORTHUR_GVAED;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.IVAR_EVIL_EYE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.KOLGRIM;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_ADEPT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_ALCHEMIST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_MENTOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.WARRITT_THE_ALL_SEEING;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.ARCHGRIFFIN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.COEN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.ERLAND_OF_LARVIK;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.GRIFFIN_WITCHER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.GRIFFIN_WITCHER_ADEPT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.GRIFFIN_WITCHER_MENTOR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.GRIFFIN_WITCHER_RANGER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.KAER_SEREN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.KELDAR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.TARGET_PRACTICE;

/// Two legal decks built around the Way of the Witcher set (ADR 0027), so
/// that the fuzzing batch exercises them.
///
/// Northern Realms "Griffin School": the four Griffin witchers in pairs with Kaer Seren, Erland,
/// Archgriffin, Keldar and Coën; Snowdrop, Cosimo Malaspina, Idarran of Ulivo with Selective Mutation's
/// Witcher Students, Geralt: Quen and Alzur; Dimeritium Bombs and Target Practice; 25 cards (154 of 165
/// provisions). Nilfgaard "Viper School": the four Viper witchers and Coated Weapons in pairs with
/// Gorthur Gvaed, Ivar Evil-Eye, Kolgrim and Warritt; Eskel, Vesemir and Lambert for Adrenaline, Geralt:
/// Quen, and Madoc with Moon Dust and Red Haze for his Bombs; 25 cards (157 of 166). Both with Tactical
/// Advantage.
public final class WayOfTheWitcherDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(GRIFFIN_WITCHER_MENTOR, GRIFFIN_WITCHER_RANGER, GRIFFIN_WITCHER, GRIFFIN_WITCHER_ADEPT,
                    DIMERITIUM_BOMB, TARGET_PRACTICE, BLUE_STRIPES_COMMANDO),
            List.of(ERLAND_OF_LARVIK, ARCHGRIFFIN, KAER_SEREN, KELDAR, COEN, SNOWDROP, COSIMO_MALASPINA,
                    IDARRAN_OF_ULIVO, SELECTIVE_MUTATION, GERALT_QUEN, ALZUR));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(VIPER_WITCHER, VIPER_WITCHER_MENTOR, VIPER_WITCHER_ALCHEMIST, VIPER_WITCHER_ADEPT, COATED_WEAPONS,
                    MOON_DUST, RED_HAZE, ALBA_PIKEMAN),
            List.of(IVAR_EVIL_EYE, GORTHUR_GVAED, KOLGRIM, WARRITT_THE_ALL_SEEING, MADOC, ESKEL, VESEMIR, LAMBERT,
                    GERALT_QUEN));

    private WayOfTheWitcherDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
