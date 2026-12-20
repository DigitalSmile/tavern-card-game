package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.AERONDIGHT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.ARCANE_TOME;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.ORNATE_CENSER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.RUNEMAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.TRISS_METEOR_SHOWER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.TROLL_PORTER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.VIAL_OF_FORBIDDEN_KNOWLEDGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.YENNEFER_ILLUSIONIST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.TOUSSAINTOIS_KNIGHT_ERRANT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.ARD_FEAINN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BEAUCLAIR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.GUILLAUME_DE_LAUNFAL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.KNIGHT_CHALLENGER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.OBSIDIAN_MIRROR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.SEDITIOUS_ARISTOCRATS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.VAN_MOORLEHEM_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.WINCH;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.BOHOLT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.KENNET_AND_GAR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.MELITELE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.MUTAGENERATOR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.REAVER_HUNTERS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.SQUIRE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.TEMPLE_OF_MELITELE_CONGREGATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.THE_MAIDENS_SHIELD;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.TRAVELING_PRIESTESS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.REDANIAN_AGENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.SIGISMUND_DIJKSTRA;

/// Two legal decks built around the Cursed Toad set (ADR 0031), so that the
/// fuzzing batch exercises them. Both carry a Vial of Forbidden Knowledge, so the Vials unseal.
///
/// Northern Realms "Melitele's Faithful": Reaver Hunters, Traveling Priestesses, Kaedweni Knights,
/// Tridam Infantry, Redanian Agents, Squires, Field Medics and Winches in pairs with The Maiden's
/// Shield, Mutagenerator, Boholt, Kennet and Gar, Melitele, Temple of Melitele: Congregation,
/// Sigismund Dijkstra, the Vial and a Redanian Knight; 25 cards (163 of 165 provisions). Nilfgaard
/// "Toussaint Court": Obsidian Mirrors, Knight Challengers, Toussaintois Knights-Errant, Infiltrators,
/// Fangs of the Empire, Seditious Aristocrats and Van Moorlehem Hunters in pairs with Beauclair,
/// Guillaume de Launfal, Ard Feainn, Aerondight, Arcane Tome, the Vial, Ornate Censer, Runemage,
/// Yennefer: Illusionist, Triss: Meteor Shower and Troll Porter; 25 cards (163 of 166). Both with
/// Tactical Advantage. Golden Nekker sits out: its condition never holds next to these golds.
public final class CursedToadDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(REAVER_HUNTERS, TRAVELING_PRIESTESS, KAEDWENI_KNIGHT, TRIDAM_INFANTRY, REDANIAN_AGENT, SQUIRE,
                    FIELD_MEDIC, WINCH),
            List.of(THE_MAIDENS_SHIELD, MUTAGENERATOR, BOHOLT, KENNET_AND_GAR, MELITELE, TEMPLE_OF_MELITELE_CONGREGATION,
                    SIGISMUND_DIJKSTRA, VIAL_OF_FORBIDDEN_KNOWLEDGE, REDANIAN_KNIGHT));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(OBSIDIAN_MIRROR, KNIGHT_CHALLENGER, TOUSSAINTOIS_KNIGHT_ERRANT, INFILTRATOR, FANGS_OF_THE_EMPIRE,
                    SEDITIOUS_ARISTOCRATS, VAN_MOORLEHEM_HUNTER),
            List.of(BEAUCLAIR, GUILLAUME_DE_LAUNFAL, ARD_FEAINN, AERONDIGHT, ARCANE_TOME, VIAL_OF_FORBIDDEN_KNOWLEDGE,
                    ORNATE_CENSER, RUNEMAGE, YENNEFER_ILLUSIONIST, TRISS_METEOR_SHOWER, TROLL_PORTER));

    private CursedToadDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
