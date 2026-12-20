package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Two synthetic, vanilla-only demo decks for the console driver and the batch runner.
///
/// The cards are invented (ids `910000…` and `920000…`, outside the card database id range) so that
/// `:sim` does not depend on the generated card data of `:cards`. Both decks are legal under
/// the standard ruleset: 9 bronzes ×2 plus 7 golds, 25 units, 164 of 165 provisions.
public final class DemoDecks {

    private record Named(CardDef def, String name) {
    }

    private record Spec(String name, int power, int provision) {
    }

    private static final List<Spec> NORTHERN_BRONZES = List.of(
            new Spec("Militia Recruit", 2, 4), new Spec("Pikeman", 3, 4), new Spec("Crossbowman", 4, 5),
            new Spec("Shieldbearer", 4, 5), new Spec("Sergeant", 5, 6), new Spec("Ballista Crew", 5, 6),
            new Spec("Knight Errant", 6, 7), new Spec("Siege Engineer", 6, 7), new Spec("Halberdier", 7, 8));
    private static final List<Spec> NORTHERN_GOLDS = List.of(
            new Spec("Field Marshal", 10, 10), new Spec("Battle Mage", 9, 9), new Spec("Royal Champion", 11, 10),
            new Spec("Court Archer", 8, 8), new Spec("Witch Hunter", 9, 8), new Spec("Spymaster", 7, 7),
            new Spec("Engineer Captain", 8, 8));
    private static final List<Spec> NILFGAARD_BRONZES = List.of(
            new Spec("Conscript", 2, 4), new Spec("Spearman", 3, 4), new Spec("Imperial Archer", 4, 5),
            new Spec("Garrison Guard", 4, 5), new Spec("Cavalry Rider", 5, 6), new Spec("Mangonel Crew", 5, 6),
            new Spec("Officer", 6, 7), new Spec("Sapper", 6, 7), new Spec("Elite Guardsman", 7, 8));
    private static final List<Spec> NILFGAARD_GOLDS = List.of(
            new Spec("Imperial General", 10, 10), new Spec("Court Mage", 9, 9), new Spec("Black Knight", 11, 10),
            new Spec("Ambassador", 8, 8), new Spec("Inquisitor", 9, 8), new Spec("Infiltrator", 7, 7),
            new Spec("Alchemist", 8, 8));

    private static final Map<Integer, Named> CARDS = new LinkedHashMap<>();
    private static final Named STRATAGEM = register(new Named(
            def(910001, Faction.NEUTRAL, CardType.STRATAGEM, CardColor.GOLD, 0, 0), "Tactical Advantage"));
    private static final Deck NORTHERN_REALMS = build(Faction.NORTHERN_REALMS, 910000, "Commander of the North",
            NORTHERN_BRONZES, NORTHERN_GOLDS);
    private static final Deck NILFGAARD = build(Faction.NILFGAARD, 920000, "Imperial Commander",
            NILFGAARD_BRONZES, NILFGAARD_GOLDS);

    private DemoDecks() {
    }

    /// Northern Realms demo deck (the human's deck in the console).
    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    /// Nilfgaard demo deck (the opponent's deck in the console).
    public static Deck nilfgaard() {
        return NILFGAARD;
    }

    /// Catalog of every demo card, for replays.
    public static CardCatalog catalog() {
        return CardCatalog.of(CARDS.values().stream().map(Named::def).toList());
    }

    /// English display name of a demo card, or `#<id>` for unknown ids.
    public static String name(int cardId) {
        var named = CARDS.get(cardId);
        return named == null ? "#" + cardId : named.name();
    }

    private static Deck build(Faction faction, int idBase, String leaderName, List<Spec> bronzes, List<Spec> golds) {
        var leader = register(new Named(def(idBase, faction, CardType.LEADER_ABILITY, CardColor.LEADER, 0, 15),
                leaderName)).def();
        var cards = new ArrayList<CardDef>();
        int id = idBase + 100;
        for (var spec : bronzes) {
            var card = register(new Named(def(id++, faction, CardType.UNIT, CardColor.BRONZE, spec.power(),
                    spec.provision()), spec.name())).def();
            cards.add(card);
            cards.add(card);
        }
        for (var spec : golds) {
            cards.add(register(new Named(def(id++, faction, CardType.UNIT, CardColor.GOLD, spec.power(),
                    spec.provision()), spec.name())).def());
        }
        return new Deck(leader, STRATAGEM.def(), cards);
    }

    private static Named register(Named named) {
        CARDS.put(named.def().id(), named);
        return named;
    }

    private static CardDef def(int id, Faction faction, CardType type, CardColor color, int power, int provision) {
        var rarity = color == CardColor.BRONZE ? Rarity.COMMON : Rarity.LEGENDARY;
        return new CardDef(id, faction, type, color, rarity, power, 0, provision,
                List.of(), Set.of(), id, false, true);
    }
}
