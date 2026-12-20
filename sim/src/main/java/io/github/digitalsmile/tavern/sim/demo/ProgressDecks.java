package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ALZURS_THUNDER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.RAGH_NAR_ROOG;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralPriceOfPowerCards.DWIMVEANDRA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.ALZUR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ALBA_ARMORED_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.DEITHWEN_ARBALEST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPRISONMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.USURPER_OFFICER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.MASQUERADE_BALL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.THIRSTY_DAME;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.*;

/// Two legal decks built from Patience, Counter, evolve and Scenario cards, so that
/// the fuzzing batch exercises them (ADR 0018).
///
/// Northern Realms "Ban Ard": the Patience mages, Hubert, Viraxas and the Siege Scenario with its
/// Siege Engines; 26 cards, 157 provisions. Nilfgaard "Masquerade": Aristocrats for the Ball, Spells
/// for Alzur, Ragh Nar Roog, the Usurper and Deithwen; 26 cards, 151 provisions. Both with Tactical
/// Advantage.
public final class ProgressDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(BAN_ARD_STUDENT, ARETUZA_STUDENT, ARETUZA_ADEPT, MEDITATING_MAGE, ALUMNI, REINFORCED_TREBUCHET,
                    BATTERING_RAM, CINTRIAN_KNIGHT, PRACTICE_MAKES_PERFECT),
            List.of(KEIRA_METZ, GERHART_OF_AELLE, ISTREDD, LETICIA_CHARBONNEAU, HUBERT_REJK, VIRAXAS_PRINCE, SIEGE,
                    DWIMVEANDRA));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPRISONMENT, TACTICAL_ADVANTAGE,
            List.of(DEITHWEN_ARBALEST, THIRSTY_DAME, FANGS_OF_THE_EMPIRE, SEDITIOUS_ARISTOCRATS, IMPERA_BRIGADE,
                    ALBA_ARMORED_CAVALRY, DAERLAN_SOLDIER, RECRUIT, STAMMELFORDS_TREMORS, ALZURS_THUNDER, DWIMVEANDRA),
            List.of(USURPER_OFFICER, MASQUERADE_BALL, ALZUR, RAGH_NAR_ROOG));

    private ProgressDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
