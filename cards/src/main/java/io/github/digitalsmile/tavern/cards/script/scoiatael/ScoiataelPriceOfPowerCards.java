package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.Creation;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ELF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SAOV_AINMHIDH_UNITY;

/// The Scoia'tael cards of the Price of Power set: the Mages of Dol Blathanna and their special cards. Saov
/// Ainmhi'dh: Unity is in [ScoiataelTokenCards]. Each entry quotes the card text it implements.
/// Counters: the state counts the Counters removed ([EffectContext#counter()]).
public final class ScoiataelPriceOfPowerCards {

    public static final int FRANCESCA_FINDABAIR = 202913;
    public static final int VANADAIN = 202914;
    public static final int SORCERESS_OF_DOL_BLATHANNA = 202915;
    public static final int WHISPERER_OF_DOL_BLATHANNA = 202916;
    public static final int SIMLAS_FINN_AEP_DABAIRR = 202985;
    public static final int SAOV_AINMHIDH = 202986;
    public static final int ORB_OF_INSIGHT = 202987;
    public static final int ELVEN_SEER = 202988;
    public static final int FILAVANDREL_AEN_FIDHAIL = 203045;
    public static final int TORQUE = 203046;
    public static final int BOUNTIFUL_HARVEST = 203047;
    public static final int WATCHER_OF_THE_VALLEY = 203048;

    private static final int FRANCESCA_COUNTER = 2;
    private static final int VANADAIN_MOVES = 2;
    private static final int WHISPERER_COUNTER = 1;
    private static final int SAOV_BOOST = 5;
    private static final int ORB_BOOST = 2;
    private static final int ORB_VITALITY = 2;
    private static final int ORB_COUNTER = 3;
    private static final int SEER_COUNTER = 1;
    private static final int HARVEST_BOOST = 2;
    /// Bountiful Harvest's hand positions, by the place of the chosen card among the offers.
    private static final int LEFTMOST = 0;
    private static final int RANDOM = 1;
    private static final int RIGHTMOST = 2;
    /// A card's own target question.
    private static final int TARGET_STEP = 1;
    /// A Create question; Filavandrel's ranged half.
    private static final int CREATE_STEP = 2;
    /// Filavandrel's melee half.
    private static final int EXACT_STEP = 3;
    /// Vanadáin's Waylays and Bountiful Harvest's boost, once the picks or the play are done.
    private static final int THEN_STEP = 4;

    private ScoiataelPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specials(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specials() {
        ReactionAbility saovEntersGraveyard = (ctx, _, card, _) -> {
            if (card == ctx.self() && ctx.state().zoneOf(ctx.self()) == Zone.GRAVEYARD) {
                ctx.transform(ctx.self(), SAOV_AINMHIDH_UNITY);
            }
        };
        return List.of(
                // Boost an allied unit by 5. When this card enters your graveyard, transform self into Saov Ainmhi'dh:
                // Unity. (Played, it lies in the graveyard while it resolves and transforms afterwards; Discarded or
                // moved there from the deck, it transforms at once.)
                card(SAOV_AINMHIDH, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(TARGET_STEP);
                            if (ctx.zone() == Zone.GRAVEYARD) {
                                ctx.transform(ctx.self(), SAOV_AINMHIDH_UNITY);
                            }
                        })
                        .choice(TARGET_STEP, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, SAOV_BOOST))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.CARD_DISCARDED, saovEntersGraveyard)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.DECK_CHANGED, saovEntersGraveyard)),
                // Boost an allied unit by 2 and give it Vitality (2). While in your graveyard, lower the Counter by 1
                // whenever you play a special card. When the Counter reaches 0, play this card and give it Doomed.
                // Counter: 3 (A play starts the count afresh.)
                card(ORB_OF_INSIGHT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.addCounter(ctx.self(), -ctx.counter());
                            ctx.choose(TARGET_STEP);
                        })
                        .choice(TARGET_STEP, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, ORB_BOOST);
                            ctx.giveVitality(target, ORB_VITALITY);
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && ctx.counter() < ORB_COUNTER) {
                                ctx.addCounter(ctx.self(), 1);
                                if (ctx.counter() + 1 == ORB_COUNTER) {
                                    ctx.give(ctx.self(), Status.DOOMED);
                                    ctx.playFromGraveyard(ctx.self());
                                }
                            }
                        })),
                // Create and play a bronze Scoia'tael Elf, then, depending on the position of the chosen unit, boost the
                // leftmost, a random, or the rightmost unit in your hand by 2. (The first offer is the leftmost, the
                // last the rightmost, any other a random one.)
                card(BOUNTIFUL_HARVEST, CardScript.builder()
                        .deploy(ctx -> ctx.create(CREATE_STEP))
                        .creation(CREATE_STEP, Sources.catalog(Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(Faction.SCOIATAEL)).and(Sources.category(ELF))), (ctx, elf) -> {
                            int position = ctx.offers().indexOf(elf);
                            ctx.createAndPlay(elf);
                            ctx.then(THEN_STEP, position == 0 ? LEFTMOST
                                    : position == ctx.offers().size() - 1 ? RIGHTMOST : RANDOM);
                        })
                        .step(THEN_STEP, ctx -> {
                            var units = Board.handUnits(ctx.state(), ctx.side());
                            if (units.isEmpty()) {
                                return;
                            }
                            switch (ctx.memo()) {
                                case LEFTMOST -> ctx.boost(units.getFirst(), HARVEST_BOOST);
                                case RIGHTMOST -> ctx.boost(units.getLast(), HARVEST_BOOST);
                                default -> ctx.random(units).ifPresent(unit -> ctx.boost(unit, HARVEST_BOOST));
                            }
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Order: Create and play a bronze Scoia'tael special card with a provision cost equal to, or lower
                // than, this card's power.
                card(SORCERESS_OF_DOL_BLATHANNA, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.create(CREATE_STEP))
                        .creation(CREATE_STEP, scoiataelSpecials(true, (ctx, cost) -> cost <= power(ctx)),
                                EffectContext::createAndPlay)),
                // Veil. When you play a special card, Spawn a base copy of self on this row and remove a Counter.
                // Counter: 1
                card(WHISPERER_OF_DOL_BLATHANNA, CardScript.builder()
                        .statuses(Status.VEIL)
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && ctx.counter() < WHISPERER_COUNTER) {
                                ctx.spawn(WHISPERER_OF_DOL_BLATHANNA, ctx.side(), ctx.row().orElseThrow());
                                ctx.addCounter(ctx.self(), 1);
                            }
                        })),
                // When you target this unit with a bronze special card, Spawn and play a copy of that special card.
                // Counter: 1
                card(ELVEN_SEER, CardScript.builder()
                        .whenever(Reaction.TARGETED, (ctx, player, target, source) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && target == ctx.self() && source >= 0
                                    && ctx.counter() < SEER_COUNTER && state.def(source).type() == CardType.SPECIAL
                                    && Targets.bronze(state, source)) {
                                ctx.addCounter(ctx.self(), 1);
                                ctx.createAndPlay(state.def(source).id());
                            }
                        })),
                // Deploy: Give an enemy unit Bleeding equal to the amount of boost on this card. Bonded: Damage it by
                // that amount instead. (Its power above its base power; nothing without a boost.)
                card(WATCHER_OF_THE_VALLEY, CardScript.builder()
                        .deploy(ctx -> {
                            int boost = power(ctx) - ctx.state().basePower(ctx.self());
                            if (boost > 0) {
                                ctx.choose(TARGET_STEP, boost);
                            }
                        })
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.bonded(ctx)) {
                                ctx.damage(target, ctx.memo());
                            } else {
                                ctx.giveBleeding(target, ctx.memo());
                            }
                        })));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Veil. Whenever you play a special card, remove one Counter. Counter: 2 When the Counter reaches 0,
                // Spawn and play a base copy of the last special card you played. If it is Neutral, also give it Doomed.
                // (Once: the Counter does not come back.)
                card(FRANCESCA_FINDABAIR, CardScript.builder()
                        .statuses(Status.VEIL)
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            if (player != ctx.side() || ctx.counter() >= FRANCESCA_COUNTER) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), 1);
                            if (ctx.counter() + 1 == FRANCESCA_COUNTER) {
                                var def = ctx.state().def(special);
                                if (def.faction() == Faction.NEUTRAL) {
                                    ctx.createAndPlay(def.id(), -1, Status.DOOMED);
                                } else {
                                    ctx.createAndPlay(def.id());
                                }
                            }
                        })),
                // Deploy: Move up to 2 cards from your hand to the bottom of your deck. Add Waylay to your hand for each
                // card moved that way. Whenever you play Waylay, Spawn an Elven Deadeye on this row. (The counter keeps
                // the cards moved until the Waylays are added, after the picks.)
                card(VANADAIN, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.chooseUpToOptional(TARGET_STEP, VANADAIN_MOVES);
                            ctx.then(THEN_STEP);
                        })
                        .choice(TARGET_STEP, EffectContext::hand, (ctx, card) -> {
                            ctx.putOnBottom(card);
                            ctx.addCounter(ctx.self(), 1);
                        })
                        .step(THEN_STEP, ctx -> {
                            for (int i = 0; i < ctx.counter(); i++) {
                                ctx.createInHand(WAYLAY);
                            }
                            ctx.addCounter(ctx.self(), -ctx.counter());
                        })
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            if (player == ctx.side() && ctx.state().def(special).id() == WAYLAY) {
                                ctx.spawn(ELVEN_DEADEYE, ctx.side(), ctx.row().orElseThrow());
                            }
                        })),
                // Deploy: Play all copies of a bronze special card from your deck.
                card(SIMLAS_FINN_AEP_DABAIRR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> Targets.deck(ctx, ScoiataelPriceOfPowerCards::bronzeSpecial),
                                (ctx, special) -> {
                                    int cardId = ctx.state().def(special).id();
                                    ctx.playFromDeck(special);
                                    Targets.deck(ctx, (s, id) -> id != special && s.def(id).id() == cardId)
                                            .forEach(ctx::playFromDeck);
                                })),
                // Deploy (Melee): Create and play a Scoia'tael special card with a provision cost equal to this unit's
                // power. Deploy (Ranged): Create and play a Scoia'tael special card with a provision cost equal to or
                // lower than this unit's power.
                card(FILAVANDREL_AEN_FIDHAIL, CardScript.builder()
                        .deploy(ctx -> ctx.create(ScoiataelStarterCards.onMelee(ctx) ? EXACT_STEP : CREATE_STEP))
                        .creation(EXACT_STEP, scoiataelSpecials(false, (ctx, cost) -> cost == power(ctx)),
                                EffectContext::createAndPlay)
                        .creation(CREATE_STEP, scoiataelSpecials(false, (ctx, cost) -> cost <= power(ctx)),
                                EffectContext::createAndPlay)),
                // This card starts in your hand. Whenever this card is boosted in your hand, boost a random different unit
                // in your hand by the same amount. (It starts on top of the deck, so it is drawn first; "different": not
                // another Torque, so two of them never boost each other forever.)
                card(TORQUE, CardScript.builder()
                        .startPlacement(ctx -> ctx.putOnTop(ctx.self()))
                        .wheneverIn(Zone.HAND, Reaction.BOOSTED_BY_OTHER, (ctx, _, card, amount) -> {
                            if (card == ctx.self()) {
                                ctx.random(Board.handUnits(ctx.state(), ctx.side()).stream()
                                                .filter(id -> ctx.state().def(id).id() != TORQUE).toList())
                                        .ifPresent(unit -> ctx.boost(unit, amount));
                            }
                        })));
    }

    /// A provision cost condition of [#scoiataelSpecials], read when the offers are drawn.
    @FunctionalInterface
    private interface Cost {

        boolean test(EffectContext ctx, int cost);
    }

    /// Creatable Scoia'tael special cards (bronze ones only if `bronze`) whose provision cost passes `cost`.
    private static Creation.Candidates scoiataelSpecials(boolean bronze, Cost cost) {
        return (ctx, catalog) -> catalog.creatable().stream()
                .filter(Sources.special().and(Sources.faction(Faction.SCOIATAEL)))
                .filter(def -> !bronze || Sources.bronze().test(def))
                .filter(def -> cost.test(ctx, def.provision()))
                .toList();
    }

    /// The card's current power.
    private static int power(EffectContext ctx) {
        return ctx.state().power(ctx.self());
    }

    private static boolean bronzeSpecial(GameView state, int id) {
        return Targets.bronze(state, id) && state.def(id).type() == CardType.SPECIAL;
    }
}
