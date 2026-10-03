package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.BUHURT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.SHIELDWALL;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.*;

/// Two legal decks built from the M2 batch 6 cards (artifacts, cooldowns and Resupply, plays from
/// the hand, deck and graveyards, Transform, Initiative), so that the fuzzing batch exercises them.
///
/// Northern Realms: 27 cards, 154 provisions. Nilfgaard: 28 cards, 150 provisions. Both with
/// Neutrals and Tactical Advantage.
public final class UtilityDecks {

    private static final ScriptRegistry REGISTRY = ScriptedDecks.registry();

    private static final Deck NORTHERN_REALMS = deck(SHIELDWALL,
            List.of(WINCH, SIEGE_SUPPORT, REINFORCED_BALLISTA, CARROBALLISTA, KERACK_FRIGATE, BATTERING_RAM,
                    RIVIAN_PIKEMAN, LYRIAN_ARBALEST, CURSED_KNIGHT),
            List.of(FOLTESTS_PRIDE, WAR_CHARIOT, VYSOGOTA_OF_CORVO, BOTCHLING, VERNON_ROCHE, JOHN_NATALIS,
                    REINFORCEMENTS, ARMORY, SCORCH));
    private static final Deck NILFGAARD = deck(IMPRISONMENT,
            List.of(EXPERIMENTAL_REMEDY, ROT_TOSSER, FIRE_SCORPION, MAGNE_DIVISION, VENENDAL_ELITE, MENAGERIE_KEEPER,
                    HUNTING_PACK, BUHURT, SLAVE_INFANTRY, PETRIS_PHILTER),
            List.of(HEFTY_HELGE, MENNO_COEHOORN, SERRIT, AUCKES, LETHO_KINGSLAYER, FERCART, NECROMANCY, DUDU));

    private UtilityDecks() {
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
