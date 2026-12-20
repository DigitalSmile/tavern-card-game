package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.ALLGOD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.MASTER_MIRROR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.OFFERING;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.ONEIROMANCY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.DULLA_KHAMANNI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.MATTA_HUURI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.OFIRI_MERCHANT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.RADEYAH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.RUNEWRIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ALBA_SPEARMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.DEITHWEN_ARBALEST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.FIRE_SCORPION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MANGONEL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MASTER_OF_DISGUISE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.AMNESTY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.ANGRY_MOB;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.FERGUS_VAR_EMREIS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.MAGE_TORTURER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.URCHEON_OF_ERLENWALD;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.THANEDD_TURNCOAT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALCHEMIST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.AEDIRNIAN_MAULER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BAN_ARD_TUTOR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.DUN_BANNER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SIEGE_SUPPORT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SIEGE_TOWER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.AMPHIBIOUS_ASSAULT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.KING_BELOHUN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BLUE_STRIPES_SCOUT;

/// Two legal singleton decks built around the Master Mirror and Merchants of Ofir sets
/// (ADR 0033), so that the fuzzing batch exercises them; singleton, so that Radeyah's condition
/// holds. Both carry the sets' Neutral cards: Master Mirror, Oneiromancy, Allgod with an
/// Offering, Radeyah, Matta Hu'uri, Dulla kh'Amanni with Runewright and an Ofiri Merchant.
///
/// Northern Realms "Kerack Harbour": Amphibious Assault and King Belohun with fourteen cheap bronze
/// units; 25 cards (150 of 165 provisions). Nilfgaard "Erlenwald Court": Urcheon of Erlenwald, Fergus
/// var Emreis and the cards that give Spying, with cheap bronze units; 25 cards (146 of 166). Both with
/// Tactical Advantage.
public final class MirrorAndOfirDecks {

    private static final List<Integer> NEUTRALS = List.of(MASTER_MIRROR, ONEIROMANCY, ALLGOD, OFFERING, RADEYAH,
            MATTA_HUURI, DULLA_KHAMANNI, RUNEWRIGHT, OFIRI_MERCHANT);

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE, List.of(),
            Stream.concat(NEUTRALS.stream(), Stream.of(AMPHIBIOUS_ASSAULT, KING_BELOHUN, KAEDWENI_KNIGHT,
                    TRIDAM_INFANTRY, REDANIAN_KNIGHT, FIELD_MEDIC, BALLISTA, SIEGE_TOWER, SIEGE_SUPPORT,
                    BLUE_STRIPES_SCOUT, DUN_BANNER, KAEDWENI_CAVALRY, REDANIAN_ELITE, BAN_ARD_TUTOR, AEDIRNIAN_MAULER,
                    LYRIAN_CAVALRY)).toList());
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE, List.of(),
            Stream.concat(NEUTRALS.stream(), Stream.of(URCHEON_OF_ERLENWALD, FERGUS_VAR_EMREIS, MAGE_TORTURER,
                    THANEDD_TURNCOAT, SEDITIOUS_ARISTOCRATS, ANGRY_MOB, AMNESTY, DEITHWEN_ARBALEST, FIRE_SCORPION,
                    IMPERA_BRIGADE, ALCHEMIST, MANGONEL, SLAVE_HUNTER, MASTER_OF_DISGUISE, INFILTRATOR, ALBA_SPEARMAN))
                    .toList());

    private MirrorAndOfirDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
