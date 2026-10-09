package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Leaders;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeCrimsonCurseCards.SVALBLOD_FANATIC;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.clash;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damaged;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damagedEnemies;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.veteran;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.BJORNS_DRAKKAR;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.SKELLIGE_WOLVES;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.TYR_MASTER_OF_AN_SKELLIG;

/// The Cursed Toad set's Skellige cards (slice 3e): Bjorn's cursed crew and their Cataclysms, the Seagulls, the
/// Highland raiders, Sove, Ulula, Svalblod and Tyr. Each entry quotes the card text it implements.
public final class SkelligeCursedToadCards {

    // specials and artifacts
    public static final int ENDLESS_VOYAGE = 203067;
    public static final int MAGIC_COMPASS = 203112;
    public static final int FERAL_BOND = 203147;
    // bronzes
    public static final int DERANGED_CORSAIR = 203069;
    public static final int SEAGULL = 203070;
    public static final int HIGHLAND_WARLORD = 203113;
    public static final int BROKVAR_WARRIOR = 203148;
    // golds
    public static final int BJORN_STORMURSSON = 203068;
    public static final int SOVE = 203145;
    public static final int ULULA = 203146;
    public static final int SVALBLOD = 203193;
    public static final int TYR_SLAYER_OF_YNGVAR = 203194;

    private static final String BEAST = "Beast";
    private static final String PIRATE = "Pirate";
    private static final String WARRIOR = "Warrior";

    /// Brokvar Warrior's continuation packs the target and the damage dealt: `target * BROKVAR_STRIDE + damage`.
    private static final int BROKVAR_STRIDE = 4;
    /// Svalblod's counter: `turn * SVALBLOD_STRIDE + damage`, the damage its side's cards dealt to units this turn
    /// (kept at [#SVALBLOD_THRESHOLD] once the Fanatic came).
    private static final int SVALBLOD_STRIDE = 16;
    private static final int SVALBLOD_THRESHOLD = 8;

    private static final int DRAKKAR_BASE_POWER = 5;
    private static final int CORSAIR_CATACLYSM_TURNS = 1;
    private static final int SEAGULL_TARGETS = 3;
    private static final int COMPASS_LOOK = 3;
    private static final int BJORN_BLOODTHIRST = 2;
    private static final int ULULA_DAMAGE = 2;
    private static final int FERAL_BOND_BLOODTHIRST = 3;
    private static final int BROKVAR_DAMAGE = 3;

    private SkelligeCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(specials().stream(), units().stream()).toList();
    }

    private static List<ScriptedCard> specials() {
        ReactionAbility voyage = Scenarios.story((ctx, played) -> ctx.state().hasCategory(played, PIRATE),
                _ -> {
                },
                ctx -> {
                    var drakkars = alliedDrakkars(ctx);
                    if (drakkars.isEmpty()) {
                        ctx.spawn(BJORNS_DRAKKAR, ctx.side(), ctx.row().orElseThrow());
                    } else {
                        ctx.choose(1);
                    }
                });
        return List.of(
                // Doomed. Scenario: Progress whenever you play a Pirate. Prologue: Spawn Bjorn's Drakkar on this row.
                // Chapter 1: Whenever your opponent plays a unit, Infuse it with "Deathwish: Spawn Cataclysm on this
                // row for 1 turn". Chapter 2: Purify and Heal an allied Bjorn's Drakkar, increase its base power by 5
                // and give it 1 Charge. If you don't control Bjorn's Drakkar, Spawn it on this row instead. (Chapter
                // 1 holds from its progress until the last chapter ends the Scenario.)
                card(ENDLESS_VOYAGE, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.spawn(BJORNS_DRAKKAR, ctx.side(), ctx.row().orElseThrow()))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, played, amount) -> {
                            if (player == ctx.enemy() && ctx.counter() == 1 && Board.isOnBoard(ctx.state(), played)) {
                                ctx.infuse(played, Infusions.CATACLYSM_WAKE);
                            }
                            voyage.react(ctx, player, played, amount);
                        })
                        .choice(1, SkelligeCursedToadCards::alliedDrakkars, (ctx, drakkar) -> {
                            ctx.purify(drakkar);
                            ctx.heal(drakkar);
                            ctx.increaseBasePower(drakkar, DRAKKAR_BASE_POWER);
                            ctx.gainCharges(drakkar, 1);
                        })),
                // Echo. Look at the top 3 cards in your deck. Play one, then move the rest to your graveyard. If there
                // are fewer than 3 cards in your deck, Spawn and play a legendary card from your faction that was not
                // in your starting deck instead. (The legendary is a random one.)
                card(MAGIC_COMPASS, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> {
                            if (ctx.deck().size() < COMPASS_LOOK) {
                                ctx.createRandom(2, 0);
                            } else {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, ctx -> Targets.topOfDeck(ctx, ctx.side(), COMPASS_LOOK), (ctx, card) -> {
                            var rest = Targets.topOfDeck(ctx, ctx.side(), COMPASS_LOOK).stream().filter(id -> id != card).toList();
                            ctx.playFromDeck(card);
                            rest.forEach(ctx::moveToGraveyard);
                        })
                        .creation(2, (ctx, catalog) -> notInStartingDeck(ctx, catalog,
                                Sources.faction(ctx.state().leader(ctx.side()).faction()).and(Sources.legendary())),
                                EffectContext::createAndPlay)),
                // Spawn Skellige Wolves on an enemy row and damage it by 1, then Create a bronze Skellige Warrior that
                // was not in your starting deck. Bloodthirst 3: You may Spawn and play any bronze Skellige Warrior
                // that was not in your starting deck instead. (Bloodthirst is counted after the Wolves' wound.)
                card(FERAL_BOND, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            int wolves = Leaders.nextInstance(ctx);
                            ctx.spawn(SKELLIGE_WOLVES, ctx.enemy(), RowRef.of(row).row());
                            ctx.then(2, wolves);
                        })
                        .step(2, ctx -> {
                            int wolves = ctx.memo();
                            var state = ctx.state();
                            if (wolves < state.instanceCount() && Board.isOnBoard(state, wolves)) {
                                ctx.damage(wolves, raidDamage(ctx, 1));
                            }
                            ctx.then(3);
                        })
                        .step(3, ctx -> {
                            if (bloodthirst(ctx, FERAL_BOND_BLOODTHIRST)) {
                                ctx.ask(4);
                            } else {
                                ctx.create(5);
                            }
                        })
                        .choice(4, _ -> EffectContext.YES_NO, (ctx, any) -> {
                            if (any == 1) {
                                ctx.chooseCard(5);
                            } else {
                                ctx.create(5);
                            }
                        })
                        .creation(5, (ctx, catalog) -> notInStartingDeck(ctx, catalog, Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(Faction.SKELLIGE)).and(Sources.category(WARRIOR))),
                                EffectContext::createAndPlay)));
    }

    private static List<ScriptedCard> units() {
        Ability quake = ctx -> ctx.allUnits().forEach(id -> ctx.damage(id, 1));
        ReactionAbility bearArrives = (ctx, _, unit, _) -> {
            var state = ctx.state();
            if (Board.isOnBoard(state, unit) && state.sideOf(unit) == ctx.side() && state.def(unit).id() == BEAR_ABOMINATION) {
                ctx.repeatDeploy(ctx.self());
            }
        };
        return List.of(
                // Deploy: Infuse an enemy unit with "Deathwish: Spawn Cataclysm on this row for 2 turns", then Spawn
                // Cataclysm on its row for 1 turn.
                card(DERANGED_CORSAIR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.infuse(target, Infusions.LONG_CATACLYSM_WAKE);
                            ctx.spawnRowEffect(new RowRef(ctx.state().sideOf(target), Board.rowOf(ctx.state(), target)
                                    .orElseThrow()).code(), RowEffect.CATACLYSM, CORSAIR_CATACLYSM_TURNS);
                        })),
                // Deploy: Damage 3 units by 1, then Spawn a Seagull in your graveyard for each target that is damaged
                // or destroyed. When an enemy unit is destroyed, Summon self from your graveyard to your Ranged row,
                // then gain Doomed. (Each target is looked at right after its hit.)
                card(SEAGULL, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, SEAGULL_TARGETS))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.damage(target, 1);
                            ctx.then(2, target);
                        })
                        .step(2, ctx -> {
                            int target = ctx.memo();
                            if (!Board.isOnBoard(ctx.state(), target) || damaged(ctx.state(), target)) {
                                ctx.createInGraveyard(SEAGULL);
                            }
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_DESTROYED, (ctx, side, _, _) -> {
                            if (side == ctx.enemy()) {
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.RANGED, -1);
                                ctx.give(ctx.self(), Status.DOOMED);
                            }
                        })),
                // Veteran. Deploy: Increase the damage of your Raid cards by 1 for the rest of the game. (Each Deploy
                // counts in the Warlord's counter; SkelligeKeywords.raidDamage adds them up.)
                card(HIGHLAND_WARLORD, veteran(CardScript.builder())
                        .deploy(ctx -> ctx.addCounter(ctx.self(), 1))),
                // Deploy: Damage an enemy unit by 3. If the target is damaged, repeat the Deploy ability with a
                // different target and decrease the damage by 1. (Every earlier target is excluded; it stops at 0.)
                card(BROKVAR_WARRIOR, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.state().remembered(ctx.self()).forEach(ctx::forget);
                            ctx.choose(1, BROKVAR_DAMAGE);
                        })
                        .choice(1, ctx -> ctx.enemyUnits().stream()
                                .filter(id -> !ctx.state().remembered(ctx.self()).contains(id)).toList(), (ctx, target) -> {
                            ctx.damage(target, ctx.memo());
                            ctx.remember(target);
                            ctx.then(2, target * BROKVAR_STRIDE + ctx.memo());
                        })
                        .step(2, ctx -> {
                            int target = ctx.memo() / BROKVAR_STRIDE;
                            int dealt = ctx.memo() % BROKVAR_STRIDE;
                            var state = ctx.state();
                            if (dealt > 1 && Board.isOnBoard(state, target) && damaged(state, target)) {
                                ctx.choose(1, dealt - 1);
                            } else {
                                state.remembered(ctx.self()).forEach(ctx::forget);
                            }
                        })),
                // Veteran. Deploy: Clash with an enemy unit. Order (Bloodthirst 2): Discard a card, then move self back
                // to your hand.
                card(BJORN_STORMURSSON, veteran(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> clash(ctx, ctx.self(), target))
                        .order(OrderSpec.once(), SkelligeKeywords.bloodthirstOrder(BJORN_BLOODTHIRST), ctx -> {
                            ctx.choose(2);
                            ctx.returnToHand(ctx.self());
                        })
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Deploy (Melee): Summon a Beast from your deck to the opposite row and Infuse it with "Deathwish: Boost
                // the enemy Sove twice by own base power", then damage it by 1 for each damaged enemy unit and gain
                // Immunity. (The Beast is chosen; without one, nothing happens.)
                card(SOVE, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.hasCategory(id, BEAST)),
                                (ctx, beast) -> {
                                    ctx.summonFrom(beast, Zone.DECK, ctx.enemy(), ctx.row().orElseThrow());
                                    ctx.infuse(beast, Infusions.SOVE_PREY);
                                    ctx.then(2, beast);
                                })
                        .step(2, ctx -> {
                            int beast = ctx.memo();
                            int damaged = damagedEnemies(ctx).size();
                            if (damaged > 0 && Board.isOnBoard(ctx.state(), beast)) {
                                ctx.damage(beast, damaged);
                            }
                            ctx.give(ctx.self(), Status.IMMUNITY);
                        })),
                // Order: Damage a unit by 2. Whenever an enemy unit takes damage from your Warriors, damage it by 1,
                // ignoring its Armor. (Ulula is a Warrior: her Order pings too; her own ping does not, she remembers
                // the unit until its echo.)
                card(ULULA, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, ULULA_DAMAGE))
                        .whenever(Reaction.DAMAGED_BY_CARD, (ctx, side, unit, packed) -> {
                            var state = ctx.state();
                            int source = Damage.sourceOf(packed);
                            if (side != ctx.enemy() || state.sideOf(source) != ctx.side() || !state.hasCategory(source, WARRIOR)) {
                                return;
                            }
                            if (source == ctx.self() && state.remembered(ctx.self()).contains(unit)) {
                                ctx.forget(unit);
                                return;
                            }
                            if (Board.isOnBoard(state, unit)) {
                                ctx.remember(unit);
                                ctx.damageIgnoringArmor(unit, 1);
                            }
                        })),
                // Deploy: Damage all units by 1. Whenever a Bear Abomination enters your side of the battlefield,
                // repeat the Deploy ability. The first time you deal 8 damage to units each turn, Spawn Svalblod
                // Fanatic on this row. (All units: Svalblod too. A Bear enters when spawned, played or transformed
                // into. The damage of your side's cards is counted while Svalblod is on the board.)
                card(SVALBLOD, CardScript.builder()
                        .deploy(quake)
                        .whenever(Reaction.UNIT_SPAWNED, bearArrives)
                        .whenever(Reaction.UNIT_PLAYED, bearArrives)
                        .whenever(Reaction.UNIT_TRANSFORMED, bearArrives)
                        .whenever(Reaction.DAMAGED_BY_CARD, (ctx, _, _, packed) -> {
                            var state = ctx.state();
                            if (state.sideOf(Damage.sourceOf(packed)) != ctx.side()) {
                                return;
                            }
                            int turn = state.turn();
                            int dealt = ctx.counter() / SVALBLOD_STRIDE == turn ? ctx.counter() % SVALBLOD_STRIDE : 0;
                            if (dealt >= SVALBLOD_THRESHOLD) {
                                return;
                            }
                            dealt = Math.min(SVALBLOD_THRESHOLD, dealt + Damage.dealtOf(packed));
                            ctx.addCounter(ctx.self(), turn * SVALBLOD_STRIDE + dealt - ctx.counter());
                            if (dealt >= SVALBLOD_THRESHOLD) {
                                Board.rowOf(state, ctx.self()).ifPresent(row ->
                                        ctx.spawn(SVALBLOD_FANATIC, state.sideOf(ctx.self()), row));
                            }
                        })),
                // Doomed. Deploy: Damage an enemy unit by the difference between its base and current power.
                // Deathblow: Gain Resilience. While in hand or deck, evolve after you win a round.
                card(TYR_SLAYER_OF_YNGVAR, Abilities.evolveAfterWin(TYR_MASTER_OF_AN_SKELLIG, CardScript.builder())
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int difference = Math.abs(ctx.state().basePower(target) - ctx.state().power(target));
                            if (difference > 0) {
                                ctx.damage(target, difference);
                            }
                        })
                        .deathblow((ctx, _) -> ctx.give(ctx.self(), Status.RESILIENCE))));
    }

    /// The allied Bjorn's Drakkars.
    private static List<Integer> alliedDrakkars(EffectContext ctx) {
        return ctx.allyUnits().stream().filter(id -> ctx.state().def(id).id() == BJORNS_DRAKKAR).toList();
    }

    /// Creatable cards matching `filter` whose card is not in the controller's starting deck.
    private static List<CardDef> notInStartingDeck(EffectContext ctx, CardCatalog catalog, Predicate<CardDef> filter) {
        var starting = ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id).id()).toList();
        return catalog.creatable().stream().filter(filter).filter(def -> !starting.contains(def.id())).toList();
    }
}
