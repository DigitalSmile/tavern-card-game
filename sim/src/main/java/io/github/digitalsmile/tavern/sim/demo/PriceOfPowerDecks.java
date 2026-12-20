package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ESKEL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VESEMIR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.GERALT_AXII;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.ALISSA_HENSON;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.BEARIFICATION;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.MEGASCOPE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.TELEPORTATION;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.THE_MUSHY_TRUFFLE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.ALZUR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.GERALT_QUEN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_CROSSBOWMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.RAMON_TYRCONNEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.WAR_COUNCIL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.BLIGHTMAKER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.DEAD_MANS_TONGUE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.ILLUSIONIST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.IMPERIAL_PRACTITIONER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.LYDIA_VAN_BREDEVOORT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.MAGE_ASSASSIN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.MASTER_OF_PUPPETS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.RIENCE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.THANEDD_TURNCOAT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.GORTHUR_GVAED;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.KOLGRIM;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_ADEPT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.DONIMIR_OF_TROY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.SHANI;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.CASTING_CONTEST;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.CHAPTER_OF_WIZARDS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.RAFFARDS_VENGEANCE;

/// Two legal decks built around the Price of Power set (ADR 0029), so that the
/// fuzzing batch exercises them.
///
/// Northern Realms "Chapter of Wizards": Chapter of Wizards and Raffard's Vengeance with Casting
/// Contests, Blue Stripes Commandos, Ballistas, Iron Falcon Infantry, Tridam Infantry and Kaedweni
/// Knights in pairs (Raffard's Crew, Orders to rearm, the Truffle's Bonded unit), a Megascope and
/// Teleportation, Bearification for the artifacts, The Mushy Truffle, Alissa Henson with a Dimeritium
/// Bomb, Donimir, Shani, Alzur, Geralt: Quen and Geralt: Axii; 25 cards, 17 units (160 of 165
/// provisions). Nilfgaard "Thanedd Coup": Rience, Dead Man's Tongue and Lydia with
/// Blightmakers, Mage Assassins, Masters of Puppets, Thanedd Turncoats, Imperial Practitioners and
/// Illusionists in pairs, Gorthur Gvaed, Kolgrim, Ramon, War Council, Vesemir, Eskel, Geralt: Axii and
/// three bronzes; 25 cards (163 of 166). Both with Tactical Advantage.
public final class PriceOfPowerDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(CASTING_CONTEST, BLUE_STRIPES_COMMANDO, BALLISTA, IRON_FALCON_INFANTRY, TRIDAM_INFANTRY,
                    KAEDWENI_KNIGHT),
            List.of(MEGASCOPE, TELEPORTATION, DIMERITIUM_BOMB, CHAPTER_OF_WIZARDS, RAFFARDS_VENGEANCE, BEARIFICATION,
                    THE_MUSHY_TRUFFLE, ALISSA_HENSON, DONIMIR_OF_TROY, SHANI, ALZUR, GERALT_QUEN, GERALT_AXII));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(BLIGHTMAKER, MAGE_ASSASSIN, MASTER_OF_PUPPETS, THANEDD_TURNCOAT, IMPERIAL_PRACTITIONER, ILLUSIONIST),
            List.of(RIENCE, DEAD_MANS_TONGUE, LYDIA_VAN_BREDEVOORT, VIPER_WITCHER_ADEPT, GORTHUR_GVAED, KOLGRIM,
                    RAMON_TYRCONNEL, WAR_COUNCIL, VESEMIR, ALBA_PIKEMAN, ESKEL, GERALT_AXII, ARD_FEAINN_CROSSBOWMAN));

    private PriceOfPowerDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
