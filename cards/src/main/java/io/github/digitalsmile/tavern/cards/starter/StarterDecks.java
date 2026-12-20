package io.github.digitalsmile.tavern.cards.starter;

import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.ABAYA;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.BRIDGE_TROLL;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.CARAPACE;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.CELAENO_HARPY;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.FOGLET;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.GHOUL;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.GRIFFIN;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.HIDEOUS_FEAST;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.IMPERIAL_MANTICORE;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.KAYRAN;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.MIRUNA;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.MOURNTART;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.NEKKER;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.OZZREL;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.PREDATORY_DIVE;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.ROTFIEND;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.SLYZARD;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.TOAD_PRINCE;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.VRAN_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.WERECAT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.IMPENETRABLE_FOG;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.ASSASSINATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.LEO_BONHART;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MAGNE_DIVISION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.MENNO_COEHOORN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.PETER_SAAR_GWYNLEVE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.VREEMDE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.JOACHIM_DE_WETT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.OINTMENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SHILARD_FITZ_OESTERLEN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.VICOVARO_NOVICE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.VRYGHEFF;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.AEDIRNIAN_MAULER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FOLTESTS_PRIDE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.JOHN_NATALIS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_CAVALRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.ODRIN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.REINFORCED_BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.VES;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.WINCH;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BLOODY_BARON;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BLUE_STRIPES_SCOUT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BOMBARDMENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.DANDELION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.KING_HENSELT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.QUEEN_MEVE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.SIEGE_MASTER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.STOCKPILE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.TEMERIAN_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.BLUE_MOUNTAIN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.CIARAN_AEP_EASNILLEN;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_ARCHER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_BOWMAN;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_SENTRY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ELVEN_WARDANCER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.GUERILLA_TACTICS;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.HAWKER_HEALER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.IDA_EMEAN_AEP_SIVNEY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ISENGRIM_FAOILTIARNA;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MALENA;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MILAEN;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MILVA;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.TORUVIEL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_DRAGOON;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_OFFICER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_VANGUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.YAEVINN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARCRIER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.BLUEBOY_LUGOS;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.BROKVAR_ARCHER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.DJENGE_FRETT;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.DONAR_AN_HINDAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.DRUMMOND_WARMONGER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.HEMDALL;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.HEYMAEY_PROTECTOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.HEYMAEY_SPEARMAIDEN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.HJALMAR_AN_CRAITE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.JUTTA_AN_DIMUN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MADMAN_LUGOS;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.RECKLESS_FLURRY;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.SAVAGE_BEAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.TUIRSEACH_AXEMAN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.TUIRSEACH_VETERAN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.WILD_BOAR_OF_THE_SEA;

/// The frozen starter decks. The original client's lists were not available, so these are house
/// lists, decided in ADR 0013: base set cards only (sets `BaseSet` and `Unmillable` of dump
/// 14.4.0), one simple faction plan each, about 140 of the 166 provisions, 25 cards with 22 units,
/// Tactical Advantage as the stratagem, and a tier 1 mirror close to even.
///
/// - Northern Realms, "Siege Engineers": Stockpile; Soldiers and Siege Engines with cooldowns
///   (Siege Master, King Henselt, Winch), Formation and Inspired (Bloody Baron, Dandelion, Queen
///   Meve), Biting Frost.
/// - Nilfgaard, "Imperial Formation": Imperial Formation; Soldiers with turn-end abilities (Alba
///   Pikeman, Vrygheff, Ointment), Tactics from hand and deck (Magne Division, Menno), the top of
///   the deck (Vicovaro Novice), removal (Leo Bonhart, Assassination), Impenetrable Fog.
/// - Monsters, "Hungry Hollow": Carapace; units that eat allies (Consume: Ghoul, Slyzard, Celaeno
///   Harpy, Toad Prince, Ozzrel, Kayran) and allies that reward dying (Deathwish: Foglet, Bridge
///   Troll, Rotfiend, Imperial Manticore, Miruna, Werecat), Thrive (Nekker, Abaya), Mourntart.
/// - Skellige, "Raiders of An Craite": Reckless Flurry; warriors that wound the enemy and themselves
///   (Heymaey Spearmaiden, Tuirseach Veteran, Jutta an Dimun), then cash in on damaged units with
///   Bloodthirst and Berserk (An Craite Warcrier, Donar an Hindar, Madman Lugos, Gutting Slash),
///   Bleeding (Savage Bear, An Craite Warrior), 135 of 166 provisions with 23 units.
/// - Scoia'tael, "Elven Vanguard": Guerilla Tactics; Elves that strike from the right row (Vrihedd
///   Officer, Hawker Healer, Dol Blathanna Archer, Milaen, Toruviel) and punish or reward movement
///   (Vrihedd Dragoon, Vrihedd Brigade, Dol Blathanna Sentry, Malena, Ciaran, Milva), Elven
///   Deadeyes (Waylay).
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

    public static final StarterDeck MONSTERS = new StarterDeck("Hungry Hollow", Faction.MONSTERS,
            list(CARAPACE,
                    List.of(NEKKER, GHOUL, SLYZARD, FOGLET, BRIDGE_TROLL, ROTFIEND),
                    List.of(CELAENO_HARPY, VRAN_WARRIOR, GRIFFIN, HIDEOUS_FEAST, PREDATORY_DIVE, ABAYA,
                            IMPERIAL_MANTICORE, MIRUNA, WERECAT, TOAD_PRINCE, OZZREL, KAYRAN, MOURNTART)));
    public static final StarterDeck SKELLIGE = new StarterDeck("Raiders of An Craite", Faction.SKELLIGE,
            list(RECKLESS_FLURRY,
                    List.of(AN_CRAITE_WARCRIER, HEYMAEY_SPEARMAIDEN, TUIRSEACH_AXEMAN, BROKVAR_ARCHER, TUIRSEACH_VETERAN,
                            HEYMAEY_PROTECTOR),
                    List.of(SAVAGE_BEAR, AN_CRAITE_WARRIOR, GUTTING_SLASH, MARDROEME, DRUMMOND_WARMONGER, DJENGE_FRETT,
                            JUTTA_AN_DIMUN, BLUEBOY_LUGOS, DONAR_AN_HINDAR, MADMAN_LUGOS, HJALMAR_AN_CRAITE, HEMDALL,
                            WILD_BOAR_OF_THE_SEA)));
    public static final StarterDeck SCOIATAEL = new StarterDeck("Elven Vanguard", Faction.SCOIATAEL,
            list(GUERILLA_TACTICS,
                    List.of(VRIHEDD_DRAGOON, VRIHEDD_BRIGADE, VRIHEDD_OFFICER, DOL_BLATHANNA_BOWMAN, HAWKER_HEALER,
                            DOL_BLATHANNA_ARCHER),
                    List.of(ELVEN_WARDANCER, BLUE_MOUNTAIN_ELITE, WAYLAY, DOL_BLATHANNA_SENTRY, VRIHEDD_VANGUARD,
                            MALENA, CIARAN_AEP_EASNILLEN, IDA_EMEAN_AEP_SIVNEY, MILVA, YAEVINN, ISENGRIM_FAOILTIARNA,
                            TORUVIEL, MILAEN)));

    private StarterDecks() {
    }

    /// The starter decks, Northern Realms first, then Nilfgaard, Monsters, Skellige and Scoia'tael.
    public static List<StarterDeck> all() {
        return List.of(NORTHERN_REALMS, NILFGAARD, MONSTERS, SKELLIGE, SCOIATAEL);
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
