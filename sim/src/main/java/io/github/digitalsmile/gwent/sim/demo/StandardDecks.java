package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.DAZHBOG_RUNESTONE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.IMPERIAL_DIPLOMACY;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.ZORIA_RUNESTONE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.*;

/// Two legal decks built from the M2 batch 5 cards (plain abilities, row choices, Create), so that
/// the fuzzing batch exercises them.
///
/// Northern Realms: 26 cards, 158 provisions. Nilfgaard: 26 cards, 146 provisions. Both with
/// Neutrals and Tactical Advantage.
public final class StandardDecks {

    private static final ScriptRegistry REGISTRY = ScriptedDecks.registry();

    private static final Deck NORTHERN_REALMS = deck(SHIELDWALL,
            List.of(DAMNED_SORCERESS, LYRIAN_SCYTHEMAN, CINTRIAN_ROYAL_GUARD, KERACK_CITY_GUARD, POOR_FUCKING_INFANTRY,
                    MAD_CHARGE, TARGET_PRACTICE, CARAVAN_GUARD),
            List.of(VES, DETHMOLD, PRINCE_STENNIS, VINCENT_MEIS, BLACK_RAYLA, ANNA_STRENGER, KING_ROEGNER,
                    PRINCE_ANSEIS, VISSEGERD, ZORIA_RUNESTONE));
    private static final Deck NILFGAARD = deck(IMPRISONMENT,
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

    private static Deck deck(int leader, List<Integer> pairs, List<Integer> singles) {
        var cards = new ArrayList<CardDef>();
        for (int id : pairs) {
            cards.add(REGISTRY.reference(id));
            cards.add(REGISTRY.reference(id));
        }
        singles.forEach(id -> cards.add(REGISTRY.reference(id)));
        return new Deck(REGISTRY.reference(leader), REGISTRY.reference(TACTICAL_ADVANTAGE), cards);
    }
}
