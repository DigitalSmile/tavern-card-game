package io.github.digitalsmile.tavern.rules.fixture;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;

/// Synthetic scripted cards for effect engine tests; ids 500… so they never clash with `TestCards`.
public final class TestScripts {

    /// Unit 4: Deploy: damage an enemy unit by 3.
    public static final CardDef STRIKER = unit(500, 4);
    /// Unit 2: Deathwish: boost every allied unit by 1.
    public static final CardDef MARTYR = unit(501, 2);
    /// Unit 3: Order (once): damage an enemy unit by 1.
    public static final CardDef BALLISTA = unit(502, 3);
    /// Unit 3: Zeal. Order (charges 2): boost self by 1.
    public static final CardDef ZEALOT = unit(503, 3);
    /// Unit 3: Order (cooldown 1, melee only): boost self by 2.
    public static final CardDef DRILLER = unit(504, 3);
    /// Special: damage a unit (either side) by 5.
    public static final CardDef THUNDER = special(505);
    /// Unit 2: Deploy: spawn a [#TOKEN] on this row.
    public static final CardDef SUMMONER = unit(506, 2);
    /// Token unit 1, Doomed.
    public static final CardDef TOKEN = unit(507, 1);
    /// Unit 5: Shield.
    public static final CardDef GUARD = unit(508, 5);
    /// Unit 1: Deploy: damage every enemy unit by 2 (no choice).
    public static final CardDef BOMBER = unit(509, 1);
    /// Unit 2: Deathwish: damage an enemy unit by 2 (the dying unit's controller chooses).
    public static final CardDef AVENGER = unit(510, 2);
    /// Unit 2: Deploy: move an enemy unit to the other row.
    public static final CardDef SCOUT = unit(511, 2);
    /// Special without a script: never playable.
    public static final CardDef UNSCRIPTED_SPECIAL = special(512);
    /// Special: give an enemy unit Bleeding (2).
    public static final CardDef LEECH = special(520);
    /// Unit 3: at the end of your turn, boost self by 1.
    public static final CardDef GROWER = unit(521, 3);
    /// Unit 2: Timer 2: draw a card.
    public static final CardDef HOURGLASS = unit(522, 2);
    /// Special: give a unit Veil.
    public static final CardDef VEILER = special(523);
    /// Unit 4: Resilience.
    public static final CardDef STALWART = unit(524, 4);
    /// Unit 3: Disloyal. Deploy: boost an allied unit by 2.
    public static final CardDef DEFECTOR = unit(525, 3);
    /// Unit 2: Deploy: summon all copies of self from your deck to this row.
    public static final CardDef CALLER = unit(526, 2);
    /// Unit 2: when summoned, boost self by 3.
    public static final CardDef RESERVIST = unit(527, 2);
    /// Special: damage up to 2 enemy units by 1.
    public static final CardDef VOLLEY = special(528);
    /// Special: purify a unit.
    public static final CardDef CLEANSER = special(529);
    /// Special: heal a unit.
    public static final CardDef MENDER = special(530);
    /// Unit 3: at the end of your turn, damage an enemy unit by 1 (a choice at turn end).
    public static final CardDef SNIPER = unit(531, 3);
    /// Special: give an allied unit Vitality (2).
    public static final CardDef TONIC = special(532);
    /// Leader ability: Order: boost an allied unit by 2. Charges: 2.
    public static final CardDef COMMANDER = TestCards.leader(540, Faction.NORTHERN_REALMS, 15);
    /// Stratagem: Order: boost an allied unit by 5.
    public static final CardDef ADVANTAGE = TestCards.card(541, Faction.NEUTRAL, CardType.STRATAGEM, CardColor.GOLD, 0, 0);
    /// Unit 3: whenever you play a unit, boost self by 1.
    public static final CardDef CHEERLEADER = unit(542, 3);
    /// Unit 2: whenever this unit is boosted, damage a random enemy unit by 1.
    public static final CardDef SPARK = unit(543, 2);
    /// Unit 3: Shield. Whenever this unit loses its Shield, boost self by 2.
    public static final CardDef BULWARK = unit(544, 3);
    /// Unit 2: whenever you use an order, boost self by 1.
    public static final CardDef DRUMMER = unit(545, 2);
    /// Special: play a unit from your deck.
    public static final CardDef DECREE = special(546);
    /// Unit 2: Zeal. Order: shuffle self into your deck.
    public static final CardDef DESERTER = unit(547, 2);
    /// Unit 3: Deploy: Poison an enemy unit.
    public static final CardDef VIPER = unit(550, 3);
    /// Unit 5: Immunity.
    public static final CardDef UNTOUCHABLE = unit(551, 5);
    /// Unit 2: Deploy: Seize an enemy unit.
    public static final CardDef KIDNAPPER = unit(552, 2);
    /// Unit 4: Deploy: damage an enemy unit by 3. Deathblow: damage the unit right of it by 1 and
    /// boost self by the excess damage.
    public static final CardDef BUTCHER = unit(553, 4);
    /// Unit 6: Order: Duel an enemy unit.
    public static final CardDef DUELIST = unit(554, 6);
    /// Unit 2: Zeal. Order (charges 1): boost self by 1. Deploy: gain 2 charges.
    public static final CardDef QUARTERMASTER = unit(555, 2);
    /// Unit 4: Grace 6: boost adjacent units by 1. Grace 8: gain a Shield.
    public static final CardDef ASPIRANT = unit(556, 4);
    /// Unit 3, armor 2: Exposed: boost self by 4.
    public static final CardDef TURTLE = armored(557, 3, 2);
    /// Special: banish a unit in the graveyard ("Banish it").
    public static final CardDef GRAVEDIGGER = special(558);
    /// Special: Create and play a unit.
    public static final CardDef CONJURER = special(560);
    /// Unit 2: Deploy: Create and play a 1-power copy of another unit from your starting deck.
    public static final CardDef COPYIST = unit(561, 2);
    /// Special: Create and play Thunder (the only candidate).
    public static final CardDef STORMCALLER = special(562);
    /// Special: damage all units on a row by 1.
    public static final CardDef SQUALL = special(563);
    /// Artifact: Deploy: boost an allied unit by 2. Order: boost an allied unit by 1.
    public static final CardDef TRINKET = TestCards.artifact(570);
    /// Special: play a unit from your hand.
    public static final CardDef RECALLER = special(571);
    /// Special: play a unit from either graveyard.
    public static final CardDef NECROMANCER = special(572);
    /// Special: reduce the cooldown of an allied unit by 2.
    public static final CardDef WRENCH = special(573);
    /// Special: create Thunder in your hand and shuffle a created Zealot into your deck.
    public static final CardDef SCRIBE = special(574);
    /// Special: transform an enemy unit into a Token.
    public static final CardDef ALCHEMIST = special(575);
    /// Unit 2: Deploy (Initiative): boost self by 3.
    public static final CardDef INITIATE = unit(576, 2);
    /// Special: Frost on an enemy row for 2 turns.
    public static final CardDef FROSTER = special(580);
    /// Unit 3: at the start of your turn, boost self by 1.
    public static final CardDef SENTRY = unit(581, 3);
    /// Unit 2: Echo-like: at the start of the round, while in your graveyard, move self to the top of
    /// your deck and give it Doomed.
    public static final CardDef ECHOER = unit(582, 2);
    /// Unit 2: at the start of the game, create a copy of self at the bottom of your deck.
    public static final CardDef PIONEER = unit(583, 2);
    /// Unit 1: when you play a unit, Summon self from your hand to the left of it.
    public static final CardDef SQUIRE = unit(584, 1);
    /// Unit 3: Flanking. At the end of your turn, boost self by 1.
    public static final CardDef FLANKER = unit(585, 3);
    /// Special: choose an allied unit, then another; they swap places.
    public static final CardDef SHUFFLER = special(586);
    /// Unit 2: Deploy: damage an enemy unit by 2; then, if it is left at 1 power, spawn a 1-power
    /// Locked copy of it right of self.
    public static final CardDef HUNTER = unit(587, 2);
    /// Special: move a card from your hand to the top of your deck.
    public static final CardDef STACKER = special(588);
    /// Unit 3: when moved to the top of your deck, boost self by 2.
    public static final CardDef LOOKOUT = unit(589, 3);
    /// Special: split 3 damage randomly between enemy units.
    public static final CardDef SPLITTER = special(590);
    /// Unit 2: Timer 3: boost self by 5. Deploy: set the timer to 1.
    public static final CardDef TICKER = unit(591, 2);
    /// Unit 2: whenever an adjacent unit's cooldown goes down, boost self by as much.
    public static final CardDef WATCHER = unit(592, 2);
    /// Special: trigger the end of turn ability of an allied unit.
    public static final CardDef PROMPTER = special(593);
    /// Special: reveal the top card of the opponent's deck and banish it.
    public static final CardDef BANISHER = special(594);
    /// Special: create and play a Grower with a Shield.
    public static final CardDef SHIELDSMITH = special(595);
    /// Special: choose an enemy unit, then damage an adjacent enemy unit by its power.
    public static final CardDef REDHAZE = special(596);
    /// Leader ability: at the start of the game, every unit in the starting deck gets 1 armor.
    public static final CardDef ARMORER = TestCards.leader(597, Faction.NORTHERN_REALMS, 15);

    public static final CardScripts SCRIPTS = CardScripts.of(Map.ofEntries(
            Map.entry(STRIKER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 3))
                    .build()),
            Map.entry(MARTYR.id(), CardScript.builder()
                    .deathwish(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 1)))
                    .build()),
            Map.entry(BALLISTA.id(), CardScript.builder()
                    .order(OrderSpec.once(), ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 1))
                    .build()),
            Map.entry(ZEALOT.id(), CardScript.builder()
                    .statuses(Status.ZEAL)
                    .order(OrderSpec.charges(2), ctx -> ctx.boost(ctx.self(), 1))
                    .build()),
            Map.entry(DRILLER.id(), CardScript.builder()
                    .order(OrderSpec.cooldown(1), (state, self) -> state.zoneOf(self) == Row.MELEE.zone(),
                            ctx -> ctx.boost(ctx.self(), 2))
                    .build()),
            Map.entry(THUNDER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allUnits(), (ctx, target) -> ctx.damage(target, 5))
                    .build()),
            Map.entry(SUMMONER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.row().ifPresent(row -> ctx.spawn(TOKEN.id(), ctx.side(), row)))
                    .build()),
            Map.entry(TOKEN.id(), CardScript.builder().statuses(Status.DOOMED).build()),
            Map.entry(GUARD.id(), CardScript.builder().statuses(Status.SHIELD).build()),
            Map.entry(BOMBER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 2)))
                    .build()),
            Map.entry(AVENGER.id(), CardScript.builder()
                    .deathwish(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 2))
                    .build()),
            Map.entry(SCOUT.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) ->
                            ctx.state().zoneOf(target).row().ifPresent(row -> ctx.move(target, row.other())))
                    .build()),
            Map.entry(LEECH.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.giveBleeding(target, 2))
                    .build()),
            Map.entry(GROWER.id(), CardScript.builder().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build()),
            Map.entry(HOURGLASS.id(), CardScript.builder().timer(2, ctx -> ctx.draw(ctx.side())).build()),
            Map.entry(VEILER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allUnits(), (ctx, target) -> ctx.give(target, Status.VEIL))
                    .build()),
            Map.entry(STALWART.id(), CardScript.builder().statuses(Status.RESILIENCE).build()),
            Map.entry(DEFECTOR.id(), CardScript.builder()
                    .disloyal()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.boost(target, 2))
                    .build()),
            Map.entry(CALLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.deck().stream()
                            .filter(id -> ctx.state().def(id).id() == ctx.state().def(ctx.self()).id())
                            .forEach(id -> ctx.summon(id, ctx.row().orElseThrow())))
                    .build()),
            Map.entry(RESERVIST.id(), CardScript.builder().summoned(ctx -> ctx.boost(ctx.self(), 3)).build()),
            Map.entry(VOLLEY.id(), CardScript.builder()
                    .deploy(ctx -> ctx.chooseUpTo(1, 2))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 1))
                    .build()),
            Map.entry(CLEANSER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allUnits(), (ctx, target) -> ctx.purify(target))
                    .build()),
            Map.entry(MENDER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allUnits(), (ctx, target) -> ctx.heal(target))
                    .build()),
            Map.entry(SNIPER.id(), CardScript.builder()
                    .turnEnd(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 1))
                    .build()),
            Map.entry(TONIC.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.giveVitality(target, 2))
                    .build()),
            Map.entry(COMMANDER.id(), CardScript.builder()
                    .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.boost(target, 2))
                    .build()),
            Map.entry(ADVANTAGE.id(), CardScript.builder()
                    .order(OrderSpec.once(), ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.boost(target, 5))
                    .build()),
            Map.entry(CHEERLEADER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_PLAYED, (ctx, player, _, _) -> {
                        if (player == ctx.side()) {
                            ctx.boost(ctx.self(), 1);
                        }
                    })
                    .build()),
            Map.entry(SPARK.id(), CardScript.builder()
                    .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                        if (subject == ctx.self()) {
                            ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                        }
                    })
                    .build()),
            Map.entry(BULWARK.id(), CardScript.builder()
                    .statuses(Status.SHIELD)
                    .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                        if (subject == ctx.self()) {
                            ctx.boost(ctx.self(), 2);
                        }
                    })
                    .build()),
            Map.entry(DRUMMER.id(), CardScript.builder()
                    .whenever(Reaction.ORDER_USED, (ctx, player, _, _) -> {
                        if (player == ctx.side()) {
                            ctx.boost(ctx.self(), 1);
                        }
                    })
                    .build()),
            Map.entry(DECREE.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.deck().stream()
                            .filter(id -> ctx.state().def(id).type() == CardType.UNIT).toList(),
                            (ctx, target) -> ctx.playFromDeck(target))
                    .build()),
            Map.entry(DESERTER.id(), CardScript.builder()
                    .statuses(Status.ZEAL)
                    .order(OrderSpec.once(), ctx -> ctx.shuffleIntoDeck(ctx.self()))
                    .build()),
            Map.entry(VIPER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.poison(target))
                    .build()),
            Map.entry(UNTOUCHABLE.id(), CardScript.builder()
                    .statuses(Status.IMMUNITY)
                    .build()),
            Map.entry(KIDNAPPER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.seize(target))
                    .build()),
            Map.entry(BUTCHER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 3))
                    .deathblow((ctx, kill) -> {
                        kill.rightUnit().ifPresent(right -> ctx.damage(right, 1));
                        ctx.boost(ctx.self(), kill.excess());
                    })
                    .build()),
            Map.entry(DUELIST.id(), CardScript.builder()
                    .order(OrderSpec.once(), ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.duel(target))
                    .build()),
            Map.entry(QUARTERMASTER.id(), CardScript.builder()
                    .statuses(Status.ZEAL)
                    .deploy(ctx -> ctx.gainCharges(ctx.self(), 2))
                    .order(OrderSpec.charges(1), ctx -> ctx.boost(ctx.self(), 1))
                    .build()),
            Map.entry(ASPIRANT.id(), CardScript.builder()
                    .grace(6, ctx -> ctx.adjacent().forEach(id -> ctx.boost(id, 1)))
                    .grace(8, ctx -> ctx.give(ctx.self(), Status.SHIELD))
                    .build()),
            Map.entry(TURTLE.id(), CardScript.builder()
                    .exposed(ctx -> ctx.boost(ctx.self(), 4))
                    .build()),
            Map.entry(CONJURER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.create(1))
                    .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                            .filter(def -> def.type() == CardType.UNIT).toList(), (ctx, cardId) -> ctx.createAndPlay(cardId))
                    .build()),
            Map.entry(COPYIST.id(), CardScript.builder()
                    .deploy(ctx -> ctx.create(1))
                    .creation(1, (ctx, _) -> ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> id != ctx.self() && ctx.state().def(id).type() == CardType.UNIT)
                                    .map(id -> ctx.state().def(id)).toList(),
                            (ctx, cardId) -> ctx.createAndPlay(cardId, 1))
                    .build()),
            Map.entry(STORMCALLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.create(1))
                    .creation(1, (ctx, catalog) -> List.of(catalog.require(THUNDER.id())),
                            (ctx, cardId) -> ctx.createAndPlay(cardId))
                    .build()),
            Map.entry(TRINKET.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .order(OrderSpec.once(), ctx -> ctx.choose(2))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.boost(target, 2))
                    .choice(2, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.boost(target, 1))
                    .build()),
            Map.entry(RECALLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.hand().stream().filter(id -> ctx.state().def(id).type() == CardType.UNIT).toList(),
                            (ctx, target) -> ctx.playFromHand(target))
                    .build()),
            Map.entry(NECROMANCER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> {
                        var ids = new ArrayList<Integer>();
                        for (int side = 0; side < 2; side++) {
                            for (int id : ctx.state().cards(side, Zone.GRAVEYARD)) {
                                if (ctx.state().def(id).type() == CardType.UNIT) {
                                    ids.add(id);
                                }
                            }
                        }
                        return ids;
                    }, (ctx, target) -> ctx.playFromGraveyard(target))
                    .build()),
            Map.entry(WRENCH.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.reduceCooldown(target, 2))
                    .build()),
            Map.entry(SCRIBE.id(), CardScript.builder()
                    .deploy(ctx -> {
                        ctx.createInHand(THUNDER.id());
                        ctx.createInDeck(ZEALOT.id());
                    })
                    .build()),
            Map.entry(ALCHEMIST.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.transform(target, TOKEN.id()))
                    .build()),
            Map.entry(INITIATE.id(), CardScript.builder()
                    .deploy(ctx -> {
                        if (!ctx.state().orderUsed()) {
                            ctx.boost(ctx.self(), 3);
                        }
                    })
                    .build()),
            Map.entry(SQUALL.id(), CardScript.builder()
                    .deploy(ctx -> ctx.chooseRow(1))
                    .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 1)))
                    .build()),
            Map.entry(FROSTER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.chooseRow(1))
                    .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> ctx.spawnRowEffect(row, RowEffect.FROST, 2))
                    .build()),
            Map.entry(SENTRY.id(), CardScript.builder().turnStart(ctx -> ctx.boost(ctx.self(), 1)).build()),
            Map.entry(ECHOER.id(), CardScript.builder()
                    .roundStart(ctx -> {
                        if (ctx.zone() == Zone.GRAVEYARD) {
                            ctx.putOnTop(ctx.self());
                            ctx.give(ctx.self(), Status.DOOMED);
                        }
                    })
                    .build()),
            Map.entry(PIONEER.id(), CardScript.builder()
                    .gameStart(ctx -> ctx.createInDeck(PIONEER.id(), ctx.side(), DeckPosition.BOTTOM))
                    .build()),
            Map.entry(SQUIRE.id(), CardScript.builder()
                    .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                        if (player == ctx.side() && ctx.state().zoneOf(subject).isRow()) {
                            ctx.summonFrom(ctx.self(), Zone.HAND, ctx.state().zoneOf(subject).row().orElseThrow(),
                                    ctx.state().indexOf(subject));
                        }
                    })
                    .build()),
            Map.entry(FLANKER.id(), CardScript.builder().flanking().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build()),
            Map.entry(SHUFFLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, first) -> ctx.choose(2, first))
                    .choice(2, ctx -> ctx.allyUnits().stream().filter(id -> id != ctx.memo()).toList(),
                            (ctx, second) -> ctx.swap(ctx.memo(), second))
                    .build()),
            Map.entry(HUNTER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> {
                        ctx.damage(target, 2);
                        ctx.then(1, target);
                    })
                    .step(1, ctx -> {
                        int target = ctx.memo();
                        if (ctx.state().zoneOf(target).isRow() && ctx.state().power(target) == 1) {
                            ctx.spawnAt(ctx.state().def(target).id(), ctx.side(), ctx.row().orElseThrow(),
                                    ctx.state().indexOf(ctx.self()) + 1, 1, Status.LOCK);
                        }
                    })
                    .build()),
            Map.entry(STACKER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.hand(), (ctx, target) -> ctx.putOnTop(target))
                    .build()),
            Map.entry(LOOKOUT.id(), CardScript.builder().topOfDeck(ctx -> ctx.boost(ctx.self(), 2)).build()),
            Map.entry(SPLITTER.id(), CardScript.builder().deploy(ctx -> ctx.splitDamage(ctx.enemy(), 3)).build()),
            Map.entry(TICKER.id(), CardScript.builder()
                    .timer(3, ctx -> ctx.boost(ctx.self(), 5))
                    .deploy(ctx -> ctx.setTimer(ctx.self(), 1))
                    .build()),
            Map.entry(WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.COOLDOWN_REDUCED, (ctx, _, subject, amount) -> {
                        if (ctx.adjacent().contains(subject)) {
                            ctx.boost(ctx.self(), amount);
                        }
                    })
                    .build()),
            Map.entry(PROMPTER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.allyUnits(), (ctx, target) -> ctx.triggerTurnEnd(target))
                    .build()),
            Map.entry(BANISHER.id(), CardScript.builder()
                    .deploy(ctx -> {
                        int size = ctx.state().zoneSize(ctx.enemy(), Zone.DECK);
                        if (size > 0) {
                            int top = ctx.state().cardAt(ctx.enemy(), Zone.DECK, size - 1);
                            ctx.reveal(top);
                            ctx.banish(top);
                        }
                    })
                    .build()),
            Map.entry(SHIELDSMITH.id(), CardScript.builder()
                    .deploy(ctx -> ctx.createAndPlay(GROWER.id(), -1, Status.SHIELD))
                    .build()),
            Map.entry(REDHAZE.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, first) -> ctx.choose(2, first))
                    .choice(2, ctx -> Board.adjacent(ctx.state(), ctx.memo()),
                            (ctx, target) -> ctx.damage(target, ctx.state().power(ctx.memo())))
                    .build()),
            Map.entry(ARMORER.id(), CardScript.builder()
                    .gameStart(ctx -> ctx.startingDeck(ctx.side()).forEach(id -> ctx.gainArmor(id, 1)))
                    .build()),
            Map.entry(GRAVEDIGGER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.GRAVEYARD)).boxed().toList(),
                            (ctx, target) -> ctx.banish(target))
                    .build())));

    public static final CardCatalog CATALOG = CardCatalog.of(List.of(STRIKER, MARTYR, BALLISTA, ZEALOT, DRILLER,
            THUNDER, SUMMONER, TOKEN, GUARD, BOMBER, AVENGER, SCOUT, UNSCRIPTED_SPECIAL, LEECH, GROWER, HOURGLASS,
            VEILER, STALWART, DEFECTOR, CALLER, RESERVIST, VOLLEY, CLEANSER, MENDER, SNIPER, TONIC, COMMANDER, ADVANTAGE,
            CHEERLEADER, SPARK, BULWARK, DRUMMER, DECREE, DESERTER, VIPER, UNTOUCHABLE, KIDNAPPER, BUTCHER, DUELIST,
            QUARTERMASTER, ASPIRANT, TURTLE, GRAVEDIGGER, CONJURER, COPYIST, STORMCALLER, SQUALL, TRINKET, RECALLER, NECROMANCER, WRENCH, SCRIBE, ALCHEMIST, INITIATE,
            FROSTER, SENTRY, ECHOER, PIONEER, SQUIRE, FLANKER, SHUFFLER, HUNTER, STACKER, LOOKOUT, SPLITTER, TICKER,
            WATCHER, PROMPTER, BANISHER, SHIELDSMITH, REDHAZE, ARMORER));

    private TestScripts() {
    }

    public static Engine engine() {
        return new Engine(SCRIPTS, CATALOG);
    }

    private static CardDef armored(int id, int power, int armor) {
        return new CardDef(id, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, power, armor, 4,
                List.of(), Set.of(), id, false, true);
    }
}
