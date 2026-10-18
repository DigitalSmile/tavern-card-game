package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Leaders;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.GameView;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_ARMORSMITH;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_BLACKSMITH;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_LONGSHIP;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_MARAUDER;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeBaseSetCards.FREYAS_BLESSING;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.clash;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.veteran;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeMasterMirrorCards.AN_CRAITE_RAIDERS;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARCRIER;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeVeteranCards.AN_CRAITE_GREATSWORD;

/// The Uroboros set's Skellige cards: the beasts of the deep and their Rain and Storm, the an Craite
/// raiders and Pirates, Otkell and Heulyn. Each entry quotes the card text it implements.
public final class SkelligeUroborosCards {

    // specials
    public static final int NAVAL_SUPREMACY = 203248;
    public static final int ABORDAGE = 203249;
    // bronzes
    public static final int SEA_SERPENT = 203216;
    public static final int ANGLERFISH = 203217;
    public static final int FUNERAL_BOAT = 203250;
    // golds
    public static final int KRAKEN = 203214;
    public static final int KELPIE = 203215;
    public static final int HJALMAR_SEAWOLF = 203245;
    public static final int KAER_TROLDE = 203246;
    public static final int YUSTIANNA_AN_CRAITE = 203247;
    public static final int OTKELL = 203277;
    public static final int HEULYN = 203278;

    private static final String ALCHEMY = "Alchemy";
    private static final String BEAST = "Beast";
    private static final String HUMAN = "Human";
    private static final String PIRATE = "Pirate";
    private static final String RAID = "Raid";
    private static final String SHIP = "Ship";

    /// Kraken's counter while its Deathwish waits for the turn's end: `turn * KRAKEN_STRIDE + side * 2 + row + 1`
    /// (the side and row it comes back to); 0 when nothing waits.
    private static final int KRAKEN_STRIDE = 4;
    /// Sea Serpent's counter: `turns * SERPENT_STRIDE + last`, the opponent turns this round in which Rain or Storm
    /// struck and the last of them.
    private static final int SERPENT_STRIDE = 1 << 12;

    private static final int KRAKEN_PULLS = 3;
    private static final int KRAKEN_DAMAGE = 2;
    private static final int KRAKEN_STORM_TURNS = 3;
    private static final int KELPIE_BEASTS_PER_TURN = 3;
    private static final int SEA_SERPENT_DAMAGE = 3;
    private static final int KAER_TROLDE_ARMOR = 6;
    private static final int NAVAL_SUPREMACY_LIMIT = 13;
    private static final int ABORDAGE_DAMAGE = 2;
    private static final int ABORDAGE_BLOODTHIRST = 2;
    private static final int HEULYN_HUMANS = 5;

    private SkelligeUroborosCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(specials().stream(), units().stream()).toList();
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Create and play a bronze Skellige Ship. While in graveyard, whenever a unit is played, damage it by
                // 1. After 13 damage has been dealt, Banish self. (Any player's unit, the Ship it creates too; the
                // damage counts what it took from armor and power.)
                card(NAVAL_SUPREMACY, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(Faction.SKELLIGE)).and(Sources.category(SHIP))), EffectContext::createAndPlay)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, _, unit, _) -> {
                            if (Board.isOnBoard(ctx.state(), unit)) {
                                ctx.damage(unit, raidDamage(ctx, 1));
                            }
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.DAMAGED_BY_CARD, (ctx, _, _, packed) -> {
                            if (Damage.sourceOf(packed) != ctx.self()) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), Damage.dealtOf(packed));
                            if (ctx.counter() + Damage.dealtOf(packed) >= NAVAL_SUPREMACY_LIMIT) {
                                ctx.banish(ctx.self());
                            }
                        })),
                // Damage an enemy unit by 2. Bloodthirst 2: Also play a Pirate from your hand, then draw a card.
                // (Bloodthirst is counted before the blow; it draws without a Pirate too.)
                card(ABORDAGE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            boolean boarding = bloodthirst(ctx, ABORDAGE_BLOODTHIRST);
                            ctx.damage(target, raidDamage(ctx, ABORDAGE_DAMAGE));
                            if (boarding) {
                                ctx.choose(2);
                                ctx.draw(ctx.side());
                            }
                        })
                        .choice(2, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && s.hasCategory(id, PIRATE)),
                                (ctx, pirate) -> ctx.playFromHand(pirate))));
    }

    private static List<ScriptedCard> units() {
        return List.of(
                // Deploy: Boost self by 0 and damage an enemy unit by 3. Increase the boost by 1 for each opponent turn
                // in which Rain or Storm triggered this round. (A turn counts when Rain or Storm damaged a unit in it,
                // seen while the Serpent is in your hand or deck.)
                card(SEA_SERPENT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.boost(ctx.self(), ctx.counter() / SERPENT_STRIDE);
                            ctx.choose(1);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, SEA_SERPENT_DAMAGE))
                        .wheneverIn(Zone.HAND, Reaction.ROW_EFFECT_DAMAGED, SkelligeUroborosCards::serpentWatch)
                        .wheneverIn(Zone.DECK, Reaction.ROW_EFFECT_DAMAGED, SkelligeUroborosCards::serpentWatch)
                        .roundStart(ctx -> ctx.addCounter(ctx.self(), -ctx.counter()))),
                // At the end of your turn, if there is Rain or Storm on both enemy rows, Summon self from your deck to
                // your Ranged row. At the end of your turn, if neither enemy row has Rain or Storm, move self to the
                // bottom of your deck.
                card(ANGLERFISH, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && enemyRowsWithRainOrStorm(ctx) == Row.values().length) {
                                ctx.summon(ctx.self(), Row.RANGED);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (enemyRowsWithRainOrStorm(ctx) == 0) {
                                ctx.putOnBottom(ctx.self());
                            }
                        })),
                // Whenever a card enters either graveyard during your turn, damage a random enemy unit by 1.
                card(FUNERAL_BOAT, CardScript.builder()
                        .whenever(Reaction.GRAVEYARD_CHANGED, (ctx, _, _, direction) -> {
                            if (direction > 0 && ctx.state().activePlayer() == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Disloyal. Deploy: Move 3 enemy units to this row, damage them by 2 and Spawn Storm for 3 turns on this
                // row. Deathwish: At the end of this turn, Summon self to the opposite row and boost self by the number
                // of unique allied Beasts. (The 3 are chosen from the other enemy row; "allied" is its owner's side.)
                card(KRAKEN, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            ctx.chooseUpTo(1, KRAKEN_PULLS);
                            int side = ctx.state().sideOf(ctx.self());
                            ctx.spawnRowEffect(new RowRef(side, ctx.row().orElseThrow()).code(), RowEffect.STORM,
                                    KRAKEN_STORM_TURNS);
                        })
                        .choice(1, ctx -> ctx.enemyUnits().stream()
                                .filter(id -> id != ctx.self() && !Board.rowOf(ctx.state(), id).equals(ctx.row())).toList(),
                                (ctx, unit) -> {
                                    ctx.move(unit, ctx.row().orElseThrow());
                                    ctx.damage(unit, KRAKEN_DAMAGE);
                                })
                        .deathwish(ctx -> {
                            int back = GameState.opponent(ctx.side());
                            int wait = ctx.state().turn() * KRAKEN_STRIDE + back * 2 + ctx.row().orElseThrow().ordinal() + 1;
                            ctx.addCounter(ctx.self(), wait - ctx.counter());
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, _, _, _) -> {
                            int wait = ctx.counter() - 1;
                            if (wait < 0) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), -ctx.counter());
                            if (wait / KRAKEN_STRIDE == ctx.state().turn()) {
                                int back = wait % KRAKEN_STRIDE / 2;
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, back, Row.values()[wait % 2]);
                                ctx.then(2);
                            }
                        })
                        .step(2, ctx -> ctx.boost(ctx.self(), uniqueBeasts(ctx.state(), ctx.state().owner(ctx.self()))))),
                // Deploy: Spawn Rain on an enemy row for 0 turns. This value is increased by 1 for every 3 Beasts in
                // your starting deck. Whenever an enemy unit takes damage from Rain or Storm, boost a random unboosted
                // allied Beast by 1. (Kelpie herself counts; no Rain at 0 turns.)
                card(KELPIE, CardScript.builder()
                        .deploy(ctx -> {
                            if (kelpieTurns(ctx) > 0) {
                                ctx.chooseRow(1);
                            }
                        })
                        .choice(1, ctx -> ctx.rows(ctx.enemy()),
                                (ctx, row) -> ctx.spawnRowEffect(row, RowEffect.RAIN, kelpieTurns(ctx)))
                        .whenever(Reaction.ROW_EFFECT_DAMAGED, (ctx, side, _, packed) -> {
                            var effect = RowEffectHit.effect(packed);
                            if (side == ctx.enemy() && (effect == RowEffect.RAIN || effect == RowEffect.STORM)) {
                                ctx.random(ctx.allyUnits().stream().filter(id -> ctx.state().hasCategory(id, BEAST)
                                        && !Board.isBoosted(ctx.state(), id)).toList()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy (Melee): Clash with an enemy unit. Whenever you play a Raid, remove all Armor from self and
                // adjacent Pirates and Ships, then boost them and self by the amounts removed. (Each by its own.)
                card(HJALMAR_SEAWOLF, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> clash(ctx, ctx.self(), target))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            var state = ctx.state();
                            if (player != ctx.side() || !state.hasCategory(special, RAID)) {
                                return;
                            }
                            var crew = new ArrayList<Integer>();
                            crew.add(ctx.self());
                            ctx.adjacent().stream().filter(id -> state.hasCategory(id, PIRATE) || state.hasCategory(id, SHIP))
                                    .forEach(crew::add);
                            for (int id : crew) {
                                int armor = state.armor(id);
                                if (armor > 0) {
                                    ctx.loseArmor(id, armor);
                                    ctx.boost(id, armor);
                                }
                            }
                        })),
                // Resilience. Deploy: Create and play a bronze an Craite unit. Order: Give an allied unit 6 Armor,
                // then it Clashes with an enemy unit.
                card(KAER_TROLDE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.cards(AN_CRAITE_WARCRIER, AN_CRAITE_WARRIOR, AN_CRAITE_BLACKSMITH,
                                AN_CRAITE_LONGSHIP, AN_CRAITE_ARMORSMITH, AN_CRAITE_GREATSWORD, AN_CRAITE_MARAUDER,
                                AN_CRAITE_RAIDERS), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, unit) -> {
                            ctx.gainArmor(unit, KAER_TROLDE_ARMOR);
                            ctx.choose(3, unit);
                        })
                        .choice(3, Targets::enemyUnit, (ctx, enemy) -> {
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                clash(ctx, ctx.memo(), enemy);
                            }
                        })),
                // Veteran. Deploy: Damage self by own base power, then split as much damage randomly between enemy
                // units.
                card(YUSTIANNA_AN_CRAITE, veteran(CardScript.builder())
                        .deploy(ctx -> {
                            int base = ctx.state().basePower(ctx.self());
                            ctx.damage(ctx.self(), base);
                            ctx.splitDamage(ctx.enemy(), base);
                        })),
                // Deploy (Ranged): Damage self down to 1, then play all copies of Freya's Blessing from your graveyard,
                // and give them Doomed. At the start of the game, increase own base power for each Alchemy in your
                // starting deck. (Armor does not stop the fall to 1.)
                card(OTKELL, CardScript.builder()
                        .gameStart(ctx -> {
                            int alchemy = Leaders.startingDeckCards(ctx, ALCHEMY);
                            if (alchemy > 0) {
                                ctx.increaseBasePower(ctx.self(), alchemy);
                            }
                        })
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            int power = ctx.state().power(ctx.self());
                            if (power > 1) {
                                ctx.damageIgnoringArmor(ctx.self(), power - 1);
                            }
                            for (int blessing : Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == FREYAS_BLESSING)) {
                                ctx.give(blessing, Status.DOOMED);
                                ctx.playFromGraveyard(blessing);
                            }
                        }))),
                // Deploy: Boost all allied Humans by 1. Start the game with 5 random Skellige bronze Humans in your
                // graveyard. (Heulyn counts; the five may repeat.)
                card(HEULYN, CardScript.builder()
                        .deploy(ctx -> Targets.alliedWithCategory(ctx, HUMAN).forEach(id -> ctx.boost(id, 1)))
                        .gameStart(ctx -> {
                            for (int i = 0; i < HEULYN_HUMANS; i++) {
                                ctx.createRandom(1, 0);
                            }
                        })
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(Faction.SKELLIGE)).and(Sources.category(HUMAN))),
                                (ctx, human) -> ctx.createInGraveyard(human))));
    }

    /// Sea Serpent in the hand or deck: an opponent turn of this round in which Rain or Storm struck.
    private static void serpentWatch(EffectContext ctx, int side, int unit, int packed) {
        var effect = RowEffectHit.effect(packed);
        var state = ctx.state();
        int last = ctx.counter() % SERPENT_STRIDE;
        if ((effect != RowEffect.RAIN && effect != RowEffect.STORM) || state.activePlayer() != ctx.enemy()
                || last == state.turn()) {
            return;
        }
        ctx.addCounter(ctx.self(), SERPENT_STRIDE + state.turn() - last);
    }

    /// How many enemy rows carry Rain or Storm.
    private static int enemyRowsWithRainOrStorm(EffectContext ctx) {
        var state = ctx.state();
        int enemy = GameState.opponent(state.sideOf(ctx.self()));
        int rows = 0;
        for (var row : Row.values()) {
            var effect = state.rowEffect(enemy, row);
            if (effect.equals(Optional.of(RowEffect.RAIN)) || effect.equals(Optional.of(RowEffect.STORM))) {
                rows++;
            }
        }
        return rows;
    }

    /// Kelpie's Rain: 1 turn for every 3 Beasts in the controller's starting deck.
    private static int kelpieTurns(EffectContext ctx) {
        return Leaders.startingDeckCards(ctx, BEAST) / KELPIE_BEASTS_PER_TURN;
    }

    /// "The number of unique allied Beasts": distinct Beast cards on `side`'s rows.
    private static int uniqueBeasts(GameView state, int side) {
        return (int) Board.units(state, side).stream().filter(id -> state.hasCategory(id, BEAST))
                .map(id -> state.def(id).id()).distinct().count();
    }
}
