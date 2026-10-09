package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.query.Board;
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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damaged;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.HARALDS_PAL;

/// The rest of the Skellige base set (`BaseSet` and `Unmillable`) beyond the starter deck: the
/// Alchemy specials, the Pirates and Ships, the Discard package, the self-wounding Warriors and the
/// graveyard tricks. Each entry quotes the card text it implements. Deferred (Veteran needs a base
/// power that changes): An Craite Greatsword, Draig Bon-Dhu, King Bran, Eist Tuirseach.
public final class SkelligeBaseSetCards {

    // specials
    public static final int FREYAS_BLESSING = 152310;
    public static final int RESTORE = 153201;
    public static final int STRIBOG_RUNESTONE = 201581;
    public static final int CHAMPIONS_CHARGE = 152202;
    public static final int SIGRDRIFAS_RITE = 152211;
    public static final int DELIRIUM = 152403;
    // bronzes
    public static final int BROKVAR_HUNTER = 152304;
    public static final int DIMUN_PIRATE_CAPTAIN = 152306;
    public static final int HEYMAEY_SKALD = 152308;
    public static final int DIMUN_LIGHT_LONGSHIP = 152309;
    public static final int AN_CRAITE_BLACKSMITH = 152311;
    public static final int TUIRSEACH_SKIRMISHER = 152313;
    public static final int AN_CRAITE_ARMORSMITH = 152317;
    public static final int HEYMAEY_HERBALIST = 200081;
    public static final int DIMUN_WARSHIP = 200105;
    public static final int TUIRSEACH_BEARMASTER = 200144;
    public static final int DIMUN_CORSAIR = 200145;
    public static final int WHALE_HARPOONER = 200300;
    public static final int AN_CRAITE_MARAUDER = 201578;
    public static final int DIMUN_PIRATE = 152305;
    public static final int DRUMMOND_QUEENSGUARD = 152307;
    public static final int AN_CRAITE_LONGSHIP = 152314;
    public static final int DRUMMOND_SHIELDMAIDEN = 152318;
    public static final int RAGING_BEAR = 152406;
    public static final int DIMUN_SMUGGLER = 200146;
    // golds
    public static final int GREMIST = 152206;
    public static final int UDALRYK_AN_BROKVAR = 152214;
    public static final int HYM = 200102;
    public static final int HEYMAEY_FLAMINICA = 200147;
    public static final int SKJALL = 200212;
    public static final int GIANT_BOAR = 201623;
    public static final int YOANA = 201644;
    public static final int DERRAN = 201646;
    public static final int ERMION = 152103;
    public static final int MORKVARG = 152209;
    public static final int VABJORN = 200028;
    public static final int HARALD_HOUNDSNOUT = 200043;
    public static final int BIRNA_BRAN = 152105;
    public static final int CORAL = 152107;
    public static final int HOLGER_BLACKHAND = 152207;
    public static final int SVANRIGE_TUIRSEACH = 152213;
    public static final int OLAF = 200103;
    public static final int ULFHEDINN = 200104;
    public static final int CERYS_FEARLESS = 203096;
    public static final int KAMBI = 152104;
    public static final int CERYS_AN_CRAITE = 200177;
    public static final int CRACH_AN_CRAITE = 202882;

    private static final String ALCHEMY = "Alchemy";
    private static final String RAID = "Raid";
    private static final String BEAST = "Beast";
    private static final String HUMAN = "Human";
    private static final String WARRIOR = "Warrior";
    private static final String PIRATE = "Pirate";
    private static final String SHIP = "Ship";

    private static final int CHARGE_BLOODTHIRST = 3;
    private static final int CHARGE_DAMAGE = 5;
    private static final int CAPTAIN_BLOODTHIRST = 2;
    private static final int CORSAIR_ARMOR = 2;
    private static final int HARPOON_STEP = 2;
    private static final int QUEENSGUARD_BERSERK = 3;
    private static final int UDALRYK_BERSERK = 7;
    private static final int SKJALL_BERSERK = 5;
    private static final int DERRAN_DAMAGE = 3;
    private static final int PALS = 3;
    /// Birna Bran: how many cards she may draw, the yes/no question, the continuation that discards
    /// and its pick.
    private static final int BIRNA_DRAWS = 2;
    private static final int BIRNA_ASK = 1;
    private static final int BIRNA_DISCARD = 2;
    private static final int BIRNA_PICK = 3;
    private static final int ULFHEDINN_BLOODTHIRST = 3;
    /// Cerys: Fearless comes once her side's units were damaged this many times.
    private static final int CERYS_WOUNDS = 9;
    /// Cerys' second question carries the healed amount above the healed unit's id in its memo.
    private static final int CERYS_SHIFT = 16;
    private static final int CERYS_MASK = (1 << CERYS_SHIFT) - 1;
    private static final int CRACH_ARMORED = 3;
    private static final int CRACH_ARMOR = 2;
    private static final int CRACH_COOLDOWN = 2;
    private static final int CRACH_ORDER = 2;

    private SkelligeBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        var all = new ArrayList<ScriptedCard>();
        all.addAll(specials());
        all.addAll(bronzes());
        all.addAll(golds());
        return List.copyOf(all);
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Play a bronze non-Neutral unit from your graveyard and give it Doomed.
                card(FREYAS_BLESSING, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(),
                                (s, id) -> nonNeutralUnit(s, id) && Targets.bronze(s, id)), (ctx, target) -> {
                            ctx.playFromGraveyard(target);
                            ctx.give(target, Status.DOOMED);
                        })),
                // Heal an allied unit, then boost it by the amount it was Healed.
                card(RESTORE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            int healed = SkelligeKeywords.damage(ctx.state(), target);
                            ctx.heal(target);
                            if (healed > 0) {
                                ctx.boost(target, healed);
                            }
                        })),
                // Create and play a bronze Skellige card.
                card(STRIBOG_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(Faction.SKELLIGE))),
                                EffectContext::createAndPlay)),
                // Damage a unit by 5. Bloodthirst 3: Destroy a unit instead.
                card(CHAMPIONS_CHARGE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            if (bloodthirst(ctx, CHARGE_BLOODTHIRST)) {
                                ctx.destroy(target);
                            } else {
                                ctx.damage(target, raidDamage(ctx, CHARGE_DAMAGE));
                            }
                        })),
                // Summon a non-Neutral unit from your graveyard to an allied row and give it Doomed. (The row is
                // asked first, then the unit.)
                card(SIGRDRIFAS_RITE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, row) -> ctx.choose(2, row))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), SkelligeBaseSetCards::nonNeutralUnit),
                                (ctx, unit) -> {
                                    ctx.summonFrom(unit, Zone.GRAVEYARD, RowRef.of(ctx.memo()).row(), -1);
                                    ctx.give(unit, Status.DOOMED);
                                })),
                // Echo. Choose between a random bronze Skellige Beast and a random bronze Skellige Human that were not
                // in your starting deck, then Spawn and play the one you chose, and Spawn the other in your graveyard.
                // When Doomed, choose between gold ones instead
                card(DELIRIUM, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.create(1, 2))
                        .creation(1, SkelligeBaseSetCards::deliriumOffers, (ctx, picked) -> {
                            ctx.createAndPlay(picked);
                            ctx.offers().stream().filter(id -> id != picked).forEach(ctx::createInGraveyard);
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Zeal. Order (Ranged): Damage a unit by 1. Cooldown: 2. Whenever you play a Beast, reduce the
                // Cooldown by 1.
                card(BROKVAR_HUNTER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(2), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, ownPlay(BEAST, (ctx, _) -> ctx.reduceCooldown(ctx.self(), 1)))),
                // Deploy (Bloodthirst 2): Gain Zeal. Order: Damage a unit by 1. Charges: 3
                card(DIMUN_PIRATE_CAPTAIN, CardScript.builder()
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, CAPTAIN_BLOODTHIRST)) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Deploy (Ranged): Draw a card, then Discard a card.
                card(HEYMAEY_SKALD, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, SkelligeBaseSetCards::drawThenDiscard))
                        .choice(1, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Zeal. Order (Ranged): Damage self and an enemy unit by 1. Cooldown: 1
                card(DIMUN_LIGHT_LONGSHIP, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(ctx.self(), 1);
                            ctx.damage(target, 1);
                        })),
                // Order: Boost an allied unit by 1. Charge: 1. Whenever you play a Warrior, gain 1 Charge.
                card(AN_CRAITE_BLACKSMITH, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, ownPlay(WARRIOR, (ctx, _) -> ctx.gainCharges(ctx.self(), 1)))),
                // When this unit is Discarded, Summon it from your graveyard to your Melee row.
                card(TUIRSEACH_SKIRMISHER, CardScript.builder()
                        .wheneverIn(Zone.GRAVEYARD, Reaction.CARD_DISCARDED, (ctx, _, card, _) -> {
                            if (card == ctx.self()) {
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.MELEE, -1);
                            }
                        })),
                // Deploy: Boost an allied unit by 1 for every 2 Armor on the highest-Armor unit in your hand.
                card(AN_CRAITE_ARMORSMITH, CardScript.builder()
                        .deploy(ctx -> {
                            int armor = ctx.hand().stream().filter(id -> Targets.unit(ctx.state(), id))
                                    .mapToInt(id -> ctx.state().armor(id)).max().orElse(0);
                            if (armor / 2 > 0) {
                                ctx.choose(1, armor / 2);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.memo()))),
                // Deploy (Ranged): Heal an allied unit by 3 and boost it by 3.
                card(HEYMAEY_HERBALIST, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.heal(target, 3);
                            ctx.boost(target, 3);
                        })),
                // Whenever you play a Pirate, damage self and a random enemy unit by 1. Deathwish: Summon the
                // highest-power bronze Pirate from your graveyard to this row.
                card(DIMUN_WARSHIP, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, ownPlay(PIRATE, (ctx, _) -> {
                            ctx.damage(ctx.self(), 1);
                            ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                        }))
                        .deathwish(ctx -> Board.highestOne(ctx.state(), Targets.graveyard(ctx, ctx.side(),
                                        (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id) && s.hasCategory(id, PIRATE)))
                                .ifPresent(pirate -> ctx.summonFrom(pirate, Zone.GRAVEYARD, ctx.row().orElseThrow(), -1)))),
                // Deploy: Boost self by the number of unique allied Beasts. Order: Damage self by own boost, then
                // damage that many enemy units by 1. (The enemy units are chosen.)
                card(TUIRSEACH_BEARMASTER, CardScript.builder()
                        .deploy(ctx -> {
                            var beasts = new HashSet<Integer>();
                            ctx.allyUnits().stream().filter(id -> ctx.state().hasCategory(id, BEAST))
                                    .forEach(id -> beasts.add(ctx.state().def(id).id()));
                            if (!beasts.isEmpty()) {
                                ctx.boost(ctx.self(), beasts.size());
                            }
                        })
                        .order(OrderSpec.once(), ctx -> {
                            int boost = SkelligeKeywords.boost(ctx.state(), ctx.self());
                            if (boost > 0) {
                                ctx.damage(ctx.self(), boost);
                                ctx.chooseUpTo(1, boost);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Zeal. Order: Remove up to 2 Armor from an allied unit and boost self by the same amount.
                // Cooldown: 2. Whenever you play a Ship, decrease the Cooldown by 1.
                card(DIMUN_CORSAIR, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(2), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> s.armor(id) > 0), (ctx, target) -> {
                            int amount = Math.min(CORSAIR_ARMOR, ctx.state().armor(target));
                            ctx.loseArmor(target, amount);
                            ctx.boost(ctx.self(), amount);
                        })
                        .whenever(Reaction.UNIT_PLAYED, ownPlay(SHIP, (ctx, _) -> ctx.reduceCooldown(ctx.self(), 1)))),
                // Deploy: Move an enemy unit to the other row, then damage it by the number of units on that row.
                card(WHALE_HARPOONER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.move(target, otherRow(ctx.state().zoneOf(target).row().orElseThrow()));
                            ctx.then(HARPOON_STEP, target);
                        })
                        .step(HARPOON_STEP, ctx -> {
                            int target = ctx.memo();
                            var state = ctx.state();
                            if (Board.isOnBoard(state, target)) {
                                var row = state.zoneOf(target).row().orElseThrow();
                                ctx.damage(target, Board.row(state, state.sideOf(target), row).size());
                            }
                        })),
                // Deploy (Melee): Split 3 damage randomly between all enemy units.
                card(AN_CRAITE_MARAUDER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.splitDamage(ctx.enemy(), 3)))),
                // Deploy: Move the top card from your deck to your graveyard. If you control a Ship, cancel this
                // ability.
                card(DIMUN_PIRATE, CardScript.builder()
                        .deploy(ctx -> {
                            if (Targets.alliedWithCategory(ctx, SHIP).isEmpty()) {
                                Targets.topOfDeck(ctx, ctx.side(), 1).forEach(ctx::moveToGraveyard);
                            }
                        })),
                // Order (Berserk 3): Spawn a base copy of self on this row.
                card(DRUMMOND_QUEENSGUARD, CardScript.builder()
                        .order(OrderSpec.once(), SkelligeKeywords.berserkOrder(QUEENSGUARD_BERSERK),
                                SkelligeBaseSetCards::spawnCopyHere)),
                // Melee: Whenever your opponent plays a unit on their side of the battlefield, damage it by 1.
                card(AN_CRAITE_LONGSHIP, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy() && ctx.state().sideOf(unit) == ctx.enemy()
                                    && ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.damage(unit, 1);
                            }
                        })),
                // When this unit takes damage, Summon all copies of self from your deck to this row.
                card(DRUMMOND_SHIELDMAIDEN, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self()) {
                                int cardId = ctx.state().def(ctx.self()).id();
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == cardId)
                                        .forEach(copy -> ctx.summon(copy, ctx.row().orElseThrow()));
                            }
                        })),
                // Deploy: Damage an allied unit by 2.
                card(RAGING_BEAR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: If played next to a Ship, Spawn a base copy of self on this row. Zeal. Order: Damage a unit
                // by 1.
                card(DIMUN_SMUGGLER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> {
                            if (ctx.adjacent().stream().anyMatch(id -> ctx.state().hasCategory(id, SHIP))) {
                                spawnCopyHere(ctx);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))));
    }

    private static List<ScriptedCard> golds() {
        // Morkvarg: "Summon it to your Melee row and give it Doomed", from wherever it entered the graveyard.
        ReactionAbility morkvargReturns = (ctx, _, card, _) -> {
            if (card == ctx.self() && ctx.state().zoneOf(ctx.self()) == Zone.GRAVEYARD) {
                morkvargRises(ctx);
            }
        };
        // Svanrige: the last non-Neutral unit that went to the controller's graveyard this round, kept in his
        // counter as its instance id plus one while he waits in the hand or deck.
        ReactionAbility svanrigeRemembers = (ctx, player, card, _) -> {
            var state = ctx.state();
            if (player == ctx.side() && state.owner(card) == ctx.side() && state.zoneOf(card) == Zone.GRAVEYARD
                    && nonNeutralUnit(state, card)) {
                ctx.addCounter(ctx.self(), card + 1 - ctx.counter());
            }
        };
        return List.of(
                // Zeal. Order (Ranged): Purify a unit. Whenever you play an Alchemy card, refresh this ability.
                card(GREMIST, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.purify(target))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(special, ALCHEMY)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })),
                // Order (Berserk 7): Set an enemy unit's power to match own power.
                card(UDALRYK_AN_BROKVAR, CardScript.builder()
                        .order(OrderSpec.once(), SkelligeKeywords.berserkOrder(UDALRYK_BERSERK), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.setPower(target, ctx.state().power(ctx.self())))),
                // Deploy: Swap this unit's power with a damaged unit's power.
                card(HYM, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, SkelligeKeywords::damaged), (ctx, target) -> {
                            int own = ctx.state().power(ctx.self());
                            int theirs = ctx.state().power(target);
                            ctx.setPower(ctx.self(), theirs);
                            ctx.setPower(target, own);
                        })),
                // At the end of your turn, Heal all other units on this row by 1.
                card(HEYMAEY_FLAMINICA, CardScript.builder()
                        .turnEnd(ctx -> ctx.thisRow().stream().filter(id -> id != ctx.self()).forEach(id -> ctx.heal(id, 1)))),
                // Berserk 5: Destroy self.
                card(SKJALL, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED,
                                SkelligeKeywords.berserk(SKJALL_BERSERK, ctx -> ctx.destroy(ctx.self())))),
                // Deploy (Melee): Boost self by 1 for each damaged unit. Deploy (Ranged): Boost self by the amount a
                // unit is damaged.
                card(GIANT_BOAR, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                int wounded = (int) ctx.allUnits().stream().filter(id -> damaged(ctx.state(), id)).count();
                                if (wounded > 0) {
                                    ctx.boost(ctx.self(), wounded);
                                }
                            } else {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets.where(Targets::anyUnit, SkelligeKeywords::damaged),
                                (ctx, target) -> ctx.boost(ctx.self(), SkelligeKeywords.damage(ctx.state(), target)))),
                // Order: Heal an allied unit by 2. Charge: 1. Whenever an adjacent unit takes damage, gain 1 Charge.
                card(YOANA, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.heal(target, 2))
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (ctx.adjacent().contains(unit)) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Deploy (Ranged): Damage self by 3, then move a card from your deck to your graveyard.
                card(DERRAN, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            ctx.damage(ctx.self(), DERRAN_DAMAGE);
                            ctx.choose(1);
                        }))
                        .choice(1, EffectContext::deck, (ctx, card) -> ctx.moveToGraveyard(card))),
                // Deploy (Ranged): Play an Alchemy card from your deck.
                card(ERMION, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(ALCHEMY)), (ctx, card) -> ctx.playFromDeck(card))),
                // When this unit enters your graveyard during the round, Summon it to your Melee row and give it
                // Doomed. (Destroyed: as a Deathwish; Discarded or moved from the deck: from the graveyard. The round's
                // end clears the board without a destruction.)
                card(MORKVARG, CardScript.builder()
                        .deathwish(SkelligeBaseSetCards::morkvargRises)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.CARD_DISCARDED, morkvargReturns)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.DECK_CHANGED, morkvargReturns)),
                // Deploy (Melee): Play a Raid from your deck.
                card(VABJORN, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(RAID)), (ctx, card) -> ctx.playFromDeck(card))),
                // Deploy: Spawn 3 Harald's Pals on the other row. Order: Damage an allied unit by 1. Cooldown: 1
                card(HARALD_HOUNDSNOUT, CardScript.builder()
                        .deploy(ctx -> {
                            var other = otherRow(ctx.row().orElseThrow());
                            for (int i = 0; i < PALS; i++) {
                                ctx.spawn(HARALDS_PAL, ctx.side(), other);
                            }
                        })
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Deploy: Draw up to 2 cards, then Discard the same number of cards. (One yes/no question per card;
                // the counter keeps how many were drawn.)
                card(BIRNA_BRAN, CardScript.builder()
                        .deploy(ctx -> birnaAsks(ctx, 1))
                        .choice(BIRNA_ASK, _ -> EffectContext.YES_NO, (ctx, yes) -> {
                            if (yes == 1) {
                                ctx.draw(ctx.side());
                                ctx.addCounter(ctx.self(), 1);
                                if (ctx.counter() + 1 < BIRNA_DRAWS) {
                                    birnaAsks(ctx, 2);
                                    return;
                                }
                            }
                            ctx.then(BIRNA_DISCARD);
                        })
                        .step(BIRNA_DISCARD, ctx -> {
                            int drawn = ctx.counter();
                            if (drawn > 0) {
                                ctx.addCounter(ctx.self(), -drawn);
                                ctx.chooseUpTo(BIRNA_PICK, drawn);
                            }
                        })
                        .choice(BIRNA_PICK, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Zeal. Order: Draw a card, then Discard a card. Whenever you Discard a card, damage a random enemy
                // unit by 2.
                card(CORAL, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), SkelligeBaseSetCards::drawThenDiscard)
                        .choice(1, EffectContext::hand, (ctx, card) -> ctx.discard(card))
                        .whenever(Reaction.CARD_DISCARDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 2));
                            }
                        })),
                // Deploy: Damage a unit by 2. Whenever you play a Ship, boost it by 1. Whenever you play a Pirate,
                // damage a random enemy unit by 1.
                card(HOLGER_BLACKHAND, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (!ownUnit(ctx, player, unit)) {
                                return;
                            }
                            if (ctx.state().hasCategory(unit, SHIP)) {
                                ctx.boost(unit, 1);
                            }
                            if (ctx.state().hasCategory(unit, PIRATE)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Deploy: Boost self by the base power of the last non-Neutral unit that went to your graveyard this
                // round.
                card(SVANRIGE_TUIRSEACH, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.boost(ctx.self(), ctx.state().def(ctx.counter() - 1).power());
                            }
                        })
                        .roundStart(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.UNIT_DESTROYED, svanrigeRemembers)
                        .wheneverIn(Zone.HAND, Reaction.CARD_DISCARDED, svanrigeRemembers)
                        .wheneverIn(Zone.HAND, Reaction.DECK_CHANGED, svanrigeRemembers)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_DESTROYED, svanrigeRemembers)
                        .wheneverIn(Zone.DECK, Reaction.CARD_DISCARDED, svanrigeRemembers)
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, svanrigeRemembers)),
                // Order: Boost Olaf by twice the amount he is damaged.
                card(OLAF, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            int wound = SkelligeKeywords.damage(ctx.state(), ctx.self());
                            if (wound > 0) {
                                ctx.boost(ctx.self(), 2 * wound);
                            }
                        })),
                // Deploy: Damage an enemy unit by half its power. Bloodthirst 3: Damage an enemy unit and units
                // adjacent to it by half their power instead.
                card(ULFHEDINN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var targets = new ArrayList<Integer>();
                            targets.add(target);
                            if (bloodthirst(ctx, ULFHEDINN_BLOODTHIRST)) {
                                targets.addAll(Board.adjacent(ctx.state(), target));
                            }
                            var halves = targets.stream().map(id -> Abilities.half(ctx.state(), ctx.state().power(id))).toList();
                            for (int i = 0; i < targets.size(); i++) {
                                ctx.damage(targets.get(i), halves.get(i));
                            }
                        })),
                // After you've dealt damage to allied units 9 times, Summon self from your deck to your Ranged row.
                // Zeal. Order: Heal an allied unit and damage another allied unit by the amount Healed. Cooldown: 1
                // (Damage to an allied unit during the controller's turn counts; the counter keeps the tally while
                // she is in the deck.)
                card(CERYS_FEARLESS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_DAMAGED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && ctx.state().activePlayer() == ctx.side()) {
                                ctx.addCounter(ctx.self(), 1);
                                if (ctx.counter() + 1 >= CERYS_WOUNDS) {
                                    ctx.summon(ctx.self(), Row.RANGED);
                                }
                            }
                        })
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, SkelligeKeywords::damaged), (ctx, target) -> {
                            int healed = SkelligeKeywords.damage(ctx.state(), target);
                            ctx.heal(target);
                            ctx.choose(2, healed << CERYS_SHIFT | target);
                        })
                        .choice(2, ctx -> ctx.otherAllyUnits().stream().filter(id -> id != (ctx.memo() & CERYS_MASK)).toList(),
                                (ctx, target) -> ctx.damage(target, ctx.memo() >>> CERYS_SHIFT))),
                // Deploy: Discard the rightmost card in your hand, then your opponent Discards the rightmost card in
                // their hand.
                card(KAMBI, CardScript.builder()
                        .deploy(ctx -> {
                            rightmost(ctx.state(), ctx.side()).ifPresent(ctx::discard);
                            rightmost(ctx.state(), ctx.enemy()).ifPresent(ctx::discard);
                        })),
                // Deploy (Melee): Spawn a Drummond Shieldmaiden on this row. Deploy (Ranged): Spawn a Drummond
                // Queensguard on this row.
                card(CERYS_AN_CRAITE, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            ctx.spawn(row == Row.MELEE ? DRUMMOND_SHIELDMAIDEN : DRUMMOND_QUEENSGUARD, ctx.side(), row);
                        })),
                // Deploy: Give 3 Pirates or Ships in your hand 2 Armor. Order: Damage a unit by 1. Cooldown: 2.
                // Whenever you play a Pirate or Ship next to Crach, it Clashes with the lowest-power enemy unit.
                // (The hand cards are chosen.)
                card(CRACH_AN_CRAITE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, CRACH_ARMORED))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> s.hasCategory(id, PIRATE) || s.hasCategory(id, SHIP)),
                                (ctx, card) -> ctx.gainArmor(card, CRACH_ARMOR))
                        .order(OrderSpec.cooldown(CRACH_COOLDOWN), ctx -> ctx.choose(CRACH_ORDER))
                        .choice(CRACH_ORDER, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (ownUnit(ctx, player, unit) && ctx.adjacent().contains(unit)
                                    && (state.hasCategory(unit, PIRATE) || state.hasCategory(unit, SHIP))) {
                                Board.lowestOne(state, ctx.enemyUnits()).ifPresent(enemy -> SkelligeKeywords.clash(ctx, unit, enemy));
                            }
                        })));
    }

    // ---------------------------------------------------------------- pieces

    /// "Whenever you play a `category`": `ability` runs for a unit of the category the controller plays
    /// onto their side.
    private static ReactionAbility ownPlay(String category, Played ability) {
        return (ctx, player, unit, _) -> {
            if (ownUnit(ctx, player, unit) && ctx.state().hasCategory(unit, category)) {
                ability.run(ctx, unit);
            }
        };
    }

    @FunctionalInterface
    private interface Played {

        void run(EffectContext ctx, int unit);
    }

    /// The controller played `unit` onto their own side.
    private static boolean ownUnit(EffectContext ctx, int player, int unit) {
        return player == ctx.side() && ctx.state().sideOf(unit) == ctx.side();
    }

    private static boolean nonNeutralUnit(GameState state, int id) {
        return Targets.unit(state, id) && state.def(id).faction() != Faction.NEUTRAL;
    }

    private static Row otherRow(Row row) {
        return row == Row.MELEE ? Row.RANGED : Row.MELEE;
    }

    /// "Draw a card, then Discard a card": the choice is step 1 of the script.
    private static void drawThenDiscard(EffectContext ctx) {
        ctx.draw(ctx.side());
        ctx.choose(1);
    }

    /// "Spawn a base copy of self on this row".
    private static void spawnCopyHere(EffectContext ctx) {
        ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(), ctx.row().orElseThrow());
    }

    /// Morkvarg's return: from the graveyard to the controller's melee row, Doomed.
    private static void morkvargRises(EffectContext ctx) {
        ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.MELEE, -1);
        ctx.give(ctx.self(), Status.DOOMED);
    }

    /// Birna Bran asks "Draw a card?" while her deck still holds `needed` cards (the draws queued
    /// before the question included); otherwise she goes on to the discards.
    private static void birnaAsks(EffectContext ctx, int needed) {
        if (ctx.deck().size() >= needed) {
            ctx.ask(BIRNA_ASK);
        } else {
            ctx.then(BIRNA_DISCARD);
        }
    }

    /// The rightmost card of `player`'s hand.
    private static Optional<Integer> rightmost(GameState state, int player) {
        int size = state.zoneSize(player, Zone.HAND);
        return size == 0 ? Optional.empty() : Optional.of(state.cardAt(player, Zone.HAND, size - 1));
    }

    /// Delirium's two offers: a random Skellige Beast and a random Skellige Human of the colour the card
    /// calls for (bronze, gold when Doomed), neither from the controller's starting deck.
    private static List<CardDef> deliriumOffers(EffectContext ctx, CardCatalog catalog) {
        var state = ctx.state();
        boolean doomed = state.doomedOffBoard(ctx.self()) || state.hasStatus(ctx.self(), Status.DOOMED);
        var inDeck = new HashSet<Integer>();
        ctx.startingDeck(ctx.side()).forEach(id -> inDeck.add(state.def(id).id()));
        Predicate<CardDef> pool = Sources.faction(Faction.SKELLIGE).and(Sources.unit())
                .and(doomed ? Sources.gold() : Sources.bronze()).and(def -> !inDeck.contains(def.id()));
        var offers = new ArrayList<CardDef>();
        for (var category : List.of(BEAST, HUMAN)) {
            var candidates = catalog.creatable().stream().filter(pool.and(Sources.category(category))).toList();
            ctx.random(candidates.stream().map(CardDef::id).toList()).ifPresent(id -> offers.add(catalog.require(id)));
        }
        return offers;
    }
}
