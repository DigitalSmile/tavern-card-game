package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Leaders;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ZOLTAN_SCOUNDREL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.CRUSHING_TRAP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.INCINERATING_TRAP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.MAHAKAM_HORN;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.PITFALL_TRAP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelAmbushCards.SERPENT_TRAP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.ZOLTAN_CHIVAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCrimsonCurseCards.TREANT_MANTIS_STALK;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelIronJudgmentCards.ZOLTAN_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.AMBUSH_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.TRAP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.adjacentUnits;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.trap;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ELF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.CARGO;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;

/// The Scoia'tael cards of the Uroboros set: Telianyn's Bandits and their Traps, Mahakam Pass and Eudora
/// Breckenriggs. Cargo, which The Heist Spawns, is in [ScoiataelTokenCards]. Each entry quotes the card text it
/// implements.
public final class ScoiataelUroborosCards {

    public static final int TELIANYN_AEP_COLLEN = 203218;
    public static final int THE_HEIST = 203219;
    public static final int BACKUP_PLAN = 203220;
    public static final int TRICKSTER = 203221;
    public static final int ANGUS_BRI_CRI = 203251;
    public static final int RIORDAIN = 203252;
    public static final int DECEPTION = 203253;
    public static final int STICKY_SITUATION = 203254;
    public static final int HOSTAGE_TAKER = 203255;
    public static final int TRAPMAKER = 203256;
    public static final int MAHAKAM_PASS = 203279;
    public static final int EUDORA_BRECKENRIGGS = 203280;

    /// Every Trap card of the dump (`ScoiataelUroborosCardsTest` checks it): what Hostage Taker counts among the
    /// card ids played this round.
    static final Set<Integer> TRAPS = Set.of(SERPENT_TRAP, INCINERATING_TRAP, PITFALL_TRAP, CRUSHING_TRAP,
            MAHAKAM_HORN, TREANT_MANTIS_STALK, DECEPTION, STICKY_SITUATION);
    /// "Each Zoltan in your starting deck": the cards named Zoltan.
    private static final Set<Integer> ZOLTANS = Set.of(ZOLTAN_CHIVAY, ZOLTAN_WARRIOR, ZOLTAN_SCOUNDREL);
    private static final String DWARF = "Dwarf";
    private static final String DEPLOY = "deploy";
    private static final int TELIANYN_PROVISION = 9;
    private static final int HEIST_CARGOS = 3;
    private static final int BACKUP_DAMAGE = 2;
    private static final int ANGUS_TRAPS = 4;
    private static final int DECEPTION_TIMER = 3;
    private static final int DECEPTION_AMBUSH = 3;
    private static final int DECEPTION_SPRING = 2;
    private static final int STICKY_TRIGGER_POWER = 4;
    private static final int STICKY_ADJACENT = 2;
    private static final int STICKY_SPRING = 6;
    private static final int TRAPMAKER_BOOST = 3;
    private static final int PASS_ARMOR = 4;
    /// A card's own target question.
    private static final int TARGET_STEP = 3;
    /// A second question: Telianyn's Order, Riordain's Trap.
    private static final int SECOND_STEP = 4;
    /// A "then" continuation.
    private static final int THEN_STEP = 5;
    /// A Create question.
    private static final int CREATE_STEP = 6;

    private ScoiataelUroborosCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specialsAndArtifacts(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specialsAndArtifacts() {
        return List.of(
                // Echo. Spawn 3 Cargos on an allied row.
                card(THE_HEIST, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.chooseRow(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var ref = RowRef.of(code);
                            for (int i = 0; i < HEIST_CARGOS; i++) {
                                ctx.spawn(CARGO, ref.side(), ref.row());
                            }
                        })),
                // Damage the last unit played by your opponent by 2 and Create a bronze Scoia'tael Elf with a Deploy
                // ability that was not in your starting deck. ([#lastPlayedEnemyUnit].)
                card(BACKUP_PLAN, CardScript.builder()
                        .deploy(ctx -> {
                            lastPlayedEnemyUnit(ctx).ifPresent(unit -> ctx.damage(unit, BACKUP_DAMAGE));
                            ctx.create(CREATE_STEP);
                        })
                        .creation(CREATE_STEP, (ctx, catalog) -> {
                            var inDeck = ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id).id()).toList();
                            return catalog.creatable().stream()
                                    .filter(Sources.bronze().and(Sources.unit()).and(Sources.faction(Faction.SCOIATAEL))
                                            .and(Sources.category(ELF)).and(Sources.keyword(DEPLOY)))
                                    .filter(def -> !inDeck.contains(def.id()))
                                    .toList();
                        }, EffectContext::createAndPlay)),
                // Ambush (Timer 3): Spawn 3 Elven Deadeyes on this row. Spring: Spawn 2 Elven Deadeyes on this row.
                card(DECEPTION, trap(ctx -> spawnDeadeyes(ctx, DECEPTION_AMBUSH), ctx -> spawnDeadeyes(ctx, DECEPTION_SPRING))
                        .timer(DECEPTION_TIMER, ctx -> {
                            if (ctx.faceDown()) {
                                ctx.flip(AMBUSH_STEP);
                            }
                        })),
                // Ambush: When your opponent plays a unit with 4 or less power, flip self. At the end of your turn,
                // boost adjacent units by [2]. When your opponent passes while this card is face-up, Lock self. Spring:
                // Boost a unit in your hand by [6], then Lock self. Whenever your opponent passes, decrease the boost
                // values by 1. (The counter keeps the opponent's passes; the boosts end at 0. Face down, it boosts
                // nothing.)
                card(STICKY_SITUATION, trap(_ -> {
                }, ctx -> {
                    ctx.choose(TARGET_STEP);
                    ctx.give(ctx.self(), Status.LOCK);
                })
                        .choice(TARGET_STEP, ctx -> Board.handUnits(ctx.state(), ctx.side()),
                                (ctx, unit) -> boostBy(ctx, unit, stickyValue(ctx, STICKY_SPRING)))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy() && ctx.state().zoneOf(unit).isRow()
                                    && ctx.state().power(unit) <= STICKY_TRIGGER_POWER && ctx.faceDown()) {
                                ctx.flip(AMBUSH_STEP);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (!ctx.faceDown()) {
                                adjacentUnits(ctx.state(), ctx.self())
                                        .forEach(unit -> boostBy(ctx, unit, stickyValue(ctx, STICKY_ADJACENT)));
                            }
                        })
                        .whenever(Reaction.PLAYER_PASSED, (ctx, player, _, _) -> {
                            if (player != ctx.enemy()) {
                                return;
                            }
                            if (!ctx.faceDown()) {
                                ctx.give(ctx.self(), Status.LOCK);
                            }
                            ctx.addCounter(ctx.self(), 1);
                        })),
                // Resilience. Deploy: Create a Scoia'tael Dwarf and give it 4 Armor. Order: Spawn and play Tempering.
                // (The Armor once the Dwarf is played.)
                card(MAHAKAM_PASS, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.create(CREATE_STEP))
                        .creation(CREATE_STEP, Sources.catalog(Sources.unit().and(Sources.faction(Faction.SCOIATAEL))
                                .and(Sources.category(DWARF))), (ctx, dwarf) -> {
                            int created = Leaders.nextInstance(ctx);
                            ctx.createAndPlay(dwarf);
                            ctx.then(THEN_STEP, created);
                        })
                        .step(THEN_STEP, ctx -> {
                            if (ctx.memo() < ctx.state().instanceCount() && ctx.state().zoneOf(ctx.memo()).isRow()) {
                                ctx.gainArmor(ctx.memo(), PASS_ARMOR);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(TEMPERING))));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy: Move the last played enemy unit to the other row and Infuse it with "Whenever your opponent
                // plays an Elf, damage self by 1". ([#lastPlayedEnemyUnit].)
                card(TRICKSTER, CardScript.builder()
                        .deploy(ctx -> lastPlayedEnemyUnit(ctx).ifPresent(unit -> {
                            ScoiataelStarterCards.moveToOtherRow(ctx, unit);
                            ctx.infuse(unit, Infusions.ELVEN_TRICK);
                        }))),
                // Deploy: Seize an enemy unit with 0 or less power, then transform the Seized unit into an Elven
                // Deadeye without changing its power. The maximum power is increased by 1 for each Trap you played this
                // round. (Its power when it is transformed; nothing if the Seize failed.)
                card(HOSTAGE_TAKER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> ctx.enemyUnits().stream()
                                .filter(id -> ctx.state().power(id) <= trapsPlayedThisRound(ctx)).toList(), (ctx, unit) -> {
                            ctx.seize(unit);
                            ctx.then(THEN_STEP, unit);
                        })
                        .step(THEN_STEP, ctx -> {
                            var state = ctx.state();
                            int unit = ctx.memo();
                            if (Board.isOnBoard(state, unit) && state.sideOf(unit) == ctx.side()) {
                                int power = state.power(unit);
                                ctx.transform(unit, ELVEN_DEADEYE);
                                ctx.setPower(unit, power);
                            }
                        })),
                // Deploy: Boost self by 3 for each face-down allied Trap.
                card(TRAPMAKER, CardScript.builder()
                        .deploy(ctx -> {
                            var state = ctx.state();
                            long traps = Board.cards(state, ctx.side()).stream()
                                    .filter(id -> state.faceDown(id) && state.hasCategory(id, TRAP)).count();
                            boostBy(ctx, ctx.self(), TRAPMAKER_BOOST * (int) traps);
                        })));
    }

    private static List<ScriptedCard> golds() {
        ReactionAbility angus = (ctx, player, unit, _) -> {
            var state = ctx.state();
            if (player == ctx.side() && ctx.counter() > 0 && state.def(unit).id() == ELVEN_DEADEYE
                    && state.zoneOf(unit).isRow() && state.sideOf(unit) == ctx.side()) {
                ctx.boost(unit, ctx.counter());
            }
        };
        return List.of(
                // Deploy: Shuffle an allied unit with a provision cost of 9 or less into your deck, then play the top Elf
                // with a Deploy ability from your deck. Order: Spawn and play Backup Plan. If this unit is Doomed, damage
                // an enemy unit by the number of Doomed units you control instead.
                card(TELIANYN_AEP_COLLEN, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(TARGET_STEP);
                            ctx.then(THEN_STEP);
                        })
                        .choice(TARGET_STEP, ctx -> ctx.otherAllyUnits().stream()
                                        .filter(id -> ctx.state().def(id).provision() <= TELIANYN_PROVISION).toList(),
                                EffectContext::shuffleIntoDeck)
                        .step(THEN_STEP, ctx -> Targets.topOfDeck(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
                                        && s.hasCategory(id, ELF) && s.def(id).keywords().contains(DEPLOY))
                                .ifPresent(ctx::playFromDeck))
                        .order(OrderSpec.once(), ctx -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.DOOMED)) {
                                ctx.choose(SECOND_STEP);
                            } else {
                                ctx.createAndPlay(BACKUP_PLAN);
                            }
                        })
                        .choice(SECOND_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target,
                                (int) ctx.allyUnits().stream().filter(id -> ctx.state().hasStatus(id, Status.DOOMED)).count()))),
                // Deploy: For the rest of the game, whenever an Elven Deadeye enters your side of the battlefield, boost
                // it by 1. If your starting deck has at least 4 unique Traps, this card starts in your hand. (Played or
                // Spawned there. The counter keeps the Deploys, each adding 1; the card reacts from wherever it is but
                // banished. It starts on top of the deck, so it is drawn first.)
                card(ANGUS_BRI_CRI, forTheRestOfTheGame(forTheRestOfTheGame(CardScript.builder(), Reaction.UNIT_PLAYED,
                        angus), Reaction.UNIT_SPAWNED, angus)
                        .deploy(ctx -> ctx.addCounter(ctx.self(), 1))
                        .startPlacement(ctx -> {
                            long traps = ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id))
                                    .filter(def -> def.categories().contains(TRAP)).map(def -> def.id()).distinct().count();
                            if (traps >= ANGUS_TRAPS) {
                                ctx.putOnTop(ctx.self());
                            }
                        })),
                // Deploy: If played adjacent to at least one: Trap - Play an Elf from your deck. Elf - Play a Trap from
                // your deck. (Its neighbours on the row when it lands, artifacts too; both when both are there.)
                card(RIORDAIN, CardScript.builder()
                        .deploy(ctx -> {
                            var state = ctx.state();
                            var neighbours = neighbours(state, ctx.self());
                            if (neighbours.stream().anyMatch(id -> state.hasCategory(id, TRAP))) {
                                ctx.choose(TARGET_STEP);
                            }
                            if (neighbours.stream().anyMatch(id -> Targets.unit(state, id) && state.hasCategory(id, ELF))) {
                                ctx.choose(SECOND_STEP);
                            }
                        })
                        .choice(TARGET_STEP, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.hasCategory(id, ELF)),
                                EffectContext::playFromDeck)
                        .choice(SECOND_STEP, ctx -> Targets.deck(ctx, ScoiataelAmbushCards::trapCard),
                                EffectContext::playFromDeck)),
                // At the start of the game, Infuse a random Zoltan in your deck with "When this card appears on the
                // battlefield, Spawn Eudora Breckenriggs to the right of self and boost her by 1 for each Zoltan in your
                // starting deck", then Banish self. (Zoltan Chivay, Zoltan: Warrior, Zoltan: Scoundrel; Played or
                // Summoned: [#eudoraAppears].)
                card(EUDORA_BRECKENRIGGS, CardScript.builder()
                        .gameStart(ctx -> {
                            ctx.random(Targets.deck(ctx, (s, id) -> ZOLTANS.contains(s.def(id).id())))
                                    .ifPresent(zoltan -> ctx.infuse(zoltan, Infusions.EUDORA));
                            ctx.banish(ctx.self());
                        })));
    }

    /// Eudora's infusion on a Zoltan that appears on the battlefield: she is Spawned to its right with her power
    /// raised by the Zoltans of its controller's starting deck (the Eudora that Infused it gives her base power).
    public static void eudoraAppears(EffectContext ctx) {
        var state = ctx.state();
        int zoltans = (int) ctx.startingDeck(ctx.side()).stream().filter(id -> ZOLTANS.contains(state.def(id).id())).count();
        var power = IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == EUDORA_BRECKENRIGGS)
                .map(id -> state.def(id).power()).findFirst();
        Board.rowOf(state, ctx.self()).ifPresent(row -> ctx.spawnAt(EUDORA_BRECKENRIGGS, state.sideOf(ctx.self()), row,
                state.indexOf(ctx.self()) + 1, power.isPresent() ? power.getAsInt() + zoltans : -1));
    }

    /// "The last unit played by your opponent": of the units the opponent played that are still on their side (not
    /// a Spy of yours), the one that entered the board last; on a tie, the one whose card they played last. The
    /// engine does not record the play of a unit that is gone, so then it is an earlier one.
    static Optional<Integer> lastPlayedEnemyUnit(EffectContext ctx) {
        var state = ctx.state();
        var plays = state.plays(ctx.enemy());
        Comparator<Integer> order = Comparator.<Integer>comparingInt(state::enteredTurn)
                .thenComparingInt(id -> lastIndexOf(plays, state.def(id).id()));
        return ctx.enemyUnits().stream()
                .filter(id -> state.playedFrom(id).isPresent() && !state.hasStatus(id, Status.SPYING))
                .max(order);
    }

    /// Registers `ability` for `reaction` on the board and in the hand, deck and graveyard ("for the rest of the
    /// game").
    private static CardScript.Builder forTheRestOfTheGame(CardScript.Builder script, Reaction reaction,
                                                          ReactionAbility ability) {
        script.whenever(reaction, ability);
        for (var zone : List.of(Zone.HAND, Zone.DECK, Zone.GRAVEYARD)) {
            script.wheneverIn(zone, reaction, ability);
        }
        return script;
    }

    /// Traps among the card ids the controller played this round.
    private static int trapsPlayedThisRound(EffectContext ctx) {
        var plays = ctx.state().plays(ctx.side());
        int thisRound = ctx.state().playsThisRound(ctx.side());
        return (int) IntStream.range(Math.max(0, plays.length - thisRound), plays.length)
                .filter(i -> TRAPS.contains(plays[i])).count();
    }

    /// A Sticky Situation boost value after the opponent's passes, not below 0.
    private static int stickyValue(EffectContext ctx, int value) {
        return Math.max(0, value - ctx.counter());
    }

    private static void boostBy(EffectContext ctx, int unit, int amount) {
        if (amount > 0) {
            ctx.boost(unit, amount);
        }
    }

    private static void spawnDeadeyes(EffectContext ctx, int count) {
        ctx.row().ifPresent(row -> {
            for (int i = 0; i < count; i++) {
                ctx.spawn(ELVEN_DEADEYE, ctx.side(), row);
            }
        });
    }

    /// The cards directly left and right of a board card, artifacts too.
    private static List<Integer> neighbours(GameView state, int id) {
        var zone = state.zoneOf(id);
        var ids = new ArrayList<Integer>(2);
        if (!zone.isRow()) {
            return ids;
        }
        int side = state.sideOf(id);
        int index = state.indexOf(id);
        for (int at : new int[]{index - 1, index + 1}) {
            if (at >= 0 && at < state.zoneSize(side, zone)) {
                ids.add(state.cardAt(side, zone, at));
            }
        }
        return ids;
    }

    private static int lastIndexOf(int[] cardIds, int cardId) {
        for (int i = cardIds.length - 1; i >= 0; i--) {
            if (cardIds[i] == cardId) {
                return i;
            }
        }
        return -1;
    }
}
