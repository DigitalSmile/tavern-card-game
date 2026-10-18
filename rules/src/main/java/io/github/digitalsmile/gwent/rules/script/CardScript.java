package io.github.digitalsmile.gwent.rules.script;

import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/// The ability of one card, built from engine primitives (plan section 5, "Scripts").
///
/// A script is stateless data plus lambdas: everything that changes lives in the
/// `GameState`, so one script instance serves every copy of the card in every match.
///
/// ```java
/// CardScript.builder()
///         .deploy(ctx -> ctx.choose(1))
///         .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, 2))
///         .build();
/// ```
///
/// @param statuses      statuses the card has whenever it enters the board (e.g. Shield, Zeal)
/// @param disloyal      played onto the opponent's side, where it gains Spying; its abilities still
///                      belong to the player who played it
/// @param deploy        runs when the card is played
/// @param order         the unit's Order, if it has one
/// @param deathwish     runs when the unit is destroyed and goes to the graveyard
/// @param turnEnd       runs at the end of its controller's turn ("At the end of your turn, …")
/// @param timer         `Timer n: …`, counted down at the end of its controller's turns
/// @param summoned      runs when the card is summoned from a deck, hand or graveyard
/// @param reactions     "Whenever …" abilities while the card is on the board and not Locked
/// @param choices       questions by step label, asked through `EffectContext.choose(step)`
/// @param exposed       `Exposed`: runs when damage takes the unit's last armor
/// @param deathblow     `Deathblow`: runs for every unit this card destroys
/// @param graces        `Grace n`: each runs the first time the unit's power reaches its threshold
///                      during a stay on the board
/// @param creations     `Create` questions by step label, asked through `EffectContext.create(step)`
/// @param turnStart     "At the start of your turn, …" while on the board and not Locked
/// @param roundStart    "At the start of the round, …" wherever the card is (it checks `ctx.zone()`)
/// @param gameStart     "At the start of the game, …" for a starting deck card
/// @param topOfDeck     "When moved to the top of your deck, …"
/// @param roundEnd      "At the end of the round, …" while on the board and not Locked, before the
///                      board is cleared
/// @param startPlacement where a starting deck card starts: runs after the decks are shuffled
/// @param flanking      `Flanking`: next to only one card, the turn-end ability runs twice on the
///                      melee row, and the unit gains 1 armor at the end of its turn on the ranged row
/// @param steps         "then …" continuations by step label, queued through `EffectContext.then(step)`
/// @param zoneReactions "Whenever …" abilities while the card is in its hand, deck or graveyard, or
///                      in the command zone (a leader ability's "Whenever …", ADR 0020)
/// @param patience      `Patience`: at the end of its controller's turn, while the unit's Order is
///                      unused and the condition holds (`Patience (Melee)`), its counter grows by 1
/// @param fixedPower    "This card's power cannot be changed by other abilities" (ADR 0034)
/// @param powerIsArmor  "This unit's power is always equal to its Armor" on the board (ADR 0034)
/// @param ambush        `Ambush`: the card is played face down; its conditions are reactions that flip
///                      it (`EffectContext.flip`), its Spring is an Order usable while it is face down
///                      (ADR 0111)
/// @param bleedsInstead "Whenever this unit is damaged by other non-status abilities, gain Bleeding for the
///                      same duration instead" (Sigvald, ADR 0112)
/// @param boostBlock    "Units on this row … can't be boosted" (Dire Bear): while the card is on the board and
///                      not Locked, boosts to the board units it names do nothing
/// @param rowEffectBonus "Increase the damage dealt by Frost by 1" (Eredin Bréacc Glas): while the card is on the
///                      board and not Locked, each hit of a row effect's tick deals that much more damage
public record CardScript(
        int statuses,
        boolean disloyal,
        Optional<Ability> deploy,
        Optional<Order> order,
        Optional<Ability> deathwish,
        Optional<Ability> turnEnd,
        Optional<Timer> timer,
        Optional<Ability> summoned,
        Map<Reaction, ReactionAbility> reactions,
        Map<Integer, Choice> choices,
        Optional<Ability> exposed,
        Optional<KillAbility> deathblow,
        List<Grace> graces,
        Map<Integer, Creation> creations,
        Optional<Ability> turnStart,
        Optional<Ability> roundStart,
        Optional<Ability> gameStart,
        Optional<Ability> topOfDeck,
        Optional<Ability> roundEnd,
        Optional<Ability> startPlacement,
        boolean flanking,
        Map<Integer, Ability> steps,
        Map<Zone, Map<Reaction, ReactionAbility>> zoneReactions,
        Optional<Availability> patience,
        boolean fixedPower,
        boolean powerIsArmor,
        boolean ambush,
        boolean bleedsInstead,
        Optional<BoostBlock> boostBlock,
        Optional<RowEffectBonus> rowEffectBonus) {

    /// Most Grace abilities one card may have (they are marked as bits in the state).
    private static final int MAX_GRACES = 8;

    /// Zones a card can react from besides the board, in the order the engine visits them.
    public static final List<Zone> REACTION_ZONES = List.of(Zone.HAND, Zone.DECK, Zone.GRAVEYARD, Zone.COMMAND);

    public CardScript {
        reactions = Map.copyOf(reactions);
        choices = Map.copyOf(choices);
        graces = List.copyOf(graces);
        creations = Map.copyOf(creations);
        steps = Map.copyOf(steps);
        var zoneCopy = new EnumMap<Zone, Map<Reaction, ReactionAbility>>(Zone.class);
        zoneReactions.forEach((zone, byReaction) -> {
            if (!REACTION_ZONES.contains(zone)) {
                throw new IllegalArgumentException("a card does not react from " + zone);
            }
            zoneCopy.put(zone, Map.copyOf(byReaction));
        });
        zoneReactions = Map.copyOf(zoneCopy);
        if (graces.size() > MAX_GRACES) {
            throw new IllegalArgumentException("more than " + MAX_GRACES + " Grace abilities");
        }
    }

    /// `Grace n: ability`: triggers once, the first time the unit's power is `threshold` or more
    /// while it is on the board (right away if it enters with enough power).
    public record Grace(int threshold, Ability ability) {

        public Grace {
            if (threshold < 1) {
                throw new IllegalArgumentException("a Grace threshold must be positive, got " + threshold);
            }
        }
    }

    /// A unit's Order: how often it can be used, when, and what it does.
    ///
    /// @param spec       charges and cooldown
    /// @param available  extra condition, e.g. `Order (Melee)`; checked with the unit on the board
    /// @param ability    the effect
    public record Order(OrderSpec spec, Availability available, Ability ability) {
    }

    /// `Timer n: ability`: triggers once, at the end of the controller's `turns`-th own turn on
    /// the board.
    public record Timer(int turns, Ability ability) {

        public Timer {
            if (turns < 1) {
                throw new IllegalArgumentException("a timer needs at least one turn, got " + turns);
            }
        }
    }

    /// Condition for an Order beyond charges, cooldown, Lock and Zeal.
    @FunctionalInterface
    public interface Availability {

        Availability ALWAYS = (_, _) -> true;

        /// `Spring`: a face-down card's Order (ADR 0111).
        Availability SPRING = GameState::faceDown;

        boolean test(GameState state, int self);
    }

    /// "… can't be boosted": which board units a card on the board keeps from being boosted.
    @FunctionalInterface
    public interface BoostBlock {

        /// Whether `self`, a board card, keeps the board unit `target` from being boosted.
        boolean blocks(GameState state, int self, int target);
    }

    /// "Increase the damage dealt by Frost by 1": how much more damage a row effect deals per hit while a card
    /// is on the board and not Locked.
    @FunctionalInterface
    public interface RowEffectBonus {

        /// The extra damage each hit of `effect`'s tick deals, on either side, for `self`, a board card; 0 for
        /// none.
        int extra(GameState state, int self, RowEffect effect);
    }

    /// Whether the script has an ability for `trigger`.
    public boolean has(Trigger trigger) {
        return switch (trigger) {
            case DEPLOY -> deploy.isPresent();
            case ORDER -> order.isPresent();
            case DEATHWISH -> deathwish.isPresent();
            case TURN_END -> turnEnd.isPresent();
            case TIMER -> timer.isPresent();
            case SUMMONED -> summoned.isPresent();
            case EXPOSED -> exposed.isPresent();
            case DEATHBLOW -> deathblow.isPresent();
            case GRACE -> !graces.isEmpty();
            case TURN_START -> turnStart.isPresent();
            case ROUND_START -> roundStart.isPresent();
            case GAME_START -> gameStart.isPresent();
            case TOP_OF_DECK -> topOfDeck.isPresent();
            case ROUND_END -> roundEnd.isPresent();
            case START_PLACEMENT -> startPlacement.isPresent();
        };
    }

    /// The ability for `trigger`; empty for Deathblow and Grace, which take more than a context
    /// ([#deathblow], [#graces]).
    public Optional<Ability> ability(Trigger trigger) {
        return switch (trigger) {
            case DEPLOY -> deploy;
            case ORDER -> order.map(Order::ability);
            case DEATHWISH -> deathwish;
            case TURN_END -> turnEnd;
            case TIMER -> timer.map(Timer::ability);
            case SUMMONED -> summoned;
            case EXPOSED -> exposed;
            case DEATHBLOW, GRACE -> Optional.empty();
            case TURN_START -> turnStart;
            case ROUND_START -> roundStart;
            case GAME_START -> gameStart;
            case TOP_OF_DECK -> topOfDeck;
            case ROUND_END -> roundEnd;
            case START_PLACEMENT -> startPlacement;
        };
    }

    /// The "Whenever …" ability for `reaction` of a card in `zone` (a row, or one of
    /// [#REACTION_ZONES]).
    public Optional<ReactionAbility> reaction(Zone zone, Reaction reaction) {
        var byReaction = zone.isRow() ? reactions : zoneReactions.getOrDefault(zone, Map.of());
        return Optional.ofNullable(byReaction.get(reaction));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private int statuses;
        private boolean disloyal;
        private Ability deploy;
        private Order order;
        private Ability deathwish;
        private Ability turnEnd;
        private Timer timer;
        private Ability summoned;
        private final Map<Reaction, ReactionAbility> reactions = new EnumMap<>(Reaction.class);
        private final Map<Integer, Choice> choices = new TreeMap<>();
        private Ability exposed;
        private KillAbility deathblow;
        private final List<Grace> graces = new ArrayList<>();
        private final Map<Integer, Creation> creations = new TreeMap<>();
        private Ability turnStart;
        private Ability roundStart;
        private Ability gameStart;
        private Ability topOfDeck;
        private Ability roundEnd;
        private Ability startPlacement;
        private boolean flanking;
        private final Map<Integer, Ability> steps = new TreeMap<>();
        private final Map<Zone, Map<Reaction, ReactionAbility>> zoneReactions = new EnumMap<>(Zone.class);
        private Availability patience;
        private boolean fixedPower;
        private boolean powerIsArmor;
        private boolean ambush;
        private boolean bleedsInstead;
        private BoostBlock boostBlock;
        private RowEffectBonus rowEffectBonus;

        private Builder() {
        }

        public Builder statuses(Status... statuses) {
            this.statuses |= Status.mask(statuses);
            return this;
        }

        /// `Disloyal`: played onto the opponent's side, where it gains Spying.
        public Builder disloyal() {
            disloyal = true;
            return this;
        }

        public Builder turnEnd(Ability ability) {
            turnEnd = ability;
            return this;
        }

        public Builder timer(int turns, Ability ability) {
            timer = new Timer(turns, ability);
            return this;
        }

        /// `Whenever …`: reacts to `reaction` while on the board and not Locked.
        public Builder whenever(Reaction reaction, ReactionAbility ability) {
            if (reactions.putIfAbsent(reaction, ability) != null) {
                throw new IllegalArgumentException("reaction " + reaction + " registered twice");
            }
            return this;
        }

        /// `Whenever …` while the card is in `zone` (its hand, deck or graveyard, or the command zone
        /// for a leader ability), e.g. "When you play a Siege Engine, Summon self from your hand".
        public Builder wheneverIn(Zone zone, Reaction reaction, ReactionAbility ability) {
            if (!REACTION_ZONES.contains(zone)) {
                throw new IllegalArgumentException("a card does not react from " + zone);
            }
            if (zoneReactions.computeIfAbsent(zone, _ -> new EnumMap<>(Reaction.class))
                    .putIfAbsent(reaction, ability) != null) {
                throw new IllegalArgumentException("reaction " + reaction + " in " + zone + " registered twice");
            }
            return this;
        }

        public Builder summoned(Ability ability) {
            summoned = ability;
            return this;
        }

        public Builder deploy(Ability ability) {
            deploy = ability;
            return this;
        }

        public Builder order(OrderSpec spec, Ability ability) {
            return order(spec, Availability.ALWAYS, ability);
        }

        public Builder order(OrderSpec spec, Availability available, Ability ability) {
            order = new Order(spec, available, ability);
            return this;
        }

        /// `Order (Grace n)`: the Order can't be used before the unit's power has reached `threshold`
        /// during its stay on the board, and stays usable once it has (patch 10.8, ADR 0035). Reaching
        /// it is a Grace of the card: it is marked like any Grace and triggers `GRACE_TRIGGERED`.
        public Builder graceOrder(int threshold, OrderSpec spec, Ability ability) {
            int bit = 1 << graces.size();
            grace(threshold, _ -> {
            });
            return order(spec, (state, self) -> (state.marks(self) & bit) != 0, ability);
        }

        public Builder deathwish(Ability ability) {
            deathwish = ability;
            return this;
        }

        /// `Exposed: …`: runs when damage takes the unit's last armor.
        public Builder exposed(Ability ability) {
            exposed = ability;
            return this;
        }

        /// `Deathblow: …`: runs for every unit this card destroys (by damage, a Duel or Destroy).
        public Builder deathblow(KillAbility ability) {
            deathblow = ability;
            return this;
        }

        /// `Grace threshold: …`; a card may have several.
        public Builder grace(int threshold, Ability ability) {
            graces.add(new Grace(threshold, ability));
            return this;
        }

        /// "At the start of your turn, …" (board, not Locked).
        public Builder turnStart(Ability ability) {
            turnStart = ability;
            return this;
        }

        /// "At the start of the round, …": runs wherever the card is; check `ctx.zone()`.
        public Builder roundStart(Ability ability) {
            roundStart = ability;
            return this;
        }

        /// "At the start of the game, …": runs for a starting deck card before the decks are shuffled.
        public Builder gameStart(Ability ability) {
            gameStart = ability;
            return this;
        }

        /// "At the end of the round, …" (board, not Locked), before the board is cleared.
        public Builder roundEnd(Ability ability) {
            roundEnd = ability;
            return this;
        }

        /// Where a starting deck card starts ("This card starts in your hand"): runs after the decks are
        /// shuffled, before the coin flip and the opening draws; it may not ask for a choice.
        public Builder startPlacement(Ability ability) {
            startPlacement = ability;
            return this;
        }

        /// "When moved to the top of your deck, …".
        public Builder topOfDeck(Ability ability) {
            topOfDeck = ability;
            return this;
        }

        /// `Flanking`.
        public Builder flanking() {
            flanking = true;
            return this;
        }

        /// `Patience`: the unit's value (its counter) grows by 1 at the end of each of its controller's
        /// turns in which its Order is unused.
        public Builder patience() {
            return patience(Availability.ALWAYS);
        }

        /// `Patience (Melee)` and the like: grows only while `condition` holds.
        public Builder patience(Availability condition) {
            patience = condition;
            return this;
        }

        /// "This card's power cannot be changed by other abilities": boosts, damage to its power and set
        /// or healed power from other cards (and from nobody, like Bleeding) leave it alone.
        public Builder fixedPower() {
            fixedPower = true;
            return this;
        }

        /// "This unit's power is always equal to its Armor": on the board its power follows its armor.
        public Builder powerIsArmor() {
            powerIsArmor = true;
            return this;
        }

        /// `Ambush`: the card is played face down (no Deploy runs). Its "When …" conditions are reactions
        /// that check `ctx.faceDown()` and flip it with `ctx.flip(step)`; its `Spring` is an Order that
        /// is usable while it is face down ([Availability#SPRING]) and flips it too. Played next to an artifact, the
        /// Spring runs at once (ADR 0111).
        public Builder ambush() {
            ambush = true;
            return this;
        }

        /// "Whenever this unit is damaged by other non-status abilities, gain Bleeding for the same duration
        /// instead": damage that would take power from the unit on the board, dealt by another card's ability
        /// (not by nobody: Bleeding, row effects), gives it that many turns of Bleeding instead. A Shield and
        /// armor work as before; a Locked unit is damaged (ADR 0112).
        public Builder bleedsInstead() {
            bleedsInstead = true;
            return this;
        }

        /// "Units on this row and the opposite row can't be boosted": while the card is on the board and not
        /// Locked, a boost to a board unit `block` names does nothing, whoever gives it (Vitality too).
        public Builder blocksBoosts(BoostBlock block) {
            boostBlock = block;
            return this;
        }

        /// "Increase the damage dealt by Frost by 1": while the card is on the board and not Locked, each hit of a
        /// row effect's tick (on either side) deals `bonus` more damage; bonuses of several cards add up.
        public Builder rowEffectBonus(RowEffectBonus bonus) {
            rowEffectBonus = bonus;
            return this;
        }

        /// Registers continuation `step`; queue it from an ability with `ctx.then(step)`.
        public Builder step(int step, Ability ability) {
            if (steps.putIfAbsent(step, ability) != null) {
                throw new IllegalArgumentException("step " + step + " registered twice");
            }
            return this;
        }

        /// Registers `Create` question `step`; ask it from an ability with `ctx.create(step)`.
        public Builder creation(int step, Creation.Candidates candidates, Choice.Chosen chosen) {
            if (creations.putIfAbsent(step, new Creation(candidates, chosen)) != null) {
                throw new IllegalArgumentException("creation step " + step + " registered twice");
            }
            return this;
        }

        /// Registers question `step`; ask it from an ability with `ctx.choose(step)`.
        public Builder choice(int step, Choice.Targets targets, Choice.Chosen chosen) {
            if (choices.putIfAbsent(step, new Choice(targets, chosen)) != null) {
                throw new IllegalArgumentException("choice step " + step + " registered twice");
            }
            return this;
        }

        public CardScript build() {
            return new CardScript(statuses, disloyal, Optional.ofNullable(deploy), Optional.ofNullable(order),
                    Optional.ofNullable(deathwish), Optional.ofNullable(turnEnd), Optional.ofNullable(timer),
                    Optional.ofNullable(summoned), reactions, choices, Optional.ofNullable(exposed),
                    Optional.ofNullable(deathblow), graces, creations, Optional.ofNullable(turnStart),
                    Optional.ofNullable(roundStart), Optional.ofNullable(gameStart), Optional.ofNullable(topOfDeck), Optional.ofNullable(roundEnd),
                    Optional.ofNullable(startPlacement),
                    flanking, steps, zoneReactions, Optional.ofNullable(patience), fixedPower, powerIsArmor,
                    ambush, bleedsInstead, Optional.ofNullable(boostBlock), Optional.ofNullable(rowEffectBonus));
        }
    }
}
