package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.script.Creation;
import io.github.digitalsmile.tavern.rules.script.EffectContext;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/// Where `Create` effects draw their offers from, named after the card text ("a bronze card from
/// your opponent's faction", "a unit from your opponent's starting deck").
public final class Sources {

    private Sources() {
    }

    /// Any creatable card of the match's catalog (collectible units and specials) matching `filter`.
    public static Creation.Candidates catalog(Predicate<CardDef> filter) {
        return (_, catalog) -> catalog.creatable().stream().filter(filter).toList();
    }

    /// Exactly these cards ("Spawn and play a Griffin Witcher Adept, Griffin Witcher, …").
    public static Creation.Candidates cards(int... cardIds) {
        return (ctx, catalog) -> Arrays.stream(cardIds).mapToObj(catalog::require).toList();
    }

    /// Creatable cards of the opponent's faction matching `filter`.
    public static Creation.Candidates opponentFaction(Predicate<CardDef> filter) {
        return (ctx, catalog) -> catalog.creatable().stream()
                .filter(faction(opponentFaction(ctx)).and(filter)).toList();
    }

    /// Cards of a starting deck matching `filter`, by definition. `opponent` picks whose deck.
    public static Creation.Candidates startingDeck(boolean opponent, Predicate<CardDef> filter) {
        return (ctx, _) -> defs(ctx, opponent ? ctx.enemy() : ctx.side(), filter);
    }

    /// Cards of both starting decks matching `filter`.
    public static Creation.Candidates bothStartingDecks(Predicate<CardDef> filter) {
        return (ctx, _) -> {
            var own = defs(ctx, ctx.side(), filter);
            var theirs = defs(ctx, ctx.enemy(), filter);
            return Stream.concat(own.stream(), theirs.stream()).toList();
        };
    }

    /// The faction of the opponent's leader.
    public static Faction opponentFaction(EffectContext ctx) {
        return ctx.state().leader(ctx.enemy()).faction();
    }

    public static Predicate<CardDef> bronze() {
        return def -> def.color() == CardColor.BRONZE;
    }

    public static Predicate<CardDef> gold() {
        return def -> def.color() == CardColor.GOLD;
    }

    /// "a legendary card": [Rarity#LEGENDARY].
    public static Predicate<CardDef> legendary() {
        return def -> def.rarity() == Rarity.LEGENDARY;
    }

    public static Predicate<CardDef> unit() {
        return def -> def.type() == CardType.UNIT;
    }

    public static Predicate<CardDef> special() {
        return def -> def.type() == CardType.SPECIAL;
    }

    public static Predicate<CardDef> faction(Faction faction) {
        return def -> def.faction() == faction;
    }

    public static Predicate<CardDef> category(String category) {
        return def -> def.categories().contains(category);
    }

    public static Predicate<CardDef> keyword(String keyword) {
        return def -> def.keywords().contains(keyword);
    }

    private static List<CardDef> defs(EffectContext ctx, int player, Predicate<CardDef> filter) {
        return ctx.startingDeck(player).stream().map(id -> ctx.state().def(id)).filter(filter).toList();
    }
}
