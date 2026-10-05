package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.ROCK_BARRAGE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.IMPENETRABLE_FOG;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.TORRENTIAL_RAIN;

/// Neutral cards of M2 slice 11 (ADR 0021): the base set's Neutral golds (Witchers, Vampires,
/// Mages, Dragons, Constructs), its Neutral specials and artifacts, and Scepter of Storms, which
/// Vaedermakar names; Summoning Circle and Ale of the Ancestors since slice 22 (ADR 0034).
public final class NeutralBaseSetCards {

    public static final int CIRI = 112101;
    public static final int GERALT_IGNI = 112102;
    public static final int REGIS = 112104;
    public static final int REGIS_HIGHER_VAMPIRE = 112105;
    public static final int TRISS_MERIGOLD = 112106;
    public static final int VILLENTRETENMERTH = 112107;
    public static final int MYRGTABRAKKE = 112205;
    public static final int OCVIST = 112206;
    public static final int OPERATOR = 112208;
    public static final int ROACH = 112210;
    public static final int IRIS_VON_EVEREC = 112215;
    public static final int VAEDERMAKAR = 113208;
    public static final int TRISS_BUTTERFLIES = 122107;
    public static final int COLOSSAL_IFRIT = 132210;
    public static final int PRIMORDIAL_DAO = 132213;
    public static final int ENRAGED_IFRIT = 132404;
    public static final int FRENZIED_DAO = 132405;
    public static final int IRIS_COMPANIONS = 200083;
    public static final int STREGOBOR = 200091;
    public static final int ESKEL_PATHFINDER = 200236;
    public static final int SAESENTHESSIS_BLAZE = 201613;
    public static final int YENNEFER_DIVINATION = 201780;
    public static final int IHUARRAQUAX = 201817;
    public static final int ANGOULEME = 202149;
    public static final int DECOY = 113201;
    public static final int COMMANDERS_HORN = 113207;
    public static final int BEKKERS_DARK_MIRROR = 113315;
    public static final int WYVERN_SCALE_SHIELD = 133301;
    public static final int DOPPLER = 201631;
    public static final int SIHIL = 201632;
    public static final int MASTERFUL_SIHIL = 203203;
    public static final int BLACK_BLOOD = 201697;
    public static final int SCEPTER_OF_STORMS = 202220;
    public static final int SUNSET_WANDERERS = 202953;
    public static final int SUMMONING_CIRCLE = 200022;
    public static final int ALE_OF_THE_ANCESTORS = 200532;

    private static final String DRAGON = "Dragon";
    private static final int CIRCLE_CHOICE = 80;
    private static final int CIRCLE_SUMMON = 81;
    private static final int ALE_CHOICE = 82;
    private static final int ALE_COOLDOWN = 2;
    private static final int ALE_BOOST = 3;
    private static final String CONSTRUCT = "Construct";
    private static final int IGNI_TOTAL = 40;
    private static final int IGNI_INITIATIVE_TOTAL = 25;
    private static final int ENRAGED_DAMAGE = 5;
    private static final int SCEPTER_DURATION = 3;
    private static final int MASTERFUL_DAMAGE = 3;
    private static final int ANGOULEME_BOOST = 6;
    /// Regis's memo: the row code above the number of units the row had.
    private static final int COUNT_BITS = 8;
    private static final int COUNT_MASK = (1 << COUNT_BITS) - 1;

    private NeutralBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return Stream.of(witchersAndVampires(), mages(), dragons(), constructs(), others(), specials(), wanderers())
                .flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> witchersAndVampires() {
        return List.of(
                // Deploy: Damage 3 enemy units by 1. When you lose a round, move self back to your hand. (From
                // the graveyard, at the start of the next round.)
                card(CIRI, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 3))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .roundStart(ctx -> {
                            if (ctx.zone() == Zone.GRAVEYARD && Conditions.lostLastRound(ctx)) {
                                ctx.returnToHand(ctx.self());
                            }
                        })),
                // Deploy: Destroy the highest-power unit(s) on an enemy row with a total of 40 or more power.
                // Initiative: … with a total of 25 or more power instead.
                card(GERALT_IGNI, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> {
                            int total = Conditions.initiative(ctx) ? IGNI_INITIATIVE_TOTAL : IGNI_TOTAL;
                            return ctx.rows(ctx.enemy()).stream().filter(code -> rowTotal(ctx, code) >= total).toList();
                        }, (ctx, code) -> Board.highestPower(ctx.state(), ctx.unitsOn(code)).forEach(ctx::destroy))),
                // Deploy: Damage all units on an enemy row by 1. Initiative: If any were destroyed, repeat this
                // ability. (Until a pass destroys none.)
                card(REGIS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, code) -> {
                            boolean initiative = Conditions.initiative(ctx);
                            regisPass(ctx, code, initiative);
                        })
                        .step(2, ctx -> {
                            int code = ctx.memo() >>> COUNT_BITS;
                            if (ctx.unitsOn(code).size() < (ctx.memo() & COUNT_MASK)) {
                                regisPass(ctx, code, true);
                            }
                        })),
                // Order (Melee): Drain an enemy unit by the amount of boost it has.
                card(REGIS_HIGHER_VAMPIRE, CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            int boost = Math.max(0, state.power(target) - state.def(target).power());
                            int dealt = state.hasStatus(target, Status.SHIELD) ? 0 : Math.min(boost, state.power(target));
                            ctx.damageIgnoringArmor(target, boost);
                            ctx.boost(ctx.self(), dealt);
                        })),
                // Deploy: Destroy an enemy unit with a primary category that is not in your starting deck.
                card(ESKEL_PATHFINDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> {
                            var own = new HashSet<String>();
                            ctx.startingDeck(ctx.side()).forEach(id -> own.addAll(ctx.state().def(id).categories()));
                            return ctx.enemyUnits().stream()
                                    .filter(id -> primaryCategory(ctx.state(), id).filter(c -> !own.contains(c)).isPresent())
                                    .toList();
                        }, (ctx, target) -> ctx.destroy(target))));
    }

    private static List<ScriptedCard> mages() {
        return List.of(
                // Deploy (Ranged): Reveal a random unit from your deck and damage an enemy unit by its power.
                card(TRISS_MERIGOLD, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.random(Targets.deckUnits(ctx)).ifPresent(unit -> {
                            ctx.reveal(unit);
                            ctx.choose(1, ctx.state().power(unit));
                        })))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))),
                // Deploy (Ranged): Reveal a random unit from your deck, then boost an allied unit by its power.
                card(YENNEFER_DIVINATION, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.random(Targets.deckUnits(ctx)).ifPresent(unit -> {
                            ctx.reveal(unit);
                            ctx.choose(1, ctx.state().power(unit));
                        })))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.memo()))),
                // Deploy (Ranged): Shuffle a card from your hand into your deck, then draw a unit of your choice
                // and boost it by 3.
                card(TRISS_BUTTERFLIES, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        }))
                        .choice(1, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, Targets::deckUnits, (ctx, unit) -> {
                            ctx.drawCard(unit);
                            ctx.boost(unit, 3);
                        })),
                // Timer 2 (Ranged): Each player draws a unit and sets its power to 1.
                card(STREGOBOR, CardScript.builder()
                        .timer(2, ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) != Zone.RANGED) {
                                return;
                            }
                            for (int player : new int[]{ctx.side(), ctx.enemy()}) {
                                if (ctx.state().zoneSize(player, Zone.HAND) < ctx.state().rules().handLimit()) {
                                    Targets.topOfDeck(ctx, player, Targets::unit).ifPresent(unit -> {
                                        ctx.drawCard(unit);
                                        ctx.setPower(unit, 1);
                                    });
                                }
                            }
                        })),
                // Deploy (Melee): Increase all row effect durations by 1. Deploy (Ranged): Decrease all row effect
                // durations by 1. If you control Scepter of Storms, increase or decrease the durations by 3
                // instead.
                card(VAEDERMAKAR, CardScript.builder()
                        .deploy(ctx -> {
                            int amount = Board.cards(ctx.state(), ctx.side()).stream()
                                    .anyMatch(id -> ctx.state().def(id).id() == SCEPTER_OF_STORMS) ? SCEPTER_DURATION : 1;
                            int delta = ctx.row().equals(Optional.of(Row.MELEE)) ? amount : -amount;
                            ctx.allRows().forEach(code -> ctx.changeRowEffect(code, delta));
                        })),
                // Deploy: Spawn a base copy of a bronze unit from your hand on this row and the opposite row.
                card(OPERATOR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> {
                                    int cardId = ctx.state().def(unit).id();
                                    var row = ctx.row().orElseThrow();
                                    ctx.spawn(cardId, ctx.side(), row);
                                    ctx.spawn(cardId, ctx.enemy(), row);
                                })));
    }

    private static List<ScriptedCard> dragons() {
        ReactionAbility blaze = (ctx, player, unit, _) -> {
            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side()
                    && ctx.state().def(unit).type() == CardType.UNIT) {
                ctx.boost(ctx.self(), 1);
            }
        };
        var saesenthessis = Abilities.lineage(CardScript.builder());
        for (var reaction : List.of(Reaction.UNIT_DESTROYED, Reaction.UNIT_BANISHED)) {
            saesenthessis.whenever(reaction, blaze).wheneverIn(Zone.HAND, reaction, blaze)
                    .wheneverIn(Zone.DECK, reaction, blaze);
        }
        return List.of(
                // Lineage. Timer 3: Destroy the highest-power unit(s) on the battlefield, excluding Dragons you
                // control.
                card(VILLENTRETENMERTH, Abilities.lineage(CardScript.builder())
                        .timer(3, ctx -> {
                            var candidates = ctx.allUnits().stream()
                                    .filter(id -> !(ctx.state().sideOf(id) == ctx.side()
                                            && ctx.state().hasCategory(id, DRAGON)))
                                    .toList();
                            Board.highestPower(ctx.state(), candidates).forEach(ctx::destroy);
                        })),
                // Lineage. Deploy: Draw a Dragon, then move a card from your hand to the bottom of your deck.
                // Order: Damage an enemy unit by 1. Charges: 0. At the start of the game, set the number of
                // Charges to match your Lineage. (The Lineage is kept in the counter; the charges come when it
                // enters the board.)
                card(MYRGTABRAKKE, CardScript.builder()
                        .gameStart(ctx -> {
                            int lineage = Abilities.lineage(ctx);
                            ctx.boost(ctx.self(), lineage);
                            ctx.addCounter(ctx.self(), lineage);
                        })
                        .deploy(ctx -> {
                            ctx.gainCharges(ctx.self(), ctx.counter());
                            Targets.topOfDeck(ctx, ctx.side(), Targets.category(DRAGON)).ifPresent(ctx::drawCard);
                            ctx.then(2);
                        })
                        .step(2, ctx -> ctx.choose(2))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.putOnBottom(card))
                        .order(OrderSpec.charges(0), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Lineage. Deploy: Spawn Cataclysm on the opposite row for 2 turns. Timer 3: Damage all enemy units
                // by 1.
                card(OCVIST, Abilities.lineage(CardScript.builder())
                        .deploy(ctx -> ctx.spawnRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code(),
                                RowEffect.CATACLYSM, 2))
                        .timer(3, ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))),
                // Lineage. While in hand, deck, or on the battlefield, whenever an enemy unit is destroyed or
                // Banished during your turn, boost self by 1.
                card(SAESENTHESSIS_BLAZE, saesenthessis));
    }

    private static List<ScriptedCard> constructs() {
        return List.of(
                // Zeal. Order: Damage 3 adjacent enemy units by [0]. Increase this value by 1 for each Construct
                // you played this game. Cooldown: 3
                card(COLOSSAL_IFRIT, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int damage = constructsPlayed(ctx);
                            var targets = new ArrayList<>(List.of(target));
                            targets.addAll(Board.adjacent(ctx.state(), target));
                            targets.forEach(id -> ctx.damage(id, damage));
                        })),
                // Shield. Deploy: Boost self by [0]. Increase this value by 1 for each Construct you played this
                // game.
                card(PRIMORDIAL_DAO, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.boost(ctx.self(), constructsPlayed(ctx)))),
                // Deploy: Damage an enemy unit by [5]. Increase this value by 1 for each Construct you played this
                // game.
                card(ENRAGED_IFRIT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, ENRAGED_DAMAGE + constructsPlayed(ctx)))),
                // Deploy: Play [1] Rock Barrage(s) from your deck. Increase this value by 1 for each Construct you
                // played this game. If no Rock Barrages are available, move an enemy unit to the other row
                // instead.
                card(FRENZIED_DAO, CardScript.builder()
                        .deploy(ctx -> {
                            var barrages = Targets.deck(ctx, (s, id) -> s.def(id).id() == ROCK_BARRAGE).reversed();
                            if (barrages.isEmpty()) {
                                ctx.choose(1);
                            } else {
                                barrages.stream().limit(1 + constructsPlayed(ctx)).forEach(ctx::playFromDeck);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.move(target,
                                ctx.state().zoneOf(target) == Zone.MELEE ? Row.RANGED : Row.MELEE))));
    }

    private static List<ScriptedCard> others() {
        ReactionAbility goldPlayed = (ctx, player, card, _) -> {
            if (player == ctx.side() && card != ctx.self() && ctx.state().def(card).color() == CardColor.GOLD) {
                ctx.summon(ctx.self(), Targets.randomRow(ctx));
            }
        };
        return List.of(
                // When you play a gold card, Summon self from your deck to a random allied row.
                card(ROACH, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, goldPlayed)
                        .wheneverIn(Zone.DECK, Reaction.SPECIAL_PLAYED, goldPlayed)
                        .wheneverIn(Zone.DECK, Reaction.ARTIFACT_PLAYED, goldPlayed)),
                // At the end of your turn, if this card is in your graveyard, boost all units in your deck by 1,
                // then Banish self.
                card(IRIS_VON_EVEREC, CardScript.builder()
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                Targets.deckUnits(ctx).forEach(id -> ctx.boost(id, 1));
                                ctx.banish(ctx.self());
                            }
                        })),
                // Deploy: Draw a card of your choice, then Discard a random card. If you have Iris in your hand,
                // choose which card to Discard instead.
                card(IRIS_COMPANIONS, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, EffectContext::deck, (ctx, card) -> ctx.drawCard(card))
                        .step(2, ctx -> {
                            if (Conditions.cardInHand(ctx, IRIS_VON_EVEREC)) {
                                ctx.choose(3);
                            } else {
                                ctx.random(ctx.hand()).ifPresent(ctx::discard);
                            }
                        })
                        .choice(3, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Deploy (Melee): Each player Summons the highest-provision cost unit from their deck to their
                // Melee row. Deploy (Ranged): Each player Summons the lowest-provision cost unit from their deck
                // to their Ranged row.
                card(IHUARRAQUAX, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            Comparator<Integer> byProvision = Comparator.comparingInt(id -> ctx.state().def(id).provision());
                            for (int player : new int[]{ctx.side(), ctx.enemy()}) {
                                var units = deckUnitsTopFirst(ctx.state(), player);
                                var pick = row == Row.MELEE ? units.stream().max(byProvision) : units.stream().min(byProvision);
                                pick.ifPresent(id -> ctx.summonFor(id, player, row));
                            }
                        })),
                // Deploy: Create and play an artifact from your opponent's starting deck. If your opponent has no
                // artifact in their starting deck, boost self by 6 instead.
                card(ANGOULEME, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.startingDeck(ctx.enemy()).stream()
                                    .anyMatch(id -> ctx.state().def(id).type() == CardType.ARTIFACT)) {
                                ctx.create(1);
                            } else {
                                ctx.boost(ctx.self(), ANGOULEME_BOOST);
                            }
                        })
                        .creation(1, Sources.startingDeck(true, def -> def.type() == CardType.ARTIFACT),
                                EffectContext::createAndPlay)),
                // Deploy (Melee): Choose a unit in your hand, then boost self by the number of units in your hand
                // with the same primary category. Deploy (Ranged): Boost self by 1 for each unique primary category
                // among units in your hand.
                card(DOPPLER, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.choose(1);
                            } else {
                                ctx.boost(ctx.self(), (int) handUnits(ctx).stream()
                                        .map(id -> primaryCategory(ctx.state(), id)).flatMap(Optional::stream)
                                        .distinct().count());
                            }
                        })
                        .choice(1, NeutralBaseSetCards::handUnits, (ctx, chosen) -> {
                            var category = primaryCategory(ctx.state(), chosen);
                            ctx.boost(ctx.self(), category.isEmpty() ? 0 : (int) handUnits(ctx).stream()
                                    .filter(id -> primaryCategory(ctx.state(), id).equals(category)).count());
                        })));
    }

    /// Sunset Wanderers came with the start placements of slice 14 (ADR 0024).
    private static List<ScriptedCard> wanderers() {
        return List.of(
                // This card starts in the leftmost position of your hand. At the start of your turn, while in hand,
                // move self one position to the right, then boost self by 1. At the end of your turn, if you
                // haven't passed and there are no cards to the right of this card, Summon self from your hand to a
                // random allied row, then draw a card. (It starts on top of the deck, so it is drawn first.)
                card(SUNSET_WANDERERS, CardScript.builder()
                        .startPlacement(ctx -> ctx.putOnTop(ctx.self()))
                        .wheneverIn(Zone.HAND, Reaction.TURN_STARTED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.moveInHand(ctx.self(), 1);
                                ctx.boost(ctx.self(), 1);
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            var hand = ctx.hand();
                            if (player == ctx.side() && !ctx.state().hasPassed(ctx.side())
                                    && hand.getLast() == ctx.self()) {
                                ctx.summonFrom(ctx.self(), Zone.HAND, Targets.randomRow(ctx), -1);
                                ctx.draw(ctx.side());
                            }
                        })));
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Shuffle an allied unit on the battlefield into your deck, then play the top unit from your deck.
                card(DECOY, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.shuffleIntoDeck(unit))
                        .step(2, ctx -> Targets.topOfDeck(ctx, ctx.side(), Targets::unit).ifPresent(ctx::playFromDeck))),
                // Boost 5 adjacent units by 2. Boost bronze units by an additional 1 for each gold unit adjacent to
                // them.
                card(COMMANDERS_HORN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, center) -> {
                            var state = ctx.state();
                            var row = Board.row(state, state.sideOf(center), state.zoneOf(center).row().orElseThrow());
                            int index = row.indexOf(center);
                            for (var id : row.subList(Math.max(0, index - 2), Math.min(row.size(), index + 3))) {
                                if (state.def(id).type() != CardType.UNIT) {
                                    continue;
                                }
                                int extra = !Targets.bronze(state, id) ? 0 : (int) Board.adjacent(state, id).stream()
                                        .filter(n -> state.def(n).type() == CardType.UNIT
                                                && state.def(n).color() == CardColor.GOLD).count();
                                ctx.boost(id, 2 + extra);
                            }
                        })),
                // Choose a unit. If it's boosted, damage it by double the amount boosted. If it's damaged, boost
                // it by double the amount damaged.
                card(BEKKERS_DARK_MIRROR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            int difference = ctx.state().power(target) - ctx.state().def(target).power();
                            if (difference > 0) {
                                ctx.damage(target, 2 * difference);
                            } else if (difference < 0) {
                                ctx.boost(target, -2 * difference);
                            }
                        })),
                // Boost an allied unit by 4 and give it a Shield. While in your graveyard, when you play a unit,
                // give it a Shield, then Banish self.
                card(WYVERN_SCALE_SHIELD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.SHIELD);
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side()) {
                                ctx.give(unit, Status.SHIELD);
                                ctx.banish(ctx.self());
                            }
                        })),
                // Damage an enemy unit by 1. Deathblow: Play a bronze card from your hand, then move Sihil back to
                // your hand. Initiative: Also increase the damage by 1 for the rest of the game. If the damage was
                // 3, transform into Masterful Sihil instead. (The increase is kept in the counter; Sihil returns
                // only after playing a bronze card.)
                card(SIHIL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1, 1 + ctx.counter()))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, ctx.memo());
                            if (Conditions.initiative(ctx)) {
                                if (ctx.memo() >= MASTERFUL_DAMAGE) {
                                    ctx.transform(ctx.self(), MASTERFUL_SIHIL);
                                } else {
                                    ctx.addCounter(ctx.self(), 1);
                                }
                            }
                        })
                        .deathblow((ctx, _) -> ctx.choose(2))
                        .choice(2, NeutralBaseSetCards::bronzeHandCards, NeutralBaseSetCards::playAndReturn)),
                // Damage an enemy unit by 3, then play a bronze card from your hand, then move Masterful Sihil back
                // to your hand. (It returns only after playing a bronze card, ADR 0021.)
                card(MASTERFUL_SIHIL, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, MASTERFUL_DAMAGE))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, NeutralBaseSetCards::bronzeHandCards, NeutralBaseSetCards::playAndReturn)),
                // The next time an enemy receives a boost, destroy that unit and self.
                card(BLACK_BLOOD, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.destroy(unit);
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Deploy: Spawn and play Biting Frost, Impenetrable Fog, or Torrential Rain. Order: Increase the
                // row effect duration on an enemy row by 1 turn.
                card(SCEPTER_OF_STORMS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(BITING_FROST, IMPENETRABLE_FOG, TORRENTIAL_RAIN),
                                EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.chooseRow(2))
                        .choice(2, ctx -> ctx.rows(ctx.enemy()).stream()
                                        .filter(code -> {
                                            var ref = RowRef.of(code);
                                            return ctx.state().rowEffect(ref.side(), ref.row()).isPresent();
                                        }).toList(),
                                (ctx, code) -> ctx.changeRowEffect(code, 1))));
    }

    /// One pass of Regis: 1 damage to every unit on the row; with Initiative, a continuation checks
    /// whether any was destroyed and repeats.
    private static void regisPass(EffectContext ctx, int code, boolean repeat) {
        var units = ctx.unitsOn(code);
        units.forEach(id -> ctx.damage(id, 1));
        if (repeat && !units.isEmpty()) {
            ctx.then(2, code << COUNT_BITS | Math.min(units.size(), COUNT_MASK));
        }
    }

    /// "Play a bronze card from your hand, then move this card back to your hand": the return
    /// follows the play, and without a bronze card to play there is no return (ADR 0021).
    private static void playAndReturn(EffectContext ctx, int card) {
        ctx.playFromHand(card);
        ctx.returnToHand(ctx.self());
    }

    private static int rowTotal(EffectContext ctx, int code) {
        var ref = RowRef.of(code);
        return ctx.state().rowScore(ref.side(), ref.row());
    }

    /// A card's primary category: the first of its definition, if it has any.
    private static Optional<String> primaryCategory(GameState state, int id) {
        var categories = state.def(id).categories();
        return categories.isEmpty() ? Optional.empty() : Optional.of(categories.getFirst());
    }

    private static List<Integer> handUnits(EffectContext ctx) {
        return Targets.hand(ctx, Targets::unit);
    }

    /// Units next to a board card (an artifact too: `Board.adjacent` only sees units' rows).
    private static int adjacentUnits(GameState state, int id) {
        var cards = state.cards(state.sideOf(id), state.zoneOf(id));
        int count = 0;
        for (int i = 0; i < cards.length; i++) {
            if (cards[i] == id) {
                count += (i > 0 && Targets.unit(state, cards[i - 1]) ? 1 : 0)
                        + (i + 1 < cards.length && Targets.unit(state, cards[i + 1]) ? 1 : 0);
            }
        }
        return count;
    }

    private static List<Integer> bronzeHandCards(EffectContext ctx) {
        return Targets.hand(ctx, Targets::bronze);
    }

    /// Units in `player`'s deck, top first (a tie of the highest or lowest goes to the topmost).
    private static List<Integer> deckUnitsTopFirst(GameState state, int player) {
        var cards = state.cards(player, Zone.DECK);
        var units = new ArrayList<Integer>();
        for (int i = cards.length - 1; i >= 0; i--) {
            if (Targets.unit(state, cards[i])) {
                units.add(cards[i]);
            }
        }
        return units;
    }

    /// Constructs the controller played this game, other than the card itself: their Construct units
    /// now on the board, in the graveyard or banished (as for Patience units, ADR 0018).
    private static int constructsPlayed(EffectContext ctx) {
        var state = ctx.state();
        int count = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            var zone = state.zoneOf(id);
            if (id != ctx.self() && state.owner(id) == ctx.side() && Targets.unit(state, id)
                    && state.def(id).categories().contains(CONSTRUCT)
                    && (zone.isRow() || zone == Zone.GRAVEYARD || zone == Zone.BANISHED)) {
                count++;
            }
        }
        return count;
    }

    /// Cards of M2 slice 22 (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Resilience. Deploy: Look at the units in your deck in order from top to bottom, then choose a unit
                // from your deck and set the Counter equal to that unit's provision cost. Before the end of your
                // turn, remove a Counter from self for each adjacent unit. When the Counter reaches 0, Summon the
                // chosen unit from your deck to this row and destroy self. (The Circle remembers the unit.)
                card(SUMMONING_CIRCLE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.choose(CIRCLE_CHOICE))
                        .choice(CIRCLE_CHOICE, ctx -> Targets.deckUnits(ctx).reversed(), (ctx, unit) -> {
                            ctx.remember(unit);
                            ctx.addCounter(ctx.self(), ctx.state().def(unit).provision() - ctx.counter());
                        })
                        .turnEnd(ctx -> {
                            if (ctx.state().remembered(ctx.self()).isEmpty()) {
                                return;
                            }
                            int adjacent = adjacentUnits(ctx.state(), ctx.self());
                            ctx.addCounter(ctx.self(), -adjacent);
                            ctx.then(CIRCLE_SUMMON);
                        })
                        .step(CIRCLE_SUMMON, ctx -> {
                            var chosen = ctx.state().remembered(ctx.self());
                            if (ctx.counter() > 0 || chosen.isEmpty() || !ctx.state().zoneOf(ctx.self()).isRow()) {
                                return;
                            }
                            int unit = chosen.getFirst();
                            if (ctx.state().zoneOf(unit) == Zone.DECK && ctx.state().sideOf(unit) == ctx.side()) {
                                ctx.summon(unit, Board.rowOf(ctx.state(), ctx.self()).orElseThrow());
                            }
                            ctx.destroy(ctx.self());
                        })),
                // Resilience. Zeal. Order: Boost a unit by 3 and Infuse it with "Whenever this unit is targeted by
                // Mahakam Ale or Golden Froth, boost self by 2". Cooldown: 2
                card(ALE_OF_THE_ANCESTORS, CardScript.builder()
                        .statuses(Status.RESILIENCE, Status.ZEAL)
                        .order(OrderSpec.cooldown(ALE_COOLDOWN), ctx -> ctx.choose(ALE_CHOICE))
                        .choice(ALE_CHOICE, Targets::anyUnit, (ctx, unit) -> {
                            ctx.boost(unit, ALE_BOOST);
                            ctx.infuse(unit, Infusions.ANCESTRAL_ALE);
                        })));
    }
}
