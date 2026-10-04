package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards.ELTIBALD;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards.SANGREAL;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards.TAINTED_ALE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralInfusedCards.TRIAL_OF_THE_GRASSES;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.RECRUIT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.VANHEMAR;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.VINCENT_VAN_MOORLEHEM;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardInfusedCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.ASSASSINATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.LEO_BONHART;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.MENNO_COEHOORN;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsInfusedCards.KNIGHT_ERRANT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsInfusedCards.SQUIRE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.KERACK_MARINE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_ELITE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.SELTKIRK_OF_GULET;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.VANDERGRIFT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsProgressCards.DAMSEL_IN_DISTRESS;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.COODCOODAK;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.PRINCE_STENNIS;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.CURSED_KNIGHT;

/// Two legal decks built from the M2 slice 9 cards (Infused), so that the fuzzing batch exercises
/// infused abilities and categories (ADR 0019).
///
/// Northern Realms "Knights' Oath": Knight-Errant and Squire among Knights, Damsel in Distress,
/// the Neutral alchemy (Trial of the Grasses, Tainted Ale, Sangreal) and Eltibald; 25 cards, 152
/// provisions. Nilfgaard "Eclipse": the Cultists with The Eternal Eclipse and Master of Ceremonies
/// (and gold units for him to pick), Tibor, Toxicologist, Imperial Fleet and the Servant; 25 cards,
/// 153 provisions. Both with Tactical Advantage.
public final class InfusedDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(KNIGHT_ERRANT, SQUIRE, CINTRIAN_KNIGHT, REDANIAN_KNIGHT, KAEDWENI_KNIGHT, CURSED_KNIGHT,
                    REDANIAN_ELITE, KERACK_MARINE),
            List.of(ELTIBALD, SANGREAL, TRIAL_OF_THE_GRASSES, TAINTED_ALE, DAMSEL_IN_DISTRESS, VANDERGRIFT,
                    SELTKIRK_OF_GULET, PRINCE_STENNIS, COODCOODAK));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPRISONMENT, TACTICAL_ADVANTAGE,
            List.of(ETERNAL_ECLIPSE_DEACON, ETERNAL_ECLIPSE_INITIATE, TOXICOLOGIST, IMPERIAL_FLEET,
                    VAN_MOORLEHEM_SERVANT, ALBA_PIKEMAN, DAERLAN_SOLDIER, RECRUIT),
            List.of(TIBOR_EGGEBRACHT, THE_ETERNAL_ECLIPSE, MASTER_OF_CEREMONIES, CAHIR_DYFFRYN, VANHEMAR,
                    VINCENT_VAN_MOORLEHEM, LEO_BONHART, ASSASSINATION, MENNO_COEHOORN));

    private InfusedDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
