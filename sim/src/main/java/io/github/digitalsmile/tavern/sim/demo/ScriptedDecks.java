package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.*;

/// Two legal decks made of scripted cards (card values from the dump, ADR 0017) for the console and
/// the fuzzing batch (AI-vs-AI matches checked for invariant violations), with scripted leaders
/// (Shieldwall, Imprisonment) and Tactical Advantage as the stratagem.
///
/// They favour "Whenever …" reactions, plays from the deck, Summon, Disloyal and leader orders so
/// that the fuzzing batch exercises those rules. Northern Realms: 21 units, 4 specials,
/// 140 provisions. Nilfgaard (with Neutrals): 21 units, 4 specials, 143 provisions.
public final class ScriptedDecks {

    private static final ScriptRegistry REGISTRY = ScriptRegistry.standard();

    private static final Deck NORTHERN_REALMS = deck(SHIELDWALL, TACTICAL_ADVANTAGE,
            List.of(BALLISTA, KAEDWENI_SERGEANT, TRIDAM_INFANTRY, LYRIAN_CAVALRY, KAEDWENI_KNIGHT, DUN_BANNER, ONAGER,
                    BLUE_STRIPES_COMMANDO),
            List.of(UNDYING_THIRST, GOLDEN_FROTH, FALIBOR, IMMORTALS, ILDIKO, KNIGHTHOOD, SARAH, ROYAL_DECREE,
                    SILE_DE_TANSARVILLE));
    private static final Deck NILFGAARD = deck(IMPRISONMENT, TACTICAL_ADVANTAGE,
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

    /// The card pool of the dump (every card the game knows), plus the demo cards for old replays.
    /// Create effects offer the pool's collectible, implemented units and specials.
    ///
    /// @throws io.github.digitalsmile.tavern.cards.data.MissingCardDataException if there is no dump
    public static CardCatalog catalog() {
        var pool = CardData.standard().pool();
        var demo = DemoDecks.catalog();
        return new CardCatalog() {
            @Override
            public Optional<CardDef> find(int id) {
                return pool.find(id).or(() -> demo.find(id));
            }

            @Override
            public List<CardDef> creatable() {
                return pool.creatable();
            }
        };
    }

    /// English name of a card from the dump, else the demo name.
    public static String name(int cardId) {
        var data = CardData.standard();
        return data.pool().find(cardId).isPresent() ? data.name(cardId) : DemoDecks.name(cardId);
    }

    /// A deck of the pool's cards.
    ///
    /// @param leader    leader ability
    /// @param stratagem stratagem
    /// @param pairs     cards taken twice
    /// @param singles   cards taken once
    static Deck deck(int leader, int stratagem, List<Integer> pairs, List<Integer> singles) {
        var ids = new ArrayList<Integer>();
        for (int id : pairs) {
            ids.add(id);
            ids.add(id);
        }
        ids.addAll(singles);
        return new DeckList(leader, stratagem, ids).resolve(catalog());
    }
}
