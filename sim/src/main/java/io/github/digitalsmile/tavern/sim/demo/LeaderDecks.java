package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CURSED_SCROLL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.ENCHANTED_ARMOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.MAGIC_LAMP;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.RENFRI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.RENFRIS_GANG;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.ARD_FEAINN_TORTOISE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.AFFAN_HILLERGRAND;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.ANNA_HENRIETTA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.DAMIEN_DE_LA_TOUR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.DOUBLE_CROSS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.DUCAL_GUARD;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.ENSLAVE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.IMPOSTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.TACTICAL_DECISION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.TOUSSAINTOIS_HOSPITALITY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.THIRSTY_DAME;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.VINCENT_VAN_MOORLEHEM;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.PRINCE_STENNIS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.REINFORCEMENTS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VANDERGRIFT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VES;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.VISSEGERD;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.MAD_CHARGE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.RADOVIDS_ROYAL_GUARDS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.VOYMIR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.KING_RADOVID_V;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.MOBILIZATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.PINCER_MANEUVER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.RADOVID_JUDGMENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.ROYAL_INSPIRATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.UPRISING;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.ILDIKO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.KERACK_MARINE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.TEMERIAN_INFANTRY;

/// Decks for the leader abilities of ADR 0020. One deck per faction, whose leader
/// ability and stratagem rotate with the match seed, so that a batch plays every new leader
/// ability and Merchants of Ofir stratagem.
///
/// Northern Realms "Royal Court": no Neutral cards (Devotion for Radovid: Judgment), both Radovids,
/// Soldiers for Mobilization and Temerian Infantry, Grace units for Royal Inspiration; 25 cards,
/// 142 provisions. Nilfgaard "Renfri's Court": 27 units, so that Renfri and her gang find 25 in the
/// starting deck, Affan with four Flanking units, Damien, Anna Henrietta, Aristocrats for the
/// Imposter, one Buhurt; 28 cards, 160 provisions. Leader abilities add 15–17 provisions to the 150.
public final class LeaderDecks {

    /// Northern Realms leader abilities of ADR 0020, in rotation order.
    public static final List<Integer> NORTHERN_REALMS_LEADERS = List.of(MOBILIZATION, ROYAL_INSPIRATION,
            PINCER_MANEUVER, UPRISING);
    /// Nilfgaard leader abilities of ADR 0020, in rotation order.
    public static final List<Integer> NILFGAARD_LEADERS = List.of(TACTICAL_DECISION, TOUSSAINTOIS_HOSPITALITY,
            ENSLAVE, DOUBLE_CROSS, IMPOSTER);
    /// Stratagems both decks rotate through.
    public static final List<Integer> STRATAGEMS = List.of(TACTICAL_ADVANTAGE, ENCHANTED_ARMOR, CURSED_SCROLL,
            MAGIC_LAMP);

    private static final List<Integer> NORTHERN_REALMS_PAIRS = List.of(TEMERIAN_INFANTRY, CINTRIAN_KNIGHT,
            LYRIAN_SCYTHEMAN, KAEDWENI_KNIGHT, REDANIAN_KNIGHT, RADOVIDS_ROYAL_GUARDS, KERACK_MARINE, MAD_CHARGE);
    private static final List<Integer> NORTHERN_REALMS_SINGLES = List.of(KING_RADOVID_V, RADOVID_JUDGMENT,
            VANDERGRIFT, ILDIKO, PRINCE_STENNIS, VISSEGERD, VES, VOYMIR, REINFORCEMENTS);
    private static final List<Integer> NILFGAARD_PAIRS = List.of(RENFRIS_GANG, DUCAL_GUARD, ALBA_PIKEMAN,
            DAERLAN_SOLDIER, NILFGAARDIAN_KNIGHT, RECRUIT, THIRSTY_DAME, SEDITIOUS_ARISTOCRATS, SLAVE_HUNTER,
            IMPERA_BRIGADE, ARD_FEAINN_TORTOISE);
    private static final List<Integer> NILFGAARD_SINGLES = List.of(RENFRI, AFFAN_HILLERGRAND, DAMIEN_DE_LA_TOUR,
            ANNA_HENRIETTA, VINCENT_VAN_MOORLEHEM, BUHURT);

    private LeaderDecks() {
    }

    /// The Northern Realms deck with the first leader ability and stratagem.
    public static Deck northernRealms() {
        return northernRealms(0);
    }

    /// The Nilfgaard deck with the first leader ability and stratagem.
    public static Deck nilfgaard() {
        return nilfgaard(0);
    }

    /// The Northern Realms deck for a match: leader ability and stratagem picked by `matchSeed`.
    public static Deck northernRealms(long matchSeed) {
        return ScriptedDecks.deck(pick(NORTHERN_REALMS_LEADERS, matchSeed, 0), pick(STRATAGEMS, matchSeed, 8),
                NORTHERN_REALMS_PAIRS, NORTHERN_REALMS_SINGLES);
    }

    /// The Nilfgaard deck for a match: leader ability and stratagem picked by `matchSeed`.
    public static Deck nilfgaard(long matchSeed) {
        return ScriptedDecks.deck(pick(NILFGAARD_LEADERS, matchSeed, 16), pick(STRATAGEMS, matchSeed, 24),
                NILFGAARD_PAIRS, NILFGAARD_SINGLES);
    }

    /// One of `options`, by the byte of `seed` at bit `shift`.
    private static int pick(List<Integer> options, long seed, int shift) {
        return options.get((int) ((seed >>> shift) & 0xff) % options.size());
    }
}
