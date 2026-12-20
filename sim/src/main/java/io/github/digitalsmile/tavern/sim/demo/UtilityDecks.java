package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPRISONMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.*;

/// Two legal decks built from utility cards (artifacts, cooldowns and Resupply, plays from
/// the hand, deck and graveyards, Transform, Initiative), so that the fuzzing batch exercises them.
///
/// Northern Realms: 27 cards, 154 provisions. Nilfgaard: 28 cards, 150 provisions. Both with
/// Neutrals and Tactical Advantage.
public final class UtilityDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(WINCH, SIEGE_SUPPORT, REINFORCED_BALLISTA, CARROBALLISTA, KERACK_FRIGATE, BATTERING_RAM,
                    RIVIAN_PIKEMAN, LYRIAN_ARBALEST, CURSED_KNIGHT),
            List.of(FOLTESTS_PRIDE, WAR_CHARIOT, VYSOGOTA_OF_CORVO, BOTCHLING, VERNON_ROCHE, JOHN_NATALIS,
                    REINFORCEMENTS, ARMORY, SCORCH));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPRISONMENT, TACTICAL_ADVANTAGE,
            List.of(EXPERIMENTAL_REMEDY, ROT_TOSSER, FIRE_SCORPION, MAGNE_DIVISION, VENENDAL_ELITE, MENAGERIE_KEEPER,
                    HUNTING_PACK, BUHURT, SLAVE_INFANTRY, PETRIS_PHILTER),
            List.of(HEFTY_HELGE, MENNO_COEHOORN, SERRIT, AUCKES, LETHO_KINGSLAYER, FERCART, NECROMANCY, DUDU));

    private UtilityDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
