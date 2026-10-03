package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.*;

/// Two legal decks built from the M2 batch 4 keyword cards, so that the fuzzing batch exercises
/// Poison, Seize, Deathblow, Duel, Grace, Exposed, Barricade, Crew, Adrenaline, Bonded, Devotion
/// and Assimilate.
///
/// Northern Realms (no Neutral cards, so Devotion holds): 26 cards, 128 provisions, Tactical
/// Advantage. Nilfgaard with Neutrals: 29 cards, 148 provisions, Basilisk Venom as the stratagem.
public final class KeywordDecks {

    private static final ScriptRegistry REGISTRY = ScriptedDecks.registry();

    private static final Deck NORTHERN_REALMS = deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(KAEDWENI_REVENANT, REDANIAN_ELITE, REDANIAN_ARCHER, REDANIAN_KNIGHT, SIEGE_TOWER,
                    REINFORCED_TREBUCHET, CINTRIAN_KNIGHT, CINTRIAN_ENCHANTRESS, KERACK_MARINE, SIEGE_LADDER),
            List.of(FORBIDDEN_MAGIC, BOILING_OIL, SELTKIRK_OF_GULET, BERNARD_LOREDO, VANDERGRIFT, ODRIN));
    private static final Deck NILFGAARD = deck(IMPRISONMENT, BASILISK_VENOM,
            List.of(FANGS_OF_THE_EMPIRE, IMPERA_ENFORCERS, MAGE_INFILTRATOR, ANGRY_MOB, KNIGHT_CHALLENGER,
                    ARD_FEAINN_TORTOISE, MAGE_TORTURER, IMPERIAL_DIVINER, KING_COBRA, CUTTHROAT, AMNESTY),
            List.of(SWEERS, VATTIER_DE_RIDEAUX, FERGUS_VAR_EMREIS, CADAVERINE, ESKEL, VESEMIR, LAMBERT));

    private KeywordDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }

    private static Deck deck(int leader, int stratagem, List<Integer> pairs, List<Integer> singles) {
        var cards = new ArrayList<CardDef>();
        for (int id : pairs) {
            cards.add(REGISTRY.reference(id));
            cards.add(REGISTRY.reference(id));
        }
        singles.forEach(id -> cards.add(REGISTRY.reference(id)));
        return new Deck(REGISTRY.reference(leader), REGISTRY.reference(stratagem), cards);
    }
}
