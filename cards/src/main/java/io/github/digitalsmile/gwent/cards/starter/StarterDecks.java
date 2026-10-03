package io.github.digitalsmile.gwent.cards.starter;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.IMPENETRABLE_FOG;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.PETER_SAAR_GWYNLEVE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.RECRUIT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.ASSASSINATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.LEO_BONHART;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.VREEMDE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.JOACHIM_DE_WETT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.OINTMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.SHILARD_FITZ_OESTERLEN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.VICOVARO_NOVICE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.VRYGHEFF;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.MAGNE_DIVISION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.MENNO_COEHOORN;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.AEDIRNIAN_MAULER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_CAVALRY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.ODRIN;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.VES;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.BLOODY_BARON;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.BLUE_STRIPES_SCOUT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.BOMBARDMENT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.DANDELION;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.KING_HENSELT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.QUEEN_MEVE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.SIEGE_MASTER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.STOCKPILE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.TEMERIAN_INFANTRY;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.FOLTESTS_PRIDE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.JOHN_NATALIS;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.REINFORCED_BALLISTA;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.WINCH;

/// The frozen starter decks (M0 exit criterion "starter deck lists transcribed and frozen"). The
/// original client's lists were not available, so these are house lists, decided in ADR 0013:
/// base set cards only (sets `BaseSet` and `Unmillable` of dump 14.4.0), one simple faction plan
/// each, about 140 of the 166 provisions, 25 cards with 22 units, Tactical Advantage as the
/// stratagem, and a tier 1 mirror close to even (Northern Realms 54–57%: 800 matches with seed 7,
/// 2,000 with seed 1).
///
/// - Northern Realms, "Siege Engineers": Stockpile; Soldiers and Siege Engines with cooldowns
///   (Siege Master, King Henselt, Winch), Formation and Inspired (Bloody Baron, Dandelion, Queen
///   Meve), Biting Frost.
/// - Nilfgaard, "Imperial Formation": Imperial Formation; Soldiers with turn-end abilities (Alba
///   Pikeman, Vrygheff, Ointment), Tactics from hand and deck (Magne Division, Menno), the top of
///   the deck (Vicovaro Novice), removal (Leo Bonhart, Assassination), Impenetrable Fog.
public final class StarterDecks {

    public static final StarterDeck NORTHERN_REALMS = new StarterDeck("Siege Engineers", Faction.NORTHERN_REALMS,
            list(STOCKPILE,
                    List.of(KAEDWENI_KNIGHT, LYRIAN_SCYTHEMAN, AEDIRNIAN_MAULER, BLUE_STRIPES_SCOUT, SIEGE_MASTER,
                            TEMERIAN_INFANTRY),
                    List.of(REINFORCED_BALLISTA, KAEDWENI_CAVALRY, BOMBARDMENT, BITING_FROST, WINCH, ODRIN, VES,
                            JOHN_NATALIS, FOLTESTS_PRIDE, DANDELION, BLOODY_BARON, QUEEN_MEVE, KING_HENSELT)));

    public static final StarterDeck NILFGAARD = new StarterDeck("Imperial Formation", Faction.NILFGAARD,
            list(IMPERIAL_FORMATION,
                    List.of(DAERLAN_SOLDIER, VICOVARO_NOVICE, RECRUIT, SLAVE_HUNTER, MAGNE_DIVISION, NILFGAARDIAN_KNIGHT,
                            ALBA_PIKEMAN),
                    List.of(OINTMENT, ASSASSINATION, IMPENETRABLE_FOG, PETER_SAAR_GWYNLEVE, VREEMDE, VRYGHEFF,
                            MENNO_COEHOORN, LEO_BONHART, CAHIR_DYFFRYN, SHILARD_FITZ_OESTERLEN, JOACHIM_DE_WETT)));

    private StarterDecks() {
    }

    /// Both starter decks, Northern Realms first.
    public static List<StarterDeck> all() {
        return List.of(NORTHERN_REALMS, NILFGAARD);
    }

    /// @param pairs   cards taken twice
    /// @param singles cards taken once
    private static DeckList list(int leader, List<Integer> pairs, List<Integer> singles) {
        var ids = new ArrayList<Integer>();
        for (int id : pairs) {
            ids.add(id);
            ids.add(id);
        }
        ids.addAll(singles);
        return new DeckList(leader, TACTICAL_ADVANTAGE, ids);
    }
}
