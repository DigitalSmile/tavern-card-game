package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPRISONMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsThronebreakerCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.*;

/// Two legal decks built from plain-ability cards, row choices and Create, so that
/// the fuzzing batch exercises them.
///
/// Northern Realms: 26 cards, 158 provisions. Nilfgaard: 26 cards, 146 provisions. Both with
/// Neutrals and Tactical Advantage.
public final class StandardDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(DAMNED_SORCERESS, LYRIAN_SCYTHEMAN, CINTRIAN_ROYAL_GUARD, KERACK_CITY_GUARD, POOR_FUCKING_INFANTRY,
                    MAD_CHARGE, TARGET_PRACTICE, CARAVAN_GUARD),
            List.of(VES, DETHMOLD, PRINCE_STENNIS, VINCENT_MEIS, BLACK_RAYLA, ANNA_STRENGER, KING_ROEGNER,
                    PRINCE_ANSEIS, VISSEGERD, ZORIA_RUNESTONE));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPRISONMENT, TACTICAL_ADVANTAGE,
            List.of(MANGONEL, TOUSSAINTOIS_KNIGHT_ERRANT, BATTLE_PREPARATION, NAUZICAA_SERGEANT, BUHURT, ASSASSINATION,
                    TOURNEY_JOUST, IMPERIAL_DIPLOMACY),
            List.of(CEALLACH_DYFFRYN, TREASON, LEO_BONHART, VREEMDE, VIVIENNE_DE_TABRIS, PHILIPPE_VAN_MOORLEHEM,
                    YENNEFER_OF_VENGERBERG, NIVELLEN, GERMAIN_PIQUANT, DAZHBOG_RUNESTONE));

    private StandardDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
