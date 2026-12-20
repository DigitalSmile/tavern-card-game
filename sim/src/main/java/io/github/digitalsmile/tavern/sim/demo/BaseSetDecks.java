package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.CIRI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.COLOSSAL_IFRIT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.COMMANDERS_HORN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DOPPLER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ENRAGED_IFRIT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ESKEL_PATHFINDER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.FRENZIED_DAO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GERALT_IGNI;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.IRIS_COMPANIONS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.IRIS_VON_EVEREC;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.MYRGTABRAKKE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.OCVIST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.PRIMORDIAL_DAO;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.REGIS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.REGIS_HIGHER_VAMPIRE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ROACH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ROCK_BARRAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SAESENTHESSIS_BLAZE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SCEPTER_OF_STORMS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SIHIL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STREGOBOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRISS_BUTTERFLIES;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRISS_MERIGOLD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VAEDERMAKAR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VILLENTRETENMERTH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WYVERN_SCALE_SHIELD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERA_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.RECRUIT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.DAERLAN_SOLDIER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.IMPERIAL_FORMATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.SLAVE_HUNTER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.SHIELDWALL;

/// Two legal decks built around the Neutral base set (ADR 0021), so that the
/// fuzzing batch exercises them.
///
/// Northern Realms "Witcher's Contract": Ciri, Geralt: Igni, both Regises, both Trisses, Vaedermakar
/// with Scepter of Storms and Biting Frost, Roach, Sihil, Commander's Horn, Stregobor, Eskel; 25
/// cards, 161 provisions. Nilfgaard "Dragons and Constructs": the four Dragons (Lineage 4), the four
/// Constructs with Rock Barrages, both Irises, Doppler, Wyvern Scale Shield; 25 cards, 165
/// provisions. Both with Tactical Advantage.
public final class BaseSetDecks {

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(BITING_FROST, WYVERN_SCALE_SHIELD, KAEDWENI_KNIGHT, LYRIAN_SCYTHEMAN, REDANIAN_KNIGHT,
                    CINTRIAN_KNIGHT),
            List.of(CIRI, GERALT_IGNI, REGIS, TRISS_MERIGOLD, TRISS_BUTTERFLIES, VAEDERMAKAR, SCEPTER_OF_STORMS,
                    COMMANDERS_HORN, ROACH, SIHIL, REGIS_HIGHER_VAMPIRE, STREGOBOR, ESKEL_PATHFINDER));
    private static final Deck NILFGAARD = ScriptedDecks.deck(IMPERIAL_FORMATION, TACTICAL_ADVANTAGE,
            List.of(ROCK_BARRAGE, DOPPLER, SLAVE_HUNTER, DAERLAN_SOLDIER, IMPERA_BRIGADE, RECRUIT, FANGS_OF_THE_EMPIRE),
            List.of(VILLENTRETENMERTH, OCVIST, MYRGTABRAKKE, SAESENTHESSIS_BLAZE, IRIS_VON_EVEREC, IRIS_COMPANIONS,
                    ENRAGED_IFRIT, PRIMORDIAL_DAO, COLOSSAL_IFRIT, FRENZIED_DAO, WYVERN_SCALE_SHIELD));

    private BaseSetDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }
}
