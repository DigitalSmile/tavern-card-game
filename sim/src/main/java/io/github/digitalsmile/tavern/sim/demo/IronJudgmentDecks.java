package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ESKEL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.LAMBERT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VESEMIR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.ARMORERS_WORKSHOP;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.FREE_COMPANY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.GERALT_AXII;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.HIGHWAYMEN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRIS_SHADE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_KNIFE_JUGGLER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_TROUBADOUR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.ONE_EYED_BETSY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.SAPPER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.SURRENDER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.VLODIMIR_VON_EVEREC;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.WAGON;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_CROSSBOWMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_HEAVY_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_LIGHT_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.BATTLE_PREPARATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.FFION_VAR_GAERNEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.RAMON_TYRCONNEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.WAR_COUNCIL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.DONIMIR_OF_TROY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.SHANI;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.TROLLOLOLO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;

/// Two legal decks built around the Iron Judgment set (ADR 0028), so that
/// the fuzzing batch exercises them.
///
/// Northern Realms "Iron Falcons": Shani, Trollololo and Donimir of Troy with the Neutral Bandits in
/// pairs (Knife Jugglers, Troubadours, Highwaymen, Iron Falcon Infantry), Wagons, Sappers with
/// Dimeritium Bombs, Armorer's Workshops, One-Eyed Betsy, Free Company, Iris, Vlodimir, Surrender and
/// Geralt: Axii; 25 cards (152 of 165 provisions). Nilfgaard "Ard Feainn": Ramon Tyrconnel, War
/// Council and Ffion with the three Ard Feainn cavalry and crossbow pairs, Alba Pikemen, Battle
/// Preparations and Armorer's Workshops in pairs, Geralt: Axii with Eskel, Vesemir and Lambert, Iris,
/// Vlodimir, Surrender, One-Eyed Betsy, Free Company and a Dimeritium Bomb; 25 cards (160 of 166). Both
/// with Tactical Advantage.
public final class IronJudgmentDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(IRON_FALCON_KNIFE_JUGGLER, IRON_FALCON_TROUBADOUR, WAGON, HIGHWAYMEN, IRON_FALCON_INFANTRY,
                    ARMORERS_WORKSHOP, SAPPER, DIMERITIUM_BOMB),
            List.of(SHANI, TROLLOLOLO, DONIMIR_OF_TROY, ONE_EYED_BETSY, FREE_COMPANY, IRIS_SHADE, VLODIMIR_VON_EVEREC,
                    SURRENDER, GERALT_AXII));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(ARD_FEAINN_CROSSBOWMAN, ARD_FEAINN_LIGHT_CAVALRY, ARD_FEAINN_HEAVY_CAVALRY, ALBA_PIKEMAN,
                    BATTLE_PREPARATION, ARMORERS_WORKSHOP),
            List.of(RAMON_TYRCONNEL, WAR_COUNCIL, FFION_VAR_GAERNEL, GERALT_AXII, ESKEL, VESEMIR, LAMBERT, IRIS_SHADE,
                    VLODIMIR_VON_EVEREC, SURRENDER, ONE_EYED_BETSY, FREE_COMPANY, DIMERITIUM_BOMB));

    private IronJudgmentDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
