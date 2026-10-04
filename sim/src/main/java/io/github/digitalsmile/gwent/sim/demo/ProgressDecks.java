package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.ALZURS_THUNDER;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralProgressCards.ALZUR;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralProgressCards.DWIMVEANDRA;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralProgressCards.RAGH_NAR_ROOG;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.ALBA_ARMORED_CAVALRY;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.RECRUIT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.THIRSTY_DAME;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards.DEITHWEN_ARBALEST;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards.MASQUERADE_BALL;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards.USURPER_OFFICER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REINFORCED_TREBUCHET;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsProgressCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.BATTERING_RAM;

/// Two legal decks built from the M2 slice 8 cards (Patience, Counters, evolve, Scenarios), so that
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
