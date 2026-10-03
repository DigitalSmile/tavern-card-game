package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.*;

/// Two legal decks made of scripted cards (reference stats, no dump needed) for the console and
/// the fuzzing batch (M2 exit criterion: 10,000 AI-vs-AI matches without invariant violations),
/// with scripted leaders (Shieldwall, Imprisonment) and Tactical Advantage as the stratagem.
///
/// They favour "Whenever …" reactions, plays from the deck, Summon, Disloyal and leader orders so
/// that the fuzzing batch exercises those rules. Northern Realms: 21 units, 4 specials,
/// 140 provisions. Nilfgaard (with Neutrals): 21 units, 4 specials, 143 provisions.
public final class ScriptedDecks {

    private static final ScriptRegistry REGISTRY = ScriptRegistry.standard();

    private static final Deck NORTHERN_REALMS = deck(SHIELDWALL,
            List.of(BALLISTA, KAEDWENI_SERGEANT, TRIDAM_INFANTRY, LYRIAN_CAVALRY, KAEDWENI_KNIGHT, DUN_BANNER, ONAGER,
                    BLUE_STRIPES_COMMANDO),
            List.of(UNDYING_THIRST, GOLDEN_FROTH, FALIBOR, IMMORTALS, ILDIKO, KNIGHTHOOD, SARAH, ROYAL_DECREE,
                    SILE_DE_TANSARVILLE));
    private static final Deck NILFGAARD = deck(IMPRISONMENT,
            List.of(NILFGAARDIAN_KNIGHT, STANDARD_BEARER, ALBA_ARMORED_CAVALRY, IMPERA_BRIGADE, EMISSARY, THIRSTY_DAME,
                    SEDITIOUS_ARISTOCRATS, RECRUIT),
            List.of(DIMERITIUM_SHACKLES, PEASANT_MILITIA, CAHIR_DYFFRYN, VINCENT_VAN_MOORLEHEM, VANHEMAR, MARCHING_ORDERS,
                    ALZURS_DOUBLE_CROSS, GAUNTER_ODIMM, MERIGOLDS_HAILSTORM));

    private ScriptedDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }

    public static ScriptRegistry registry() {
        return REGISTRY;
    }

    /// Every scripted card, leaders and stratagems included (plus the demo cards for old replays).
    /// Create effects offer the scripted cards only.
    public static CardCatalog catalog() {
        var scripted = REGISTRY.referenceCatalog();
        var demo = DemoDecks.catalog();
        return new CardCatalog() {
            @Override
            public Optional<CardDef> find(int id) {
                return scripted.find(id).or(() -> demo.find(id));
            }

            @Override
            public List<CardDef> creatable() {
                return scripted.creatable();
            }
        };
    }

    /// English label of a scripted card, else the demo name.
    public static String name(int cardId) {
        return REGISTRY.label(cardId).orElseGet(() -> DemoDecks.name(cardId));
    }

    /// @param leader  scripted leader ability
    /// @param pairs   cards taken twice
    /// @param singles cards taken once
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
