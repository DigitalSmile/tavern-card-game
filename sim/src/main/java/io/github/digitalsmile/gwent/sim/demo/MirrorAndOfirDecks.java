package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMasterMirrorCards.ALLGOD;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMasterMirrorCards.MASTER_MIRROR;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMasterMirrorCards.ONEIROMANCY;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.DULLA_KHAMANNI;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.MATTA_HUURI;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.OFIRI_MERCHANT;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.RADEYAH;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralMerchantsOfOfirCards.RUNEWRIGHT;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.OFFERING;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards.ALBA_SPEARMAN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.MASTER_OF_DISGUISE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.AMNESTY;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.ANGRY_MOB;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.FERGUS_VAR_EMREIS;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.MAGE_TORTURER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardMasterMirrorCards.URCHEON_OF_ERLENWALD;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.THANEDD_TURNCOAT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardProgressCards.DEITHWEN_ARBALEST;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.MANGONEL;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.ALCHEMIST;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.FIRE_SCORPION;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsBaseSetCards.BAN_ARD_TUTOR;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.AEDIRNIAN_MAULER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BALLISTA;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.DUN_BANNER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.FIELD_MEDIC;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_CAVALRY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.LYRIAN_CAVALRY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_ELITE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.SIEGE_TOWER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsMasterMirrorCards.AMPHIBIOUS_ASSAULT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsMasterMirrorCards.KING_BELOHUN;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.BLUE_STRIPES_SCOUT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.SIEGE_SUPPORT;

/// Two legal singleton decks built around the M2 slice 21 cards (the Master Mirror and Merchants of Ofir
/// sets, ADR 0033), so that the fuzzing batch exercises them; singleton, so that Radeyah's condition
/// holds. Both carry the Neutral cards of the slice: Master Mirror, Oneiromancy, Allgod with an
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
