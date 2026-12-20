package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.LAMP_DJINN;

/// Neutral cards of the Cursed Toad set (ADR 0031) and the tokens they create; Mysterious Puzzle Box
/// and its Thing from the Box (ADR 0034).
public final class NeutralCursedToadCards {

    public static final int AERONDIGHT = 203102;
    public static final int ARCANE_TOME = 203103;
    public static final int VIAL_OF_FORBIDDEN_KNOWLEDGE = 203105;
    public static final int ORNATE_CENSER = 203107;
    public static final int TROLL_PORTER = 203108;
    public static final int RUNEMAGE = 203109;
    public static final int VIAL_OF_FORBIDDEN_KNOWLEDGE_UNSEALED = 203122;
    public static final int GOLDEN_NEKKER = Conditions.GOLDEN_NEKKER;
    public static final int YENNEFER_ILLUSIONIST = 203166;
    public static final int YENNEFERS_ILLUSION = 203167;
    public static final int TRISS_METEOR_SHOWER = 203168;
    public static final int MYSTERIOUS_PUZZLE_BOX = 203104;
    public static final int THING_FROM_THE_BOX = 203124;
    public static final int ELTIBALD = 203171;

    /// The Runestones Runemage can Create (only the scripted ones are creatable).
    private static final Set<Integer> RUNESTONES = Set.of(201581, 201582, 201583, 201584, 201585);
    private static final int RUNEMAGE_OFFERS = 5;
    private static final int DJINN_POWER = 7;
    private static final int BOX_ADRENALINE = 2;
    private static final int BOX_PICK = 80;
    private static final int VIAL_BOOST = 4;
    private static final int VIAL_VITALITY = 4;
    private static final int ARCANE_TOME_COOLDOWN = 1;
    private static final int UNSEALED_COOLDOWN = 1;
    /// Eltibald: "Whenever you play a Cursed card, reduce the Cooldown by 1."
    private static final ReactionAbility CURSED_PLAYED = (ctx, player, card, _) -> {
        if (player == ctx.side() && ctx.state().hasCategory(card, "Cursed")) {
            ctx.reduceCooldown(ctx.self(), 1);
        }
    };

    private NeutralCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        ReactionAbility sharpen = (ctx, player, _, _) -> {
            var state = ctx.state();
            if (player == ctx.side() && state.score(ctx.side()) > state.score(ctx.enemy())) {
                ctx.addCounter(ctx.self(), 1);
            }
        };
        return List.of(
                // Echo. Damage an enemy unit by 0, then boost the lowest-power allied unit by the excess damage
                // dealt. At the end of your turn, if you have more points than your opponent, increase the damage
                // by 1, wherever this card is. (The counter keeps the damage.)
                card(AERONDIGHT, Abilities.echo(CardScript.builder())
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            int excess = excess(ctx.state(), target, ctx.counter());
                            ctx.damage(target, ctx.counter());
                            ctx.then(2, excess);
                        })
                        .step(2, ctx -> {
                            if (ctx.memo() > 0) {
                                ctx.lowestOne(ctx.allyUnits())
                                        .ifPresent(id -> ctx.boost(id, ctx.memo()));
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, sharpen)
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, sharpen)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, sharpen)),
                // Zeal. Order: Play a special card from your deck, then move self to the opposite row. If there is
                // no space on the opposite row, destroy self. Cooldown: 1. At the end of your turn, if not on
                // Cooldown, destroy self.
                card(ARCANE_TOME, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(ARCANE_TOME_COOLDOWN), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> s.def(id).type() == CardType.SPECIAL),
                                (ctx, special) -> ctx.playFromDeck(special))
                        .step(2, ctx -> {
                            var state = ctx.state();
                            if (!state.zoneOf(ctx.self()).isRow()) {
                                return;
                            }
                            int across = GameState.opponent(state.sideOf(ctx.self()));
                            if (state.zoneSize(across, state.zoneOf(ctx.self())) >= state.rules().rowLimit()) {
                                ctx.destroy(ctx.self());
                            } else {
                                ctx.moveAcross(ctx.self());
                            }
                        })
                        .turnEnd(ctx -> {
                            if (ctx.state().cooldown(ctx.self()) == 0) {
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Zeal. Order: Boost an allied unit by 4 and give it Vitality (4). At the start of the game, if both
                // players have this card in their deck, Summon self to a random allied row and transform.
                card(VIAL_OF_FORBIDDEN_KNOWLEDGE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, unit) -> {
                            ctx.boost(unit, VIAL_BOOST);
                            ctx.giveVitality(unit, VIAL_VITALITY);
                        })
                        .gameStart(ctx -> {
                            // the opponent's copy may have unsealed itself already: game-start abilities run in turn
                            if (ctx.startingDeck(ctx.enemy()).stream().map(id -> ctx.state().def(id).id())
                                    .anyMatch(id -> id == VIAL_OF_FORBIDDEN_KNOWLEDGE || id == VIAL_OF_FORBIDDEN_KNOWLEDGE_UNSEALED)) {
                                ctx.summon(ctx.self(), Targets.randomRow(ctx));
                                ctx.transform(ctx.self(), VIAL_OF_FORBIDDEN_KNOWLEDGE_UNSEALED);
                            }
                        })),
                // Doomed. Zeal. Order: Look at your opponent's starting deck. Cooldown: 1. (Only information: the
                // Order changes nothing in the match.)
                card(VIAL_OF_FORBIDDEN_KNOWLEDGE_UNSEALED, CardScript.builder()
                        .statuses(Status.DOOMED, Status.ZEAL)
                        .order(OrderSpec.cooldown(UNSEALED_COOLDOWN), _ -> {
                        })),
                // Boost an allied unit by the amount of damage dealt to enemy units this turn, or damage an enemy unit
                // by the amount of boost given to allied units this turn.
                card(ORNATE_CENSER, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            if (state.sideOf(target) == ctx.side()) {
                                ctx.boost(target, state.damageThisTurn(ctx.enemy()));
                            } else {
                                ctx.damage(target, state.boostThisTurn(ctx.side()));
                            }
                        })),
                // Deploy (Melee): Banish all cards in your hand, then draw as many cards.
                card(TROLL_PORTER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            var hand = ctx.hand();
                            hand.forEach(ctx::banish);
                            hand.forEach(_ -> ctx.draw(ctx.side()));
                        }))),
                // Deploy: For the rest of the game, your Create effects show you 5 options instead of 3. Create and
                // play a Runestone.
                card(RUNEMAGE, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.setCreateOffers(RUNEMAGE_OFFERS);
                            ctx.then(1);
                        })
                        .step(1, ctx -> ctx.create(2))
                        .creation(2, Sources.catalog(def -> RUNESTONES.contains(def.id())),
                                (ctx, runestone) -> ctx.createAndPlay(runestone))),
                // Deploy: If your starting deck does not have cards with a provision cost of 10 or more, play the top
                // unit, special, and artifact from your deck. Ciri: Nova and Golden Nekker are excluded from this
                // condition.
                card(GOLDEN_NEKKER, CardScript.builder()
                        .deploy(ctx -> {
                            if (!Conditions.noCardOfTenProvisions(ctx)) {
                                return;
                            }
                            for (var type : List.of(CardType.UNIT, CardType.SPECIAL, CardType.ARTIFACT)) {
                                Targets.topOfDeck(ctx, ctx.side(), (s, id) -> s.def(id).type() == type)
                                        .ifPresent(ctx::playFromDeck);
                            }
                        })),
                // Deploy: Spawn Yennefer's Illusion on this row. The first time you Spawn a unit on your side of the
                // battlefield each turn, damage the lowest-power enemy unit by the Spawned unit's base power.
                // Deathblow: Boost self by 1. (The counter keeps the turn it last acted.)
                card(YENNEFER_ILLUSIONIST, CardScript.builder()
                        .deploy(ctx -> ctx.spawn(YENNEFERS_ILLUSION, ctx.side(), ctx.row().orElseThrow()))
                        .whenever(Reaction.UNIT_SPAWNED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player != ctx.side() || state.activePlayer() != ctx.side() || ctx.counter() == state.turn()) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                            ctx.lowestOne(ctx.enemyUnits())
                                    .ifPresent(target -> ctx.damage(target, state.def(unit).power()));
                        })
                        .deathblow((ctx, _) -> ctx.boost(ctx.self(), 1))),
                // Doomed. When this unit takes damage, destroy self.
                card(YENNEFERS_ILLUSION, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self()) {
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Deploy (Melee): Damage all units on an enemy row by half their base power. Deploy (Ranged): Boost
                // all allied units on a row by half their base power. (Rounded down, or up with rule variant
                // HALVES_ROUND_UP, ADR 0036.)
                card(TRISS_METEOR_SHOWER, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> unitsOn(ctx, row)
                                .forEach(id -> ctx.damage(id, halfBase(ctx.state(), id))))
                        .choice(2, ctx -> ctx.rows(ctx.side()), (ctx, row) -> unitsOn(ctx, row)
                                .forEach(id -> ctx.boost(id, halfBase(ctx.state(), id))))),
                // Zeal. Order: Infuse an enemy unit with "Whenever your opponent plays a card, damage self by
                // 1". Cooldown: 3. Whenever you play a Cursed card, reduce the Cooldown by 1.
                card(ELTIBALD, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.cooldown(3), Targets::enemyUnit,
                                (ctx, target) -> ctx.infuse(target, Infusions.ELTIBALD_CURSE))
                        .whenever(Reaction.UNIT_PLAYED, CURSED_PLAYED)
                        .whenever(Reaction.SPECIAL_PLAYED, CURSED_PLAYED)
                        .whenever(Reaction.ARTIFACT_PLAYED, CURSED_PLAYED)));
    }

    /// Damage beyond what destroys `target`: past its armor and power; none through a Shield.
    private static int excess(GameView state, int target, int damage) {
        if (state.hasStatus(target, Status.SHIELD)) {
            return 0;
        }
        return Math.max(0, damage - state.armor(target) - state.power(target));
    }

    private static List<Integer> unitsOn(EffectContext ctx, int row) {
        return ctx.unitsOn(row).stream().filter(id -> Targets.unit(ctx.state(), id)).toList();
    }

    private static int halfBase(GameView state, int id) {
        return Abilities.half(state, state.def(id).power());
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Disloyal. Deploy: Spawn a 7-power Lamp Djinn on the opposite row. If neither player has passed,
                // choose a card from your hand. Adrenaline 2: Spawn a 7-power Lamp Djinn on the opposite row and
                // destroy self instead. Order: Pick a card from your hand. At the end of your turn, transform the
                // highest-provision chosen card(s) in hand into Thing From the Box, then Banish self. (The Box
                // remembers the chosen cards; its Order belongs to the side it sits on.)
                card(MYSTERIOUS_PUZZLE_BOX, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            ctx.spawnAt(LAMP_DJINN, ctx.side(), ctx.row().orElseThrow(), -1, DJINN_POWER);
                            if (Conditions.adrenaline(ctx, BOX_ADRENALINE)) {
                                ctx.destroy(ctx.self());
                            } else if (!ctx.state().hasPassed(0) && !ctx.state().hasPassed(1)) {
                                ctx.choose(BOX_PICK);
                            }
                        })
                        .choice(BOX_PICK, EffectContext::hand, (ctx, card) -> ctx.remember(card))
                        .order(OrderSpec.once(), ctx -> ctx.choose(BOX_PICK))
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            var chosen = state.remembered(ctx.self()).stream()
                                    .filter(id -> state.zoneOf(id) == Zone.HAND).toList();
                            int top = chosen.stream().mapToInt(id -> state.def(id).provision()).max().orElse(-1);
                            chosen.stream().filter(id -> state.def(id).provision() == top)
                                    .forEach(id -> ctx.transform(id, THING_FROM_THE_BOX));
                            ctx.banish(ctx.self());
                        })),
                // Doomed.
                card(THING_FROM_THE_BOX, CardScript.builder().statuses(Status.DOOMED)));
    }
}
