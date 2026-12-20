package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Statuses;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Nilfgaard cards of the Uroboros set (ADR 0030; Henry var Attre: ADR 0034).
public final class NilfgaardUroborosCards {

    public static final int ABDUCTION = 203210;
    public static final int SANDOR_DE_BACCALA = 203211;
    public static final int CONTAMINATOR = 203212;
    public static final int BACCALA = 203239;
    public static final int ADMIRAL_ROMPALLY = 203240;
    public static final int THE_CATRIONA = 203241;
    public static final int BATTLE_STATIONS = 203242;
    public static final int IMPERIAL_MARINE = 203244;
    public static final int ROSA_AND_EDNA_VAR_ATTRE = 203276;
    public static final int HENRY_VAR_ATTRE = 203275;
    public static final int TOXICOLOGIST = 203213;
    public static final int IMPERIAL_FLEET = 203243;

    private static final int ABDUCTION_LIMIT = 10;
    private static final int HENRY_OWN = 80;
    private static final int HENRY_THEIRS = 81;
    private static final int CONTAMINATOR_LIMIT = 3;
    private static final int BACCALA_BOOST = 2;
    /// Rompally's statuses, in the order he gives them.
    private static final List<Status> ROMPALLY_STATUSES = List.of(Status.LOCK, Status.POISON, Status.SPYING);
    private static final int BATTLE_STATIONS_PLAYS = 2;
    private static final String TOKEN = "Token";
    private static final String ARISTOCRAT = "Aristocrat";

    private NilfgaardUroborosCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Echo. Play a unit that isn't from your opponent's starting deck from their deck with a provision
                // cost of 10 or less. Boost it by 1 for each provision below the limit.
                card(ABDUCTION, Abilities.echo(CardScript.builder())
                        .deployTarget(ctx -> Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.DECK)).boxed()
                                        .filter(id -> Targets.unit(ctx.state(), id) && !ctx.state().fromStartingDeck(id)
                                                && cost(ctx.state(), id) <= ABDUCTION_LIMIT).toList(),
                                (ctx, unit) -> {
                                    ctx.boost(unit, ABDUCTION_LIMIT - cost(ctx.state(), unit));
                                    ctx.playFromDeck(unit);
                                })),
                // Deploy: Shuffle a card from your deck into your opponent's deck. Order: Spawn a Drone at the bottom
                // of your opponent's deck and set its power to the difference between the number of cards in the
                // players' decks. Whenever a card enters or leaves your opponent's deck, boost self by 1.
                card(SANDOR_DE_BACCALA, CardScript.builder()
                        .deployTarget(EffectContext::deck,
                                (ctx, card) -> ctx.moveToDeck(card, ctx.enemy(), DeckPosition.RANDOM))
                        .order(OrderSpec.once(), ctx -> {
                            int drone = ctx.state().instanceCount();
                            ctx.createInDeck(MonstersTokenCards.DRONE, ctx.enemy(), DeckPosition.BOTTOM);
                            ctx.then(2, drone);
                        })
                        .step(2, ctx -> ctx.setPower(ctx.memo(), Math.abs(ctx.state().zoneSize(ctx.side(), Zone.DECK)
                                - ctx.state().zoneSize(ctx.enemy(), Zone.DECK))))
                        .whenever(Reaction.DECK_CHANGED, (ctx, owner, _, _) -> {
                            if (owner == ctx.enemy()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Banish an enemy unit with 3 or less power, then, if it wasn't a Token, Spawn its base copy
                // at the bottom of your opponent's deck.
                card(CONTAMINATOR, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= CONTAMINATOR_LIMIT),
                                (ctx, unit) -> {
                                    ctx.banish(unit);
                                    if (!ctx.state().hasCategory(unit, TOKEN)) {
                                        ctx.createInDeck(ctx.state().def(unit).id(), ctx.enemy(), DeckPosition.BOTTOM);
                                    }
                                })),
                // Resilience. Deploy: Spawn Imperial Fleet to the left of self and Imperial Marine to the right of
                // self. Order: Boost 2 allied units by 2 and swap their positions.
                card(BACCALA, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> {
                            int index = ctx.state().indexOf(ctx.self());
                            var row = ctx.row().orElseThrow();
                            ctx.spawnAt(IMPERIAL_FLEET, ctx.side(), row, index);
                            ctx.spawnAt(IMPERIAL_MARINE, ctx.side(), row, index + 2);
                        })
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, first) -> ctx.choose(2, first))
                        .choice(2, ctx -> ctx.otherAllyUnits().stream().filter(id -> id != ctx.memo()).toList(),
                                (ctx, second) -> {
                                    ctx.boost(ctx.memo(), BACCALA_BOOST);
                                    ctx.boost(second, BACCALA_BOOST);
                                    ctx.swap(ctx.memo(), second);
                                })),
                // Zeal. Order: Choose 3 enemy units, then give them Lock, Poison and Spying, in that order. At the end
                // of your turn, boost self by the highest number of statuses on an enemy unit. (The counter numbers
                // the picks.)
                card(ADMIRAL_ROMPALLY, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            ctx.addCounter(ctx.self(), -ctx.counter());
                            ctx.chooseUpTo(1, ROMPALLY_STATUSES.size());
                        })
                        .choice(1, Targets::enemyUnit, (ctx, unit) -> {
                            ctx.give(unit, ROMPALLY_STATUSES.get(ctx.counter() % ROMPALLY_STATUSES.size()));
                            ctx.addCounter(ctx.self(), 1);
                        })
                        .turnEnd(ctx -> ctx.boost(ctx.self(), ctx.enemyUnits().stream()
                                .mapToInt(id -> statuses(ctx.state(), id)).max().orElse(0)))),
                // Flanking. Order: Poison a non-Poisoned unit with at least 1 status. At the end of your turn, gain a
                // Charge. Charge: 1
                card(THE_CATRIONA, CardScript.builder()
                        .flanking()
                        .orderTarget(OrderSpec.charges(1),
                                Targets.where(Targets::anyUnit, (s, id) -> !s.hasStatus(id, Status.POISON) && statuses(s, id) > 0),
                                (ctx, unit) -> ctx.poison(unit))
                        .turnEnd(ctx -> ctx.gainCharges(ctx.self(), 1))),
                // Play up to 2 bronze cards from your hand, then draw as many cards. (The memo counts the plays.)
                card(BATTLE_STATIONS, CardScript.builder()
                        .deploy(ctx -> ctx.then(1, 0))
                        .step(1, ctx -> {
                            if (ctx.memo() < BATTLE_STATIONS_PLAYS && !bronzeInHand(ctx).isEmpty()) {
                                ctx.choose(2, ctx.memo());
                            } else {
                                for (int i = 0; i < ctx.memo(); i++) {
                                    ctx.draw(ctx.side());
                                }
                            }
                        })
                        .choice(2, NilfgaardUroborosCards::bronzeInHand, (ctx, card) -> {
                            ctx.playFromHand(card);
                            ctx.then(1, ctx.memo() + 1);
                        })),
                // Flanking. Zeal. Order: Choose a card from your deck. At the end of your turn, move it up by one
                // position in your deck. If it's on the top, boost self by 1 instead. (The counter keeps the card's
                // instance id + 1.)
                card(IMPERIAL_MARINE, CardScript.builder()
                        .flanking()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), EffectContext::deck,
                                (ctx, card) -> ctx.addCounter(ctx.self(), card + 1 - ctx.counter()))
                        .turnEnd(ctx -> {
                            int card = ctx.counter() - 1;
                            var state = ctx.state();
                            if (card < 0 || state.zoneOf(card) != Zone.DECK || state.owner(card) != ctx.side()) {
                                return;
                            }
                            if (state.indexOf(card) == state.zoneSize(ctx.side(), Zone.DECK) - 1) {
                                ctx.boost(ctx.self(), 1);
                            } else {
                                ctx.moveInDeck(card, 1);
                            }
                        })),
                // Deploy: Create a bronze unit from your opponent's faction, then Spawn it on the opposite row and give
                // it Spying. Order: Damage an enemy unit by 0. Increase this value by 1 for each unique Aristocrat in
                // your starting deck. Deathblow: Spawn and play a Doomed base copy of the destroyed unit.
                card(ROSA_AND_EDNA_VAR_ATTRE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.opponentFaction(Sources.bronze().and(Sources.unit())),
                                (ctx, cardId) -> ctx.spawnAt(cardId, ctx.enemy(), ctx.row().orElseThrow(), -1, -1, Status.SPYING))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, unit) -> ctx.damage(unit, aristocrats(ctx)))
                        .deathblow((ctx, kill) -> ctx.createAndPlay(ctx.state().def(kill.victim()).id(), -1, Status.DOOMED))),
                // Deploy: Infuse an enemy unit with "Whenever a card enters or leaves your deck, damage self by
                // 1", then, if it wasn't a Token, Spawn its base copy at the bottom of your opponent's deck.
                card(TOXICOLOGIST, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            ctx.infuse(target, Infusions.TOXIN);
                            if (!ctx.state().hasCategory(target, "Token")) {
                                ctx.createInDeck(ctx.state().def(target).id(), ctx.enemy(), DeckPosition.BOTTOM);
                            }
                        })),
                // Zeal. Order: Infuse an enemy unit with "At the end of your turn, damage self for each active
                // Flanking unit on the opposite row". Charge: 1
                card(IMPERIAL_FLEET, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(1), Targets::enemyUnit,
                                (ctx, target) -> ctx.infuse(target, Infusions.BLOCKADE))));
    }

    private static int cost(GameView state, int card) {
        return state.def(card).provision();
    }

    /// The statuses a unit carries ([Statuses#count]).
    private static int statuses(GameView state, int unit) {
        return Statuses.count(state, unit);
    }

    private static List<Integer> bronzeInHand(EffectContext ctx) {
        return Targets.hand(ctx, Targets::bronze);
    }

    /// Unique Aristocrats (by card id) in the controller's starting deck.
    private static int aristocrats(EffectContext ctx) {
        var ids = new HashSet<Integer>();
        ctx.startingDeck(ctx.side()).stream().filter(id -> ctx.state().def(id).categories().contains(ARISTOCRAT))
                .forEach(id -> ids.add(ctx.state().def(id).id()));
        return ids.size();
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: If your opponent has not passed and their hand is not full, Create a legendary unit from your
                // faction that was not in your starting deck, add it to your opponent's hand, move the rest to the
                // bottom of your opponent's deck, then Create a legendary unit from your opponent's faction that was
                // not in their starting deck, add it to your hand, put the rest on the bottom of your deck.
                card(HENRY_VAR_ATTRE, CardScript.builder()
                        .deploy(ctx -> {
                            var state = ctx.state();
                            if (!state.hasPassed(ctx.enemy())
                                    && state.zoneSize(ctx.enemy(), Zone.HAND) < state.rules().handLimit()) {
                                ctx.create(HENRY_OWN);
                            }
                        })
                        .creation(HENRY_OWN, (ctx, catalog) -> newLegendaries(ctx, catalog, ctx.side()), (ctx, cardId) -> {
                            ctx.createInHand(cardId, ctx.enemy());
                            ctx.offers().stream().filter(id -> id != cardId)
                                    .forEach(id -> ctx.createInDeck(id, ctx.enemy(), DeckPosition.BOTTOM));
                            ctx.create(HENRY_THEIRS);
                        })
                        .creation(HENRY_THEIRS, (ctx, catalog) -> newLegendaries(ctx, catalog, ctx.enemy()), (ctx, cardId) -> {
                            ctx.createInHand(cardId);
                            ctx.offers().stream().filter(id -> id != cardId)
                                    .forEach(id -> ctx.createInDeck(id, ctx.side(), DeckPosition.BOTTOM));
                        })));
    }

    /// Legendary units of `player`'s faction whose ids weren't in their starting deck.
    private static List<CardDef> newLegendaries(EffectContext ctx, CardCatalog catalog, int player) {
        var faction = ctx.state().leader(player).faction();
        return catalog.creatable().stream()
                .filter(Sources.unit().and(Sources.legendary()).and(Sources.faction(faction)))
                .filter(def -> ctx.startingDeck(player).stream().noneMatch(id -> ctx.state().def(id).id() == def.id()))
                .toList();
    }
}
