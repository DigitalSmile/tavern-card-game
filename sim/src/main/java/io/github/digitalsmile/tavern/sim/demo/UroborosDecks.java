package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.GERALT_AXII;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.ALZUR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.STANDARD_BEARER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.ABDUCTION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.ADMIRAL_ROMPALLY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.BACCALA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.BATTLE_STATIONS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.CONTAMINATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.IMPERIAL_FLEET;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.IMPERIAL_MARINE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.ROSA_AND_EDNA_VAR_ATTRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.SANDOR_DE_BACCALA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.THE_CATRIONA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.TOXICOLOGIST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_ADEPT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BOTCHLING;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.BERNARD_LOREDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.DRAKENBORG;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.FLOTSAM;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.ONAGER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.PRINCESS_ADDA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.RAVANEN_KIMBOLT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.REDANIAN_AGENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.REDANIAN_SECRET_SERVICE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.SHIP_BALLISTA;

/// Two legal decks built around the Uroboros set (ADR 0030), so that the
/// fuzzing batch exercises them.
///
/// Nilfgaard "Fleet of Baccalà": Contaminators, Imperial Marines, Imperial Fleets, Toxicologists, Alba
/// Pikemen, Viper Witcher Adepts, Nilfgaardian Knights and Dimeritium Bombs in pairs with Abduction,
/// Sandor de Baccalà, Baccalà, Admiral Rompally, The Catriona, Battle Stations!, Rosa and Edna, Cahir
/// and a Standard Bearer; 25 cards (165 of 166 provisions). Northern Realms "Redanian Intelligence":
/// Redanian Secret Service, Redanian Agents, Ship Ballistas, Ballistas, Onagers, Blue Stripes
/// Commandos, Tridam Infantry and Field Medics in pairs with Drakenborg, Ravanen Kimbolt, Flotsam,
/// Princess Adda with Botchling, Bernard Loredo, Geralt: Axii, Alzur and a Dimeritium Bomb; 25 cards
/// (160 of 165). Both with Tactical Advantage.
public final class UroborosDecks {

    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(CONTAMINATOR, IMPERIAL_MARINE, IMPERIAL_FLEET, TOXICOLOGIST, ALBA_PIKEMAN, VIPER_WITCHER_ADEPT,
                    NILFGAARDIAN_KNIGHT, DIMERITIUM_BOMB),
            List.of(ABDUCTION, SANDOR_DE_BACCALA, BACCALA, ADMIRAL_ROMPALLY, THE_CATRIONA, BATTLE_STATIONS,
                    ROSA_AND_EDNA_VAR_ATTRE, CAHIR_DYFFRYN, STANDARD_BEARER));
    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(REDANIAN_SECRET_SERVICE, REDANIAN_AGENT, SHIP_BALLISTA, BALLISTA, ONAGER, BLUE_STRIPES_COMMANDO,
                    TRIDAM_INFANTRY, FIELD_MEDIC),
            List.of(DRAKENBORG, RAVANEN_KIMBOLT, FLOTSAM, PRINCESS_ADDA, BOTCHLING, BERNARD_LOREDO, GERALT_AXII, ALZUR,
                    DIMERITIUM_BOMB));

    private UroborosDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
