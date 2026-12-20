package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SUNSET_WANDERERS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.HEN_GAIDTH_SWORD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.LADY_OF_THE_LAKE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.LAND_OF_A_THOUSAND_FABLES;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.MUSICIANS_OF_BLAVIKEN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.REGIS_BLOODLUST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.RING_OF_FAVOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.SPRING_EQUINOX;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.SYANNA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.TESHAM_MUTNA_SWORD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.VIVIENNE_ORIOLE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.CANTARELLA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.JAN_CALVEIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NAUZICAA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.SLAVE_DRIVER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.SPOTTER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.STANDARD_BEARER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.VILGEFORTZ;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.DUCHESS_INFORMANT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.MILTON_DE_PEYRAC_PEYRAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.PALMERIN_DE_LAUNFAL;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.RODERICK_OF_DUN_TYNNE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.TOURNEY_SHAELMAAR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.AMNESTY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.QUEEN_ADALIA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.WINDHALM_OF_ATTRE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;

/// Two legal decks built around the Crimson Curse set and the start placements
/// (ADR 0024), so that the fuzzing batch exercises them.
///
/// Northern Realms "Blood and Wine": Queen Adalia, Windhalm, Hen Gaidth Sword, Lady of the Lake,
/// Syanna, Vivienne, Tesham Mutna Sword, Sunset Wanderers, Ring of Favor, Regis: Bloodlust, Spring
/// Equinoxes with Biting Frosts; 25 cards. Nilfgaard "Toussaint Court": Milton, Palmerin, Roderick,
/// Tourney Shaelmaar, Jan Calveit, Land of a Thousand Fables, Cantarella, Vilgefortz, and Musicians of
/// Blaviken, which start on the Ranged row because no other card costs 4, and Amnesty; 25 cards. Both with
/// Tactical Advantage.
public final class CrimsonCurseDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(SPRING_EQUINOX, BLUE_STRIPES_COMMANDO, KAEDWENI_KNIGHT, TRIDAM_INFANTRY, REDANIAN_KNIGHT,
                    BITING_FROST, FIELD_MEDIC),
            List.of(QUEEN_ADALIA, WINDHALM_OF_ATTRE, HEN_GAIDTH_SWORD, LADY_OF_THE_LAKE, SYANNA, VIVIENNE_ORIOLE,
                    TESHAM_MUTNA_SWORD, SUNSET_WANDERERS, RING_OF_FAVOR, REGIS_BLOODLUST, LYRIAN_SCYTHEMAN));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(DUCHESS_INFORMANT, NAUZICAA_BRIGADE, ALBA_PIKEMAN, STANDARD_BEARER, NILFGAARDIAN_KNIGHT,
                    SLAVE_DRIVER, SPOTTER, AMNESTY),
            List.of(MILTON_DE_PEYRAC_PEYRAN, PALMERIN_DE_LAUNFAL, RODERICK_OF_DUN_TYNNE, TOURNEY_SHAELMAAR,
                    JAN_CALVEIT, LAND_OF_A_THOUSAND_FABLES, MUSICIANS_OF_BLAVIKEN, CANTARELLA, VILGEFORTZ));

    private CrimsonCurseDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
