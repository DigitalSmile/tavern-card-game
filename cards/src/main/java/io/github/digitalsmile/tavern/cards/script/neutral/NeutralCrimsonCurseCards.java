package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Statuses;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Neutral cards of the Crimson Curse set (ADR 0024), and
/// Ring of Favor, which like Musicians of Blaviken decides where it starts.
public final class NeutralCrimsonCurseCards {

    public static final int SPRING_EQUINOX = 202219;
    public static final int HEN_GAIDTH_SWORD = 202192;
    public static final int LADY_OF_THE_LAKE = 202196;
    public static final int LAND_OF_A_THOUSAND_FABLES = 202193;
    public static final int MUSICIANS_OF_BLAVIKEN = 202200;
    public static final int REGIS_BLOODLUST = 202195;
    public static final int SYANNA = 202194;
    public static final int TESHAM_MUTNA_SWORD = 202191;
    public static final int VIVIENNE_ORIOLE = 202198;
    public static final int RING_OF_FAVOR = 203106;
    public static final int WATCHMAN = 201661;
    public static final int PELLAR = 202216;
    public static final int MOON_DUST = 202209;
    public static final int THAW = 202213;
    public static final int UNDYING_THIRST = 202227;
    public static final int DEVILS_PUFFBALL = 202207;
    public static final int DANCING_STAR = 202206;
    public static final int NORTHERN_WIND = 202208;
    public static final int SAMUM = 202210;
    public static final int GREGOIRE_DE_GORGON = 202199;
    public static final int CUTTHROAT = 202217;
    public static final int SANDSTORM = 202205;
    public static final int INSPIRATIONAL_BALLAD = 202212;
    public static final int CURSE_OF_CORRUPTION = 202204;
    public static final int PORTAL = 202201;
    public static final int OXENFURT_SCHOLAR = 202218;
    public static final int SANGREAL = 202202;

    private static final String NATURE = "Nature";
    private static final String ECHO = "echo";
    private static final int SWORD_DAMAGE = 5;
    private static final int MUSICIANS_COST = 4;
    private static final int BLOODLUST_BANISH = 3;
    private static final int RING_BOOST = 3;
    private static final int RING_GROWTH = 2;
    private static final List<String> BALLAD_CATEGORIES = List.of("Witcher", "Dwarf", "Human", "Vampire");

    private NeutralCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed. Boost an allied unit by 0. Increase the boost by 1 for each Nature card other than Spring
                // Equinox in your starting deck.
                card(SPRING_EQUINOX, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> ctx.boost(target,
                                (int) ctx.startingDeck(ctx.side()).stream()
                                        .filter(id -> ctx.state().def(id).id() != SPRING_EQUINOX
                                                && ctx.state().def(id).categories().contains(NATURE)).count()))),
                // Echo. Damage an enemy unit by 5, then Spawn and play a base copy of the stored unit and give it
                // Doomed. Deathblow: Banish the unit and store its soul in the Hen Gaidth Sword. (The counter keeps
                // the stored card id; the copy is of the unit stored before this play.)
                card(HEN_GAIDTH_SWORD, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1, ctx.counter()))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, SWORD_DAMAGE);
                            if (ctx.memo() > 0) {
                                ctx.createAndPlay(ctx.memo(), -1, Status.DOOMED);
                            }
                        })
                        .deathblow((ctx, kill) -> {
                            ctx.banish(kill.victim());
                            ctx.addCounter(ctx.self(), ctx.state().def(kill.victim()).id() - ctx.counter());
                        })),
                // Deploy: Play an Echo card from your deck.
                card(LADY_OF_THE_LAKE, CardScript.builder()
                        .deployTarget(ctx -> Targets.deck(ctx, Targets.keyword(ECHO)),
                                (ctx, card) -> ctx.playFromDeck(card))),
                // Resilience. Deploy: Play a special card from your deck. Order: Transform a special card in your
                // hand into a random unit of the same provision cost from the same faction.
                card(LAND_OF_A_THOUSAND_FABLES, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deployTarget(ctx -> Targets.deck(ctx, NeutralCrimsonCurseCards::special),
                                (ctx, card) -> ctx.playFromDeck(card))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.hand(ctx, NeutralCrimsonCurseCards::special),
                                (ctx, card) -> ctx.createRandom(3, card))
                        .creation(3, (ctx, catalog) -> {
                            var special = ctx.state().def(ctx.memo());
                            return catalog.creatable().stream().filter(def -> def.type() == CardType.UNIT
                                    && def.provision() == special.provision() && def.faction() == special.faction()).toList();
                        }, (ctx, cardId) -> ctx.transform(ctx.memo(), cardId))),
                // If you have no other 4-provision cost cards in your starting deck, start on your Ranged row.
                card(MUSICIANS_OF_BLAVIKEN, CardScript.builder()
                        .startPlacement(ctx -> {
                            if (ctx.startingDeck(ctx.side()).stream().noneMatch(id -> id != ctx.self()
                                    && ctx.state().def(id).provision() == MUSICIANS_COST)) {
                                ctx.summonFrom(ctx.self(), Zone.DECK, Row.RANGED, -1);
                            }
                        })),
                // When you lose a round while this card is: on the battlefield or in your graveyard - Banish the
                // top 3 cards from your deck; in your hand or deck - Banish self. (Checked at the start of the
                // next round, where a destroyed unit is in the graveyard.)
                card(REGIS_BLOODLUST, CardScript.builder()
                        .roundStart(ctx -> {
                            if (!Conditions.lostLastRound(ctx)) {
                                return;
                            }
                            if (ctx.zone() == Zone.HAND || ctx.zone() == Zone.DECK) {
                                ctx.banish(ctx.self());
                            } else if (ctx.zone().isRow() || ctx.zone() == Zone.GRAVEYARD) {
                                Targets.topOfDeck(ctx, ctx.side(), BLOODLUST_BANISH).forEach(ctx::banish);
                            }
                        })),
                // Order: Repeat the Deploy ability of the next unit you play during this turn. (The counter keeps
                // the turn + 1 the Order waits for.)
                card(SYANNA, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.addCounter(ctx.self(), ctx.state().turn() + 1 - ctx.counter()))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && unit != ctx.self() && ctx.counter() == ctx.state().turn() + 1) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                                if (ctx.script(unit).map(script -> script.has(Trigger.DEPLOY)).orElse(false)) {
                                    ctx.repeatDeploy(unit);
                                }
                            }
                        })),
                // Damage an enemy unit by 5. Repeat once for each status it has. (Counted before the first hit;
                // Bleeding and Vitality only with rule variant BLEEDING_AND_VITALITY_ARE_STATUSES, ADR 0036.)
                card(TESHAM_MUTNA_SWORD, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            int hits = 1 + Statuses.count(ctx.state(), target);
                            for (int i = 0; i < hits; i++) {
                                ctx.damage(target, SWORD_DAMAGE);
                            }
                        })),
                // Deploy: Boost self by the provision cost of the card to the right of self.
                card(VIVIENNE_ORIOLE, CardScript.builder()
                        .deploy(ctx -> Board.rightOf(ctx.state(), ctx.self())
                                .ifPresent(right -> ctx.boost(ctx.self(), ctx.state().def(right).provision())))),
                // This card starts in your hand. Boost an allied unit by 3. While in hand, at the end of your turn,
                // increase the boost by 2. When your opponent passes, Banish self from hand and draw a card. When
                // moved to the deck, Banish self. (It starts on top of the deck; the counter keeps the increase.)
                card(RING_OF_FAVOR, CardScript.builder()
                        .startPlacement(ctx -> ctx.putOnTop(ctx.self()))
                        .deployTarget(Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, RING_BOOST + ctx.counter()))
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.addCounter(ctx.self(), RING_GROWTH);
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.PLAYER_PASSED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.banish(ctx.self());
                                ctx.draw(ctx.side());
                            }
                        })
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, (ctx, _, card, _) -> {
                            if (card == ctx.self()) {
                                ctx.banish(ctx.self());
                            }
                        })),
                // Shield. Order: Give an allied unit a Shield.
                card(WATCHMAN, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit,
                                (ctx, target) -> ctx.give(target, Status.SHIELD))),
                // Deploy: Purify a unit.
                card(PELLAR, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.purify(target))),
                // Purify a unit and damage it by 4.
                card(MOON_DUST, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.damage(target, 4);
                        })),
                // Boost an allied unit by 5 and give it Veil.
                card(THAW, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.give(target, Status.VEIL);
                        })),
                // Give an enemy unit Bleeding (6).
                card(UNDYING_THIRST, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 6))),
                // Damage an enemy unit by 3. Deathblow: Poison adjacent enemy units.
                card(DEVILS_PUFFBALL, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(ctx::poison))),
                // Damage an enemy unit by 3. Deathblow: Damage the unit to the right by 1 less.
                card(DANCING_STAR, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.rightUnit().ifPresent(id -> ctx.damage(id, 2)))),
                // Damage a unit by 4. Deathblow: Banish it.
                card(NORTHERN_WIND, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 4))
                        .deathblow((ctx, kill) -> ctx.banish(kill.victim()))),
                // Damage a unit by 3. Deathblow: Move the adjacent units to the other row.
                card(SAMUM, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(id -> ctx.move(id, kill.row().other())))),
                // Deploy (Melee): Damage an enemy unit by 1. Deathblow: Boost self by 8 and gain a Shield.
                card(GREGOIRE_DE_GORGON, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> {
                            ctx.boost(ctx.self(), 8);
                            ctx.give(ctx.self(), Status.SHIELD);
                        })),
                // Deploy: Destroy an enemy unit with 2 or less power. Bonded: … with 4 or less power instead.
                card(CUTTHROAT, CardScript.builder()
                        .deployTarget(ctx -> {
                            int limit = Conditions.bonded(ctx) ? 4 : 2;
                            return ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= limit).toList();
                        }, (ctx, target) -> ctx.destroy(target))),
                // Damage units at both ends of an enemy row by 3.
                card(SANDSTORM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            var units = ctx.unitsOn(row);
                            if (!units.isEmpty()) {
                                ctx.damage(units.getFirst(), 3);
                                if (units.size() > 1) {
                                    ctx.damage(units.getLast(), 3);
                                }
                            }
                        })),
                // Give Vitality (6) to a random allied Witcher, Dwarf, Human, and Vampire.
                card(INSPIRATIONAL_BALLAD, CardScript.builder()
                        .deploy(ctx -> BALLAD_CATEGORIES.forEach(category -> ctx.random(
                                Targets.alliedWithCategory(ctx, category)).ifPresent(id -> ctx.giveVitality(id, 6))))),
                // Destroy the highest-power unit.
                card(CURSE_OF_CORRUPTION, CardScript.builder()
                        .deploy(ctx -> ctx.highestOne(ctx.allUnits())
                                .ifPresent(ctx::destroy))),
                // Deploy: Summon a random 4-provision cost unit from your deck to the left of this card.
                // Timer 3: Summon a random 4-provision cost unit from your deck to the right of this card.
                card(PORTAL, CardScript.builder()
                        .deploy(NeutralCrimsonCurseCards::summonFourProvisionUnit)
                        .timer(3, NeutralCrimsonCurseCards::summonFourProvisionUnit)),
                // Deploy: Boost self by 1 for each card with a provision cost of 11 or higher in your starting deck.
                card(OXENFURT_SCHOLAR, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), (int) ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> ctx.state().def(id).provision() >= 11).count()))),
                // Purify and boost a unit by 12, then Infuse it with "Once both players have passed, damage
                // self by 12".
                card(SANGREAL, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 12);
                            ctx.infuse(target, Infusions.SANGREAL_DOOM);
                        })));
    }

    private static boolean special(GameView state, int id) {
        return state.def(id).type() == CardType.SPECIAL;
    }

    private static void summonFourProvisionUnit(EffectContext ctx) {
        ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.def(id).provision() == 4))
                .ifPresent(id -> ctx.row().ifPresent(row -> ctx.summon(id, row)));
    }
}
