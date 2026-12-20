package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TAINTED_ALE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRIAL_OF_THE_GRASSES;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.SANGREAL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.ELTIBALD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPRISONMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.CURSED_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.PRINCE_STENNIS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SELTKIRK_OF_GULET;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VANDERGRIFT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.COODCOODAK;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.DAMSEL_IN_DISTRESS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.KNIGHT_ERRANT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.SQUIRE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.KERACK_MARINE;

/// Two legal decks built from the Infused cards, so that the fuzzing batch exercises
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
