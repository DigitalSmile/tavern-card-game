package io.github.digitalsmile.tavern.rules.fixture;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/// Synthetic card definitions for rules tests (no dependency on `:cards`).
public final class TestCards {

    /// Northern Realms leader with a provision bonus of 15.
    public static final CardDef LEADER = leader(100, Faction.NORTHERN_REALMS, 15);
    /// Neutral stratagem costing nothing.
    public static final CardDef STRATAGEM = card(101, Faction.NEUTRAL, CardType.STRATAGEM, CardColor.GOLD, 0, 0);
    /// Nilfgaard leader for the second standard deck.
    public static final CardDef LEADER_NG = leader(200, Faction.NILFGAARD, 15);

    private TestCards() {
    }

    /// Bronze Northern Realms unit with provision 4.
    public static CardDef unit(int id, int power) {
        return card(id, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, power, 4);
    }

    public static CardDef unit(int id, int power, Faction faction, CardColor color, int provision) {
        return card(id, faction, CardType.UNIT, color, power, provision);
    }

    public static CardDef special(int id) {
        return card(id, Faction.NORTHERN_REALMS, CardType.SPECIAL, CardColor.BRONZE, 0, 5);
    }

    public static CardDef artifact(int id) {
        return card(id, Faction.NORTHERN_REALMS, CardType.ARTIFACT, CardColor.BRONZE, 0, 5);
    }

    public static CardDef leader(int id, Faction faction, int bonus) {
        return card(id, faction, CardType.LEADER_ABILITY, CardColor.LEADER, 0, bonus);
    }

    public static CardDef card(int id, Faction faction, CardType type, CardColor color, int power, int provision) {
        var rarity = color == CardColor.BRONZE ? Rarity.COMMON : Rarity.LEGENDARY;
        return new CardDef(id, faction, type, color, rarity, power, 0, provision,
                List.of(), Set.of(), id, false, true);
    }

    /// `card` with `implemented` set to `value`.
    public static CardDef withImplemented(CardDef card, boolean value) {
        return new CardDef(card.id(), card.faction(), card.type(), card.color(), card.rarity(), card.power(),
                card.armor(), card.provision(), card.categories(), card.keywords(), card.artId(), card.premium(), value);
    }

    /// The highest id a synthetic card has: real card ids have six digits.
    public static final int MAX_SYNTHETIC_ID = 9_999;

    /// A leader of `faction` with a provision bonus of 15: [#LEADER] and [#LEADER_NG] for theirs.
    public static CardDef leaderOf(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS -> LEADER;
            case NILFGAARD -> LEADER_NG;
            default -> leader(300 + faction.ordinal(), faction, 15);
        };
    }

    /// `def` belonging to `faction` instead.
    public static CardDef inFaction(CardDef def, Faction faction) {
        return new CardDef(def.id(), faction, def.type(), def.color(), def.rarity(), def.power(), def.armor(),
                def.provision(), def.categories(), def.keywords(), def.artId(), def.premium(), def.implemented());
    }

    /// Deck with [#LEADER] and [#STRATAGEM].
    public static Deck deck(List<CardDef> cards) {
        return new Deck(LEADER, STRATAGEM, cards);
    }

    /// Deck of `count` bronze units with ids `firstId…` and powers cycling 1..8.
    public static Deck units(int firstId, int count) {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < count; i++) {
            cards.add(unit(firstId + i, 1 + i % 8));
        }
        return deck(cards);
    }

    /// A legal 25-card vanilla deck: 9 bronzes ×2 and 7 golds, exactly 165 provisions (150 + 15).
    public static Deck standardDeck(Faction faction, CardDef leader, int idBase) {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 9; i++) {
            var bronze = unit(idBase + i, 2 + i % 5, faction, CardColor.BRONZE, 4 + i % 4);
            cards.add(bronze);
            cards.add(bronze);
        }
        for (int i = 0; i < 7; i++) {
            cards.add(unit(idBase + 20 + i, 7 + i % 4, faction, CardColor.GOLD, 9 + i % 3));
        }
        return new Deck(leader, STRATAGEM, cards);
    }

    /// Standard deck of player 0 (Northern Realms, ids 1000…).
    public static Deck standardDeck0() {
        return standardDeck(Faction.NORTHERN_REALMS, LEADER, 1000);
    }

    /// Standard deck of player 1 (Nilfgaard, ids 2000…).
    public static Deck standardDeck1() {
        return standardDeck(Faction.NILFGAARD, LEADER_NG, 2000);
    }

    /// Catalog with every card of both standard decks.
    public static CardCatalog standardCatalog() {
        var all = new ArrayList<CardDef>();
        for (var deck : List.of(standardDeck0(), standardDeck1())) {
            all.add(deck.leader());
            all.add(deck.stratagem());
            all.addAll(deck.cards());
        }
        return CardCatalog.of(all);
    }
}
