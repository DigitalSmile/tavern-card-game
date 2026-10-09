package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.Ability;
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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.FRIGHTENER_AWAKENED;

/// The Monsters base set beyond the starter deck (the expansion's slice 2): the Wild Hunt and
/// Dominance, the Crones, the Arachas and their Drones, Deathwish bodies, the base-power growers
/// (Morvudd, Regis: Reborn, Old Speartip: Asleep, Fiend) and the Monsters specials. Ice Giant and
/// Old Speartip have no ability (empty scripts, as the pool counts scripted cards); Dettlaff van der
/// Eretein is in [MonstersBloodMoonCards]. Each entry quotes the card text it implements.
public final class MonstersBaseSetCards {

    public static final int FRIGHTENER_DORMANT = 132204;
    public static final int ARACHAS_NEST = 133302;
    public static final int DEVANA_RUNESTONE = 201584;
    public static final int PARASITE = 201657;
    public static final int IMLERITHS_WRATH = 132102;
    public static final int THE_NAGLFAR = 200301;
    public static final int WHISPERING_HILLOCK = 201587;
    public static final int FIEND = 112405;
    public static final int NEKKER_WARRIOR = 132211;
    public static final int WILD_HUNT_WARRIOR = 132309;
    public static final int WILD_HUNT_RIDER = 132310;
    public static final int DROWNER = 132314;
    public static final int WILD_HUNT_HOUND = 132402;
    public static final int MAEROLORN = 132406;
    public static final int WILD_HUNT_NAVIGATOR = 200026;
    public static final int ARCHESPORE = 200038;
    public static final int COCKATRICE = 200233;
    public static final int ICE_TROLL = 200502;
    public static final int WEREWOLF = 201600;
    public static final int FORKTAIL = 201606;
    public static final int WYVERN = 132303;
    public static final int CYCLOPS = 200037;
    public static final int SIREN = 200112;
    public static final int BARBEGAZI = 201701;
    public static final int ANCIENT_FOGLET = 132302;
    public static final int BREWESS = 132207;
    public static final int OLD_SPEARTIP_ASLEEP = 132218;
    public static final int WHISPESS = 132206;
    public static final int WEAVESS = 132208;
    public static final int GOLYAT = 200052;
    public static final int WHISPESS_TRIBUTE = 200220;
    public static final int GEELS = 131102;
    public static final int ARACHAS_BEHEMOTH = 132201;
    public static final int NITHRAL = 132214;
    public static final int ALPHA_WEREWOLF = 200114;
    public static final int IMLERITH = 201781;
    public static final int CARANTHIR_AR_FEINIEL = 132104;
    public static final int ADDA_STRIGA = 200073;
    public static final int JOTUNN = 200218;
    public static final int WEAVESS_INCANTATION = 200222;
    public static final int SHE_TROLL_OF_VERGEN = 200534;
    public static final int RUEHIN = 201660;
    public static final int ARACHAS_QUEEN = 203093;
    public static final int BREWESS_RITUAL = 200221;
    public static final int UNSEEN_ELDER = 202889;
    public static final int REGIS_REBORN = 203099;
    public static final int MORVUDD = 132205;
    /// "No ability": plain bodies other cards name (Jotunn, Old Speartip: Asleep), scripted empty like
    /// Chort and Elder Bear so the coverage gate counts them.
    public static final int ICE_GIANT = 132212;
    public static final int OLD_SPEARTIP = 132408;

    private static final String BEAST = "Beast";
    private static final String CRONE = "Crone";
    private static final String INSECTOID = "Insectoid";
    private static final String ORGANIC = "Organic";
    private static final String TOKEN = "Token";
    private static final String WILD_HUNT = "Wild Hunt";

    private static final int FRIGHTENER_DEATHS = 3;
    private static final int NEST_DRONES = 4;
    private static final int BEHEMOTH_DRONES = 2;
    private static final int NAGLFAR_LOOKS = 2;
    private static final int NEKKER_WARRIOR_SELF_DAMAGE = 3;
    private static final int SPEARTIP_TIMER = 3;
    private static final int SPEARTIP_GROWTH = 6;
    private static final int CRONE_STEP = 2;
    private static final int CARANTHIR_PROVISIONS = 10;
    private static final int RITUAL_SUMMONS = 2;
    private static final int ELDER_BLEEDING = 4;
    private static final int ELDER_TURN_BLEEDING = 2;
    private static final int REGIS_DRAIN = 3;

    private MonstersBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        // The Crones: "Whenever you play a Crone, increase …": the Crones played before this one are
        // counted while it waits in the hand or the deck; the card itself does not count.
        ReactionAbility croneCount = (ctx, player, unit, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(unit, CRONE)) {
                ctx.addCounter(ctx.self(), 1);
            }
        };
        // Old Speartip: Asleep: "Summon Old Speartip from your deck, then Banish self" (when damaged).
        Ability speartipWakes = ctx -> {
            if (!Board.isOnBoard(ctx.state(), ctx.self())) {
                return;
            }
            oldSpeartipInDeck(ctx).ifPresent(id -> ctx.summonFrom(id, Zone.DECK, ctx.row().orElseThrow(), -1));
            ctx.banish(ctx.self());
        };
        // Morvudd and Regis: Reborn: "At the end of your turn, while in hand, deck, or graveyard".
        ReactionAbility morvuddGrows = (ctx, player, _, _) -> {
            if (player == ctx.side()) {
                ctx.increaseBasePower(ctx.self(), 1);
            }
        };
        ReactionAbility regisGrows = (ctx, player, _, _) -> {
            if (player == ctx.side() && ctx.enemyUnits().stream().anyMatch(id -> bleeding(ctx.state(), id))) {
                ctx.increaseBasePower(ctx.self(), 1);
            }
        };
        return List.of(
                // After 3 allied units are destroyed, awaken Frightener. (An artifact on a row: it counts the
                // allied units destroyed while it lies there and becomes Frightener: Awakened in its place.)
                card(FRIGHTENER_DORMANT, CardScript.builder()
                        .whenever(Reaction.UNIT_DESTROYED, (ctx, player, unit, _) -> {
                            if (player != ctx.side() || !Targets.unit(ctx.state(), unit)) {
                                return;
                            }
                            if (ctx.counter() + 1 >= FRIGHTENER_DEATHS) {
                                ctx.transform(ctx.self(), FRIGHTENER_AWAKENED);
                            } else {
                                ctx.addCounter(ctx.self(), 1);
                            }
                        })),
                // Spawn 4 Drones on an allied row.
                card(ARACHAS_NEST, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, row) -> {
                            for (int i = 0; i < NEST_DRONES; i++) {
                                ctx.spawn(DRONE, ctx.side(), RowRef.of(row).row());
                            }
                        })),
                // Create and play a bronze Monsters card.
                card(DEVANA_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(Faction.MONSTERS))),
                                EffectContext::createAndPlay)),
                // Damage an enemy unit by 6, or boost an allied unit by 6.
                card(PARASITE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            if (ctx.state().sideOf(target) == ctx.side()) {
                                ctx.boost(target, 6);
                            } else {
                                ctx.damage(target, 6);
                            }
                        })),
                // Damage an enemy unit by the power of your highest-power unit. If it was on a row with Frost,
                // destroy it instead.
                card(IMLERITHS_WRATH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            if (rowEffectOf(state, target).equals(Optional.of(RowEffect.FROST))) {
                                ctx.destroy(target);
                            } else {
                                Board.highestOne(state, ctx.allyUnits())
                                        .ifPresent(highest -> ctx.damage(target, state.power(highest)));
                            }
                        })),
                // Look at 2 random gold cards from your deck, then play one and move the other back to the top
                // of it. (The two are remembered for the choice; a lone gold is played outright.)
                card(THE_NAGLFAR, CardScript.builder()
                        .deploy(ctx -> {
                            var looked = ctx.random(Targets.deck(ctx, (s, id) -> s.def(id).color() == CardColor.GOLD),
                                    NAGLFAR_LOOKS);
                            if (looked.size() == 1) {
                                ctx.playFromDeck(looked.getFirst());
                            } else if (looked.size() == NAGLFAR_LOOKS) {
                                looked.forEach(ctx::remember);
                                ctx.choose(1);
                            }
                        })
                        .choice(1, ctx -> ctx.state().remembered(ctx.self()), (ctx, chosen) -> {
                            var looked = ctx.state().remembered(ctx.self());
                            looked.forEach(ctx::forget);
                            looked.stream().filter(id -> id != chosen).forEach(ctx::putOnTop);
                            ctx.playFromDeck(chosen);
                        })),
                // Play a Deathwish unit from your deck.
                card(WHISPERING_HILLOCK, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deckUnits(ctx).stream()
                                .filter(id -> MonstersKeywords.hasDeathwish(ctx, id)).toList(),
                                (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Decrease own base power by 1 for each unit on the opposite row.
                card(FIEND, CardScript.builder()
                        .deploy(ctx -> {
                            int opposite = ctx.oppositeRow().size();
                            if (opposite > 0) {
                                ctx.increaseBasePower(ctx.self(), -opposite);
                            }
                        })),
                // Deploy: If this card would not trigger any of your Thrive units, damage self by 3 and Infuse self
                // with "Thrive". (It would trigger an allied Thrive unit with power lower than its own.)
                card(NEKKER_WARRIOR, CardScript.builder()
                        .deploy(ctx -> {
                            var state = ctx.state();
                            int power = state.power(ctx.self());
                            boolean triggers = ctx.otherAllyUnits().stream()
                                    .anyMatch(id -> thriveUnit(state, id) && state.power(id) < power);
                            if (!triggers) {
                                ctx.damage(ctx.self(), NEKKER_WARRIOR_SELF_DAMAGE);
                                ctx.infuse(ctx.self(), Infusions.THRIVE);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Dominance: Also Spawn Frost on its row for 1 turn. (Dominance
                // is checked as the ability resolves, before the damage.)
                card(WILD_HUNT_WARRIOR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            if (MonstersKeywords.dominance(ctx)) {
                                ctx.spawnRowEffect(rowCodeOf(ctx.state(), target), RowEffect.FROST, 1);
                            }
                        })),
                // Deploy (Dominance): Summon all copies of self from your deck to this row.
                card(WILD_HUNT_RIDER, CardScript.builder()
                        .deploy(ctx -> {
                            if (MonstersKeywords.dominance(ctx)) {
                                summonCopies(ctx);
                            }
                        })),
                // Thrive. Deploy: Move an enemy unit to the other row and damage it by 2.
                card(DROWNER, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other());
                            ctx.damage(target, 2);
                        })),
                // Dominance: At the end of your turn, boost self by 1.
                card(WILD_HUNT_HOUND, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (MonstersKeywords.dominance(ctx)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Trigger a bronze allied unit's Deathwish ability.
                card(MAEROLORN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.otherAllyUnits().stream()
                                        .filter(id -> Targets.bronze(ctx.state(), id) && MonstersKeywords.hasDeathwish(ctx, id))
                                        .toList(),
                                (ctx, target) -> ctx.triggerDeathwish(target))),
                // Deploy: Boost an allied unit by the duration of Frost on its opposite row. Dominance: Boost by the
                // total duration of Frost on your opponent's side instead.
                card(WILD_HUNT_NAVIGATOR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            var state = ctx.state();
                            int turns = MonstersKeywords.dominance(ctx)
                                    ? frostTurns(state, ctx.enemy(), Row.MELEE) + frostTurns(state, ctx.enemy(), Row.RANGED)
                                    : frostTurns(state, GameState.opponent(state.sideOf(target)),
                                    Board.rowOf(state, target).orElseThrow());
                            if (turns > 0) {
                                ctx.boost(target, turns);
                            }
                        })),
                // Deathwish: Summon all copies of self from your deck to this row.
                card(ARCHESPORE, CardScript.builder()
                        .deathwish(MonstersBaseSetCards::summonCopies)),
                // Deploy: Boost self by 2 for each adjacent Beast. Predator: Also Poison an enemy unit. (Predator
                // compares with the boosted power.)
                card(COCKATRICE, CardScript.builder()
                        .deploy(ctx -> {
                            int beasts = (int) ctx.adjacent().stream()
                                    .filter(id -> ctx.state().hasCategory(id, BEAST)).count();
                            if (beasts > 0) {
                                ctx.boost(ctx.self(), 2 * beasts);
                            }
                            ctx.choose(1);
                        })
                        .choice(1, MonstersKeywords.predator(Targets::enemyUnit), (ctx, target) -> ctx.poison(target))),
                // Might: At the end of your turn, boost self by 1.
                card(ICE_TROLL, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (MonstersKeywords.might(ctx)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Predator): Boost self by an enemy unit's power.
                card(WEREWOLF, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, MonstersKeywords.predator(Targets::enemyUnit),
                                (ctx, target) -> ctx.boost(ctx.self(), ctx.state().power(target)))),
                // Deploy: Damage all other units by 1.
                card(FORKTAIL, CardScript.builder()
                        .deploy(ctx -> ctx.otherUnits().forEach(id -> ctx.damage(id, 1)))),
                // Thrive. Deploy (Ranged): Damage an enemy unit by 2.
                card(WYVERN, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: Destroy an adjacent allied unit, then damage an enemy unit by the destroyed unit's power.
                card(CYCLOPS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, EffectContext::adjacent, (ctx, target) -> {
                            int power = ctx.state().power(target);
                            ctx.destroy(target);
                            ctx.choose(2, power);
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))),
                // Order: Consume an allied unit. Deathwish: Boost adjacent allied units by 2.
                card(SIREN, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .deathwish(ctx -> ctx.neighboursAtDeath().forEach(id -> ctx.boost(id, 2)))),
                // Order: Consume an allied unit. Charges: 2
                card(BARBEGAZI, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)),
                // Veil. Deploy: Boost self by the total duration of row effects on the opposite side. Whenever you
                // apply a row effect, boost self by its duration.
                card(ANCIENT_FOGLET, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> {
                            var state = ctx.state();
                            int turns = state.rowEffectTurns(ctx.enemy(), Row.MELEE)
                                    + state.rowEffectTurns(ctx.enemy(), Row.RANGED);
                            if (turns > 0) {
                                ctx.boost(ctx.self(), turns);
                            }
                        })
                        .whenever(Reaction.ROW_EFFECT_APPLIED, (ctx, player, _, turns) -> {
                            if (player == ctx.side() && turns > 0) {
                                ctx.boost(ctx.self(), turns);
                            }
                        })),
                // Zeal. Order: Consume an allied unit. Charge: 1. Whenever you play a Crone, increase the number of
                // Charges by 1. (Crones played while it waited in the hand or the deck are charges on Deploy.)
                card(BREWESS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .deploy(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.gainCharges(ctx.self(), ctx.counter());
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, CRONE)) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, croneCount)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, croneCount)),
                // Timer 3: Summon Old Speartip from your deck to this row and increase its base power by 6, then
                // Banish self. If Old Speartip: Asleep takes damage, Summon Old Speartip from your deck, then Banish
                // self instead. ("Takes damage": its last armor goes, or its power.)
                card(OLD_SPEARTIP_ASLEEP, CardScript.builder()
                        .timer(SPEARTIP_TIMER, ctx -> {
                            if (!Board.isOnBoard(ctx.state(), ctx.self())) {
                                return;
                            }
                            oldSpeartipInDeck(ctx).ifPresent(id -> {
                                ctx.summonFrom(id, Zone.DECK, ctx.row().orElseThrow(), -1);
                                ctx.increaseBasePower(id, SPEARTIP_GROWTH);
                            });
                            ctx.banish(ctx.self());
                        })
                        .exposed(speartipWakes)
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self()) {
                                speartipWakes.run(ctx);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Whenever you play a Crone, increase this damage by 2.
                card(WHISPESS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2 + CRONE_STEP * ctx.counter()))
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, croneCount)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, croneCount)),
                // Deploy: Boost an allied unit by 2. Whenever you play a Crone, increase this boost by 2.
                card(WEAVESS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 2 + CRONE_STEP * ctx.counter()))
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, croneCount)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, croneCount)),
                // Deathwish: Your opponent Summons the highest-power unit from their deck to the opposite row.
                card(GOLYAT, CardScript.builder()
                        .deathwish(ctx -> {
                            var state = ctx.state();
                            var theirs = Arrays.stream(state.cards(ctx.enemy(), Zone.DECK)).boxed()
                                    .filter(id -> Targets.unit(state, id)).toList();
                            Board.highestOne(state, theirs)
                                    .ifPresent(id -> ctx.summonFor(id, ctx.enemy(), ctx.row().orElseThrow()));
                        })),
                // Deploy (Ranged): Play an Organic card from your deck.
                card(WHISPESS_TRIBUTE, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(ORGANIC)),
                                (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Play a Wild Hunt special from your deck. Devotion: Play a Wild Hunt card from your deck
                // instead.
                card(GEELS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> {
                            boolean devotion = Conditions.devotion(ctx);
                            return Targets.deck(ctx, (s, id) -> s.hasCategory(id, WILD_HUNT)
                                    && (devotion || s.def(id).type() == CardType.SPECIAL));
                        }, (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Spawn 2 Drones and boost all allied Insectoids on this row by 1. (The Drones land on this
                // row, right of this card, before the boost, so they get it too.)
                card(ARACHAS_BEHEMOTH, CardScript.builder()
                        .deploy(ctx -> {
                            for (int i = 0; i < BEHEMOTH_DRONES; i++) {
                                ctx.spawn(DRONE, ctx.side(), ctx.row().orElseThrow());
                            }
                            ctx.then(1);
                        })
                        .step(1, ctx -> ctx.thisRow().stream()
                                .filter(id -> ctx.state().hasCategory(id, INSECTOID))
                                .forEach(id -> ctx.boost(id, 1)))),
                // Order (Melee): Damage a unit by 1. Dominance: Damage by 2 instead. Cooldown: 1
                card(NITHRAL, CardScript.builder()
                        .order(OrderSpec.cooldown(1), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, MonstersKeywords.dominance(ctx) ? 2 : 1))),
                // Deploy (Melee): Boost a Beast in your hand by the number of cards in your hand. Deploy (Ranged):
                // Boost all allied Beasts by 1.
                card(ALPHA_WEREWOLF, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.choose(1);
                            } else {
                                ctx.allyUnits().stream().filter(id -> ctx.state().hasCategory(id, BEAST))
                                        .forEach(id -> ctx.boost(id, 1));
                            }
                        })
                        .choice(1, ctx -> Targets.hand(ctx, Targets.category(BEAST)),
                                (ctx, target) -> ctx.boost(target, ctx.hand().size()))),
                // Deploy (Melee): Draw a card, then Discard a card. If the Discarded card was a unit, boost self by
                // its power.
                card(IMLERITH, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            ctx.draw(ctx.side());
                            ctx.choose(1);
                        }))
                        .choice(1, EffectContext::hand, (ctx, target) -> {
                            ctx.discard(target);
                            if (Targets.unit(ctx.state(), target)) {
                                ctx.boost(ctx.self(), ctx.state().power(target));
                            }
                        })),
                // Deploy: Spawn a 1-power base copy of a non-Neutral unit with a provision cost of 10 or less from
                // your hand on this row.
                card(CARANTHIR_AR_FEINIEL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id)
                                        && s.def(id).faction() != Faction.NEUTRAL
                                        && s.def(id).provision() <= CARANTHIR_PROVISIONS),
                                (ctx, target) -> ctx.spawnAt(ctx.state().def(target).id(), ctx.side(),
                                        ctx.row().orElseThrow(), -1, 1))),
                // Zeal. Order (Predator): Consume a Token. If it was allied, double the boost from it.
                card(ADDA_STRIGA, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, MonstersKeywords.predator(Targets.where(Targets::anyUnit, Targets.category(TOKEN))),
                                (ctx, target) -> {
                                    if (ctx.state().sideOf(target) == ctx.side()) {
                                        int power = ctx.state().power(target);
                                        ctx.destroy(target);
                                        ctx.boost(ctx.self(), 2 * power);
                                    } else {
                                        MonstersKeywords.consume(ctx, target);
                                    }
                                })),
                // Deploy: Boost self by the total base power of Ice Giants in your starting deck.
                card(JOTUNN, CardScript.builder()
                        .deploy(ctx -> {
                            int total = ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> ctx.state().def(id).id() == ICE_GIANT)
                                    .mapToInt(id -> ctx.state().basePower(id)).sum();
                            if (total > 0) {
                                ctx.boost(ctx.self(), total);
                            }
                        })),
                // Zeal. Order: Consume an allied unit. Ranged: Whenever you play a unit with Deathwish, trigger its
                // Deathwish ability.
                card(WEAVESS_INCANTATION, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && ctx.row().equals(Optional.of(Row.RANGED))
                                    && state.sideOf(unit) == ctx.side() && Board.isOnBoard(state, unit)
                                    && MonstersKeywords.hasDeathwish(ctx, unit)) {
                                ctx.triggerDeathwish(unit);
                            }
                        })),
                // Melee: Whenever a unit is destroyed during your turn, boost self by 2.
                card(SHE_TROLL_OF_VERGEN, CardScript.builder()
                        .whenever(Reaction.UNIT_DESTROYED, (ctx, _, unit, _) -> {
                            if (ctx.state().activePlayer() == ctx.side() && ctx.row().equals(Optional.of(Row.MELEE))
                                    && Targets.unit(ctx.state(), unit)) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })),
                // Deathwish: Summon self from your graveyard to your Melee row and Consume your lowest-power unit,
                // excluding self. "Self" is any Ruehin: two of them (a base copy from Arachas Queen's Deathwish)
                // eating each other would return and eat each other without end (rules.md item 319).
                card(RUEHIN, CardScript.builder()
                        .deathwish(ctx -> {
                            ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.MELEE, -1);
                            ctx.then(1);
                        })
                        .step(1, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.self())) {
                                var others = ctx.otherAllyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() != RUEHIN).toList();
                                Board.lowestOne(ctx.state(), others)
                                        .ifPresent(id -> MonstersKeywords.consume(ctx, id));
                            }
                        })),
                // Deploy: Consume an allied unit. Order: Spawn and play Arachas Nest. Deathwish: Spawn a base copy of
                // the Consumed unit on this row.
                card(ARACHAS_QUEEN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.remember(target);
                            MonstersKeywords.consume(ctx, target);
                        })
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(ARACHAS_NEST))
                        .deathwish(ctx -> {
                            var remembered = ctx.state().remembered(ctx.self());
                            if (!remembered.isEmpty()) {
                                ctx.spawn(ctx.state().def(remembered.getLast()).id(), ctx.side(), ctx.row().orElseThrow());
                            }
                        })),
                // Deathwish: Summon 2 random bronze Deathwish units from your deck to this row.
                card(BREWESS_RITUAL, CardScript.builder()
                        .deathwish(ctx -> ctx.random(Targets.deckUnits(ctx).stream()
                                        .filter(id -> Targets.bronze(ctx.state(), id) && MonstersKeywords.hasDeathwish(ctx, id))
                                        .toList(), RITUAL_SUMMONS)
                                .forEach(id -> ctx.summonFrom(id, Zone.DECK, ctx.row().orElseThrow(), -1)))),
                // Deploy: Give an enemy unit Bleeding (4). At the end of your turn, give Bleeding (2) to a random
                // enemy unit without Bleeding. Devotion: Bleeding on enemy units also triggers at the end of your
                // turn. (The Bleeding given this turn end does not tick yet.)
                card(UNSEEN_ELDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, ELDER_BLEEDING))
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            var bleeding = ctx.enemyUnits().stream().filter(id -> bleeding(state, id)).toList();
                            ctx.random(ctx.enemyUnits().stream().filter(id -> !bleeding(state, id)).toList())
                                    .ifPresent(id -> ctx.giveBleeding(id, ELDER_TURN_BLEEDING));
                            if (Conditions.devotion(ctx)) {
                                for (int id : bleeding) {
                                    ctx.damageIgnoringArmor(id, 1);
                                    ctx.giveVitality(id, 1);
                                }
                            }
                        })),
                // Deploy: Drain an enemy unit by 3. At the end of your turn, while in hand or deck, if there is an
                // enemy unit with Bleeding, increase own base power by 1.
                card(REGIS_REBORN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> MonstersKeywords.drain(ctx, target, REGIS_DRAIN))
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, regisGrows)
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, regisGrows)),
                // At the end of your turn, while in hand, deck, or graveyard, increase own base power by 1.
                card(MORVUDD, CardScript.builder()
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, morvuddGrows)
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, morvuddGrows)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, morvuddGrows)),
                // No ability.
                card(ICE_GIANT, CardScript.builder()),
                // No ability.
                card(OLD_SPEARTIP, CardScript.builder()));
    }

    /// "Summon all copies of self from your deck to this row" (Wild Hunt Rider, Archespore).
    private static void summonCopies(EffectContext ctx) {
        int cardId = ctx.state().def(ctx.self()).id();
        var row = ctx.row().orElseThrow();
        Targets.deck(ctx, (s, id) -> s.def(id).id() == cardId)
                .forEach(id -> ctx.summonFrom(id, Zone.DECK, row, -1));
    }

    /// Old Speartip in the controller's deck, the topmost one.
    private static Optional<Integer> oldSpeartipInDeck(EffectContext ctx) {
        return Targets.topOfDeck(ctx, ctx.side(), (s, id) -> s.def(id).id() == OLD_SPEARTIP);
    }

    /// Whether the unit has Thrive: printed, or infused by Nekker Warrior.
    private static boolean thriveUnit(GameState state, int id) {
        return state.def(id).keywords().contains("thrive") || (state.infusions(id) & 1 << Infusions.THRIVE) != 0;
    }

    /// Whether the board unit has Bleeding.
    private static boolean bleeding(GameState state, int id) {
        return state.vitality(id) < 0;
    }

    /// Turns of Frost on `row` of `side`; 0 for another effect or none.
    private static int frostTurns(GameState state, int side, Row row) {
        return state.rowEffect(side, row).equals(Optional.of(RowEffect.FROST)) ? state.rowEffectTurns(side, row) : 0;
    }

    /// The row effect on the board unit's row.
    private static Optional<RowEffect> rowEffectOf(GameState state, int unit) {
        return state.rowEffect(state.sideOf(unit), Board.rowOf(state, unit).orElseThrow());
    }

    /// The [RowRef] code of the board unit's row.
    private static int rowCodeOf(GameState state, int unit) {
        return new RowRef(state.sideOf(unit), Board.rowOf(state, unit).orElseThrow()).code();
    }
}
