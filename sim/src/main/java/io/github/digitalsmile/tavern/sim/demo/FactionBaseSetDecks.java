package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ALBA_SPEARMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ARDAL_AEP_DAHY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ASSIRE_VAR_ANAHID;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CANTARELLA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CYNTHIA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.EMHYR_VAR_EMREIS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.FALSE_CIRI;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.FRINGILLA_VIGO;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERIAL_DIPLOMACY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.LETHO_OF_GULET;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NAUZICAA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.SLAVE_DRIVER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.SPOTTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.STEFAN_SKELLEN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.VILGEFORTZ;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.YENNEFERS_INVOCATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.BATTLE_PREPARATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BAN_ARD_TUTOR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLOODY_FLAIL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.DRAUG;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KING_FOLTEST;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.MAD_KIYAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.PRINCESS_PAVETTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.PRISCILLA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.ROCHE_MERCILESS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SABRINAS_INFERNO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VANDERGRIFTS_BLADE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BOMBARDMENT;

/// Two legal decks built around the Northern Realms and Nilfgaard base sets (ADR 0023), so that the
/// fuzzing batch exercises them.
///
/// Northern Realms "Kaedwen Court": King Foltest, Draug, Mad Kiyan, Pavetta, Priscilla, Roche:
/// Merciless, Sabrina's Inferno, Vandergrift's Blade, Bloody Flail, Ban Ard Tutors with Bombardments;
/// 25 cards. Nilfgaard "Imperial Intrigue": Ardal aep Dahy, Assire, Cantarella, Cynthia, Emhyr, False
/// Ciri, Fringilla, Letho, Stefan Skellen, Vilgefortz, Yennefer's Invocation, Infiltrators, Spotters,
/// Slave Drivers and four Tactics; 25 cards. Both with Tactical Advantage.
public final class FactionBaseSetDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(BAN_ARD_TUTOR, BLUE_STRIPES_COMMANDO, KAEDWENI_KNIGHT, TRIDAM_INFANTRY, FIELD_MEDIC, REDANIAN_KNIGHT,
                    LYRIAN_SCYTHEMAN, BOMBARDMENT),
            List.of(KING_FOLTEST, DRAUG, MAD_KIYAN, PRINCESS_PAVETTA, PRISCILLA, ROCHE_MERCILESS, SABRINAS_INFERNO,
                    VANDERGRIFTS_BLADE, BLOODY_FLAIL));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(ALBA_SPEARMAN, INFILTRATOR, NAUZICAA_BRIGADE, SLAVE_DRIVER, SPOTTER, IMPERIAL_DIPLOMACY,
                    BATTLE_PREPARATION),
            List.of(ARDAL_AEP_DAHY, ASSIRE_VAR_ANAHID, CANTARELLA, CYNTHIA, EMHYR_VAR_EMREIS, FALSE_CIRI, FRINGILLA_VIGO,
                    LETHO_OF_GULET, STEFAN_SKELLEN, VILGEFORTZ, YENNEFERS_INVOCATION));

    private FactionBaseSetDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
