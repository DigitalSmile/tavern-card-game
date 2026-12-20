package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/// The primitives of the effect engine (plan section 5: effects, triggers, choices).
///
/// Every effect is an immutable record of ints and enums, queued in the state's resolution
/// queue and applied by [EffectResolver]. `source` is the instance whose ability produced it.
/// Unit-affecting effects on a `target` that is no longer on the board fizzle silently: the
/// state may have changed between queueing and resolution.
public sealed interface Effect {

    /// Instance whose ability produced the effect.
    int source();

    /// Deterministic hash of the effect's data, mixed into the game state hash: no identity or
    /// `Object.hashCode` goes into it.
    long stableHash();

    /// Runs the `trigger` ability of `source`'s script. `side` and `zone` are where the source was
    /// when the trigger happened (a Deathwish runs after the unit left its row). `memo` reaches the
    /// ability as `ctx.memo()` (`PendingChoice.NO_MEMO` for none): a Deathwish carries the neighbours
    /// the unit had, packed by [#neighbours(int, int)] (`EffectContext.neighboursAtDeath()`).
    record Fire(int source, Trigger trigger, int side, Zone zone, int memo) implements Effect {

        private static final int NEIGHBOUR_BITS = 16;

        public Fire {
            Objects.requireNonNull(trigger, "trigger");
            Objects.requireNonNull(zone, "zone");
        }

        public Fire(int source, Trigger trigger, int side, Zone zone) {
            this(source, trigger, side, zone, PendingChoice.NO_MEMO);
        }

        /// Packs the ids of the cards left and right of a unit (`-1` for none) into a memo.
        public static int neighbours(int left, int right) {
            return (left + 1) << NEIGHBOUR_BITS | (right + 1);
        }

        /// The left neighbour packed in `memo` (`-1` for none).
        public static int leftOf(int memo) {
            return (memo >>> NEIGHBOUR_BITS) - 1;
        }

        /// The right neighbour packed in `memo` (`-1` for none).
        public static int rightOf(int memo) {
            return (memo & (1 << NEIGHBOUR_BITS) - 1) - 1;
        }

        @Override
        public long stableHash() {
            return memo == PendingChoice.NO_MEMO ? hash(1, source, trigger.ordinal(), side, zone.ordinal())
                    : hash(1, source, trigger.ordinal(), side, zone.ordinal(), memo);
        }
    }

    /// Asks `side` to pick one of the options `source`'s script lists for `step`, minus the ones
    /// already `picked`; nothing happens when there are none. The answer goes back to the script
    /// with the same `step`, then the question is asked again while `remaining` > 1 ("damage 3
    /// enemy units": three distinct picks, each applied before the next). `memo` is a value the
    /// script attached to the question (`PendingChoice.NO_MEMO` for none), e.g. the first answer
    /// of a two-step choice. An `optional` question ("you may", "up to") adds
    /// `PendingChoice.DECLINE`, which answers it without a pick and ends it (ADR 0034).
    record Choose(int source, int step, int side, Zone zone, int remaining, List<Integer> picked, int memo,
                  boolean optional) implements Effect {

        public Choose {
            Objects.requireNonNull(zone, "zone");
            picked = List.copyOf(picked);
            if (remaining < 1) {
                throw new IllegalArgumentException("a choice needs at least one pick, got " + remaining);
            }
        }

        /// A single pick.
        public Choose(int source, int step, int side, Zone zone) {
            this(source, step, side, zone, 1, List.of(), PendingChoice.NO_MEMO);
        }

        /// `remaining` picks without a memo.
        public Choose(int source, int step, int side, Zone zone, int remaining, List<Integer> picked) {
            this(source, step, side, zone, remaining, picked, PendingChoice.NO_MEMO);
        }

        /// A question that must be answered with a pick.
        public Choose(int source, int step, int side, Zone zone, int remaining, List<Integer> picked, int memo) {
            this(source, step, side, zone, remaining, picked, memo, false);
        }

        @Override
        public long stableHash() {
            boolean withMemo = memo != PendingChoice.NO_MEMO;
            var values = new int[5 + picked.size() + (withMemo ? 1 : 0)];
            values[0] = source;
            values[1] = step;
            values[2] = side;
            values[3] = zone.ordinal();
            values[4] = remaining;
            for (int i = 0; i < picked.size(); i++) {
                values[5 + i] = picked.get(i);
            }
            if (withMemo) {
                values[values.length - 1] = memo;
            }
            return optional ? hash(2, concat(values, "optional")) : hash(2, values);
        }
    }

    /// Damage: a Shield blocks it whole, armor absorbs first (unless `ignoreArmor`), then power;
    /// a unit at 0 power is destroyed. Damage from a card (`source` ≥ 0) that takes armor or power is reported as
    /// `DAMAGED_BY_CARD`, whose amount packs the source and the damage dealt ([#packed], [#sourceOf(int)],
    /// [#dealtOf(int)]).
    record Damage(int source, int target, int amount, boolean ignoreArmor) implements Effect {

        private static final int SOURCE_BITS = 20;
        private static final int SOURCE_MASK = (1 << SOURCE_BITS) - 1;

        /// The `DAMAGED_BY_CARD` amount for `dealt` damage from instance `source`.
        public static int packed(int source, int dealt) {
            return dealt << SOURCE_BITS | source;
        }

        /// The damaging instance a `DAMAGED_BY_CARD` amount names.
        public static int sourceOf(int packed) {
            return packed & SOURCE_MASK;
        }

        /// The damage dealt a `DAMAGED_BY_CARD` amount names.
        public static int dealtOf(int packed) {
            return packed >>> SOURCE_BITS;
        }

        @Override
        public long stableHash() {
            return hash(3, source, target, amount, ignoreArmor ? 1 : 0);
        }
    }

    /// Raises power by `amount`.
    record Boost(int source, int target, int amount) implements Effect {

        @Override
        public long stableHash() {
            return hash(4, source, target, amount);
        }
    }

    /// Raises armor by `amount`.
    record GainArmor(int source, int target, int amount) implements Effect {

        @Override
        public long stableHash() {
            return hash(5, source, target, amount);
        }
    }

    /// Sets power to `value` (Reset sets the base power); 0 destroys a board unit.
    record SetPower(int source, int target, int value) implements Effect {

        @Override
        public long stableHash() {
            return hash(6, source, target, value);
        }
    }

    /// Destroys a board unit: graveyard (Deathwish fires) or, when Doomed, banished.
    record Destroy(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(7, source, target);
        }
    }

    /// Removes a board unit from the game; not a destruction, so no Deathwish.
    record Banish(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(8, source, target);
        }
    }

    /// Moves a board unit to the right end of `row` on its side; fizzles when that row is full.
    record Move(int source, int target, Row row) implements Effect {

        public Move {
            Objects.requireNonNull(row, "row");
        }

        @Override
        public long stableHash() {
            return hash(9, source, target, row.ordinal());
        }
    }

    /// Gives a board unit a status.
    record GiveStatus(int source, int target, Status status) implements Effect {

        public GiveStatus {
            Objects.requireNonNull(status, "status");
        }

        @Override
        public long stableHash() {
            return hash(10, source, target, status.ordinal());
        }
    }

    /// Removes a status from a board unit.
    record RemoveStatus(int source, int target, Status status) implements Effect {

        public RemoveStatus {
            Objects.requireNonNull(status, "status");
        }

        @Override
        public long stableHash() {
            return hash(11, source, target, status.ordinal());
        }
    }

    /// Adds a new instance of card `cardId` to `row` of `side` at `index` (`-1` = right end), with
    /// `power` (`-1` = base power) and the extra `statuses` (a [Status] mask) on top of the card's
    /// own; a non-empty `category` is added to it (Infused, "Infuse it with the Cultist category").
    /// Spawning is not playing: no Deploy. Fizzles when the row is full.
    record Spawn(int source, int cardId, int side, Row row, int index, int power, int statuses, String category)
            implements Effect {

        public Spawn {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(category, "category");
        }

        /// Without an added category.
        public Spawn(int source, int cardId, int side, Row row, int index, int power, int statuses) {
            this(source, cardId, side, row, index, power, statuses, "");
        }

        /// A base copy.
        public Spawn(int source, int cardId, int side, Row row, int index) {
            this(source, cardId, side, row, index, -1, 0);
        }

        @Override
        public long stableHash() {
            if (!category.isEmpty()) {
                return hash(12, concat(new int[]{source, cardId, side, row.ordinal(), index, power, statuses}, category));
            }
            return power < 0 && statuses == 0
                    ? hash(12, source, cardId, side, row.ordinal(), index)
                    : hash(12, source, cardId, side, row.ordinal(), index, power, statuses);
        }
    }

    /// Removes every status of a board unit, Vitality and Bleeding included.
    record Purify(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(14, source, target);
        }
    }

    /// Restores up to `amount` lost power of a damaged board unit, never above its base power
    /// (boosts above it stay); [#FULL] heals it completely.
    record Heal(int source, int target, int amount) implements Effect {

        /// Heals all the damage.
        public static final int FULL = -1;

        /// A full heal.
        public Heal(int source, int target) {
            this(source, target, FULL);
        }

        @Override
        public long stableHash() {
            return amount == FULL ? hash(15, source, target) : hash(15, source, target, amount);
        }
    }

    /// Adds Vitality (`turns` > 0) or Bleeding (`turns` < 0) to a board unit; they cancel out.
    record ChangeVitality(int source, int target, int turns) implements Effect {

        @Override
        public long stableHash() {
            return hash(16, source, target, turns);
        }
    }

    /// Moves `target` from `from` (a deck, hand or graveyard) to `row` of `side` at `index` (`-1` =
    /// right end), without playing it: no Deploy, but its "when summoned" ability fires. Fizzles
    /// when the row is full or the card is not in `from` any more.
    record Summon(int source, int target, int side, Row row, int index, Zone from) implements Effect {

        public Summon {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(from, "from");
            if (from != Zone.DECK && from != Zone.HAND && from != Zone.GRAVEYARD) {
                throw new IllegalArgumentException("summons come from a deck, hand or graveyard, not " + from);
            }
        }

        /// From the deck to the right end of the row.
        public Summon(int source, int target, int side, Row row) {
            this(source, target, side, row, -1, Zone.DECK);
        }

        @Override
        public long stableHash() {
            return index < 0 && from == Zone.DECK
                    ? hash(17, source, target, side, row.ordinal())
                    : hash(17, source, target, side, row.ordinal(), index, from.ordinal());
        }
    }

    /// The end of the controller's turn for one board unit: Vitality/Bleeding tick, Patience, then its
    /// turn-end ability fires. A Locked unit's abilities are paused; Bleeding and Vitality are
    /// statuses and still tick. Its Timer counted down before ([TurnEndTimers]).
    record TurnEnd(int source) implements Effect {

        @Override
        public long stableHash() {
            return hash(18, source);
        }
    }

    /// The first step of `player`'s turn end (patch 10.5, ADR 0035): the Timers of their board units
    /// count down in board order, and those reaching 0 trigger, before every other turn-end effect. A
    /// Locked unit's Timer is paused.
    record TurnEndTimers(int source, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(68, source, player);
        }
    }

    /// The second step of `player`'s turn end, after the Timers have resolved: the `TURN_ENDED`
    /// reactions, then [TurnEnd] for each unit on their board now (a unit a Timer Summoned included),
    /// then their leader ability's turn end.
    record TurnEndUnits(int source, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(69, source, player);
        }
    }

    /// Runs `listener`'s "Whenever …" ability for `reaction`, if it is still on the board and not
    /// Locked.
    record React(int source, Reaction reaction, int player, int subject, int amount) implements Effect {

        public React {
            Objects.requireNonNull(reaction, "reaction");
        }

        @Override
        public long stableHash() {
            return hash(19, source, reaction.ordinal(), player, subject, amount);
        }
    }

    /// `player` plays `target` from their deck. A special goes to the graveyard and its effect
    /// resolves; a unit asks for a row (a placement choice) and is played to its right end, Deploy
    /// included. Not the turn's card. Fizzles when `target` left the deck or no row has room.
    record PlayFromDeck(int source, int target, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(20, source, target, player);
        }
    }

    /// Shuffles a board, hand or graveyard card into its owner's deck at a random position (match
    /// PRNG); board data and stats are reset.
    record ShuffleIntoDeck(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(21, source, target);
        }
    }

    /// `player` draws the top card of their deck.
    record Draw(int source, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(13, source, player);
        }
    }

    /// `Seize`: moves a board unit to the right end of the same row on the other side and gives it
    /// Spying; a unit that already had Spying loses it instead. Fizzles when that row is full.
    record Seize(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(22, source, target);
        }
    }

    /// `Duel`: `attacker` and `defender` deal damage equal to their power to each other in turns,
    /// `attacker` first, until one of them is destroyed or leaves the board. Kills by the attacker
    /// count as `source`'s (Deathblow).
    record Duel(int source, int attacker, int defender) implements Effect {

        @Override
        public long stableHash() {
            return hash(23, source, attacker, defender);
        }
    }

    /// Adds `amount` Order charges to a board card that has a limited Order.
    record GainCharges(int source, int target, int amount) implements Effect {

        @Override
        public long stableHash() {
            return hash(24, source, target, amount);
        }
    }

    /// Runs `source`'s Deathblow ability for a unit it destroyed; `victim` already left `zone` of
    /// `side`, where `left` and `right` (`-1` = none) stood next to it.
    record Deathblow(int source, int victim, int side, Zone zone, int left, int right, int excess) implements Effect {

        public Deathblow {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(25, source, victim, side, zone.ordinal(), left, right, excess);
        }
    }

    /// Runs the `index`-th Grace ability of `source`, whose power just reached its threshold.
    record GraceReached(int source, int index) implements Effect {

        @Override
        public long stableHash() {
            return hash(26, source, index);
        }
    }

    /// `Create`: offers `side` up to `offers` distinct random cards from `source`'s creation `step`
    /// (match PRNG); the picked card id goes back to the script. Fizzles without candidates.
    record Create(int source, int step, int side, Zone zone, int offers) implements Effect {

        public Create {
            Objects.requireNonNull(zone, "zone");
            if (offers < 1) {
                throw new IllegalArgumentException("a Create needs at least one offer, got " + offers);
            }
        }

        @Override
        public long stableHash() {
            return hash(27, source, step, side, zone.ordinal(), offers);
        }
    }

    /// "Create and play": a new instance of `cardId` for `player` (with `power`, or its base power
    /// when `-1`), played like a card from the deck; once it is on the board it is given `statuses`
    /// (a [Status] mask, "and give it a Shield"). It is not from the starting deck. If it cannot be
    /// played (no row has room) it stays out of the game.
    record PlayCreated(int source, int cardId, int player, int power, int statuses) implements Effect {

        /// Without extra statuses.
        public PlayCreated(int source, int cardId, int player, int power) {
            this(source, cardId, player, power, 0);
        }

        @Override
        public long stableHash() {
            return statuses == 0
                    ? hash(28, source, cardId, player, power)
                    : hash(28, source, cardId, player, power, statuses);
        }
    }

    /// Asks `side` to pick one of the rows `source`'s script lists for `step` ([RowRef] codes);
    /// nothing happens when there are none. The answer goes back to the script's choice `step`.
    record ChooseRow(int source, int step, int side, Zone zone) implements Effect {

        public ChooseRow {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(29, source, step, side, zone.ordinal());
        }
    }

    /// `player` plays `target` from `zone` (hand or graveyard; either side's graveyard) like a card
    /// from the deck: a special resolves, a unit or artifact asks for a row. Not the turn's card.
    /// Fizzles when `target` is no longer in `zone`.
    record PlayFromZone(int source, int target, int player, Zone zone) implements Effect {

        public PlayFromZone {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(30, source, target, player, zone.ordinal());
        }
    }

    /// Changes the cooldown of a board card's Order by `delta` (negative = reduce), not below 0.
    record ChangeCooldown(int source, int target, int delta) implements Effect {

        @Override
        public long stableHash() {
            return hash(31, source, target, delta);
        }
    }

    /// A new instance of `cardId` for `player`, added to their hand (lost when the hand is full),
    /// put into their deck at `at` (a random position uses the match PRNG) or added to their
    /// graveyard ("Spawn … in your graveyard").
    record CreateInto(int source, int cardId, int player, Zone zone, DeckPosition at) implements Effect {

        public CreateInto {
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(at, "at");
            if (zone != Zone.HAND && zone != Zone.DECK && zone != Zone.GRAVEYARD) {
                throw new IllegalArgumentException("a created card goes to the hand, the deck or the graveyard, not " + zone);
            }
        }

        /// Into the hand, or at a random deck position.
        public CreateInto(int source, int cardId, int player, Zone zone) {
            this(source, cardId, player, zone, DeckPosition.RANDOM);
        }

        @Override
        public long stableHash() {
            return at == DeckPosition.RANDOM
                    ? hash(32, source, cardId, player, zone.ordinal())
                    : hash(32, source, cardId, player, zone.ordinal(), at.ordinal());
        }
    }

    /// `Transform`: `target` becomes a base copy of `cardId` where it is. On the board it keeps its
    /// position and enters anew (the new card's statuses, charges and timer; no Deploy).
    record Transform(int source, int target, int cardId) implements Effect {

        @Override
        public long stableHash() {
            return hash(33, source, target, cardId);
        }
    }

    /// Puts `effect` on `row` of `side` for `turns` turns, replacing the row's current effect.
    record SpawnRowEffect(int source, int side, Row row, RowEffect effect, int turns) implements Effect {

        public SpawnRowEffect {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
            if (turns < 1) {
                throw new IllegalArgumentException("a row effect lasts at least one turn, got " + turns);
            }
        }

        @Override
        public long stableHash() {
            return hash(34, source, side, row.ordinal(), effect.ordinal(), turns);
        }
    }

    /// The start of a turn of `side` for its `row`: the row effect there acts, then counts down.
    /// `source` is `-1` (a row effect is no card), or the card whose ability triggers the effect out of turn
    /// (Rioghan the Undying); its damage is nobody's either way.
    record RowEffectTick(int source, int side, Row row) implements Effect {

        public RowEffectTick {
            Objects.requireNonNull(row, "row");
        }

        @Override
        public long stableHash() {
            return hash(35, source, side, row.ordinal());
        }
    }

    /// Damages one random unit (match PRNG) among the units of `side` on the rows of `rows` (a mask
    /// of `1 << Row.ordinal()`) by `amount`. Queued once per point of "split n damage randomly", so
    /// each point picks among the units still standing. `ignoreArmor`: "ignoring their Armor".
    record DamageRandom(int source, int side, int rows, int amount, boolean ignoreArmor) implements Effect {

        /// Mask of both rows.
        public static final int BOTH_ROWS = 0b11;

        /// Damage that armor absorbs first.
        public DamageRandom(int source, int side, int rows, int amount) {
            this(source, side, rows, amount, false);
        }

        /// Mask of one row.
        public static int rowMask(Row row) {
            return 1 << row.ordinal();
        }

        @Override
        public long stableHash() {
            return ignoreArmor ? hash(36, source, side, rows, amount, 1) : hash(36, source, side, rows, amount);
        }
    }

    /// Runs the script step `step` of `source` (a "then …" part that must wait for the effects
    /// queued before it), with `memo` handed to its context.
    record Continue(int source, int step, int side, Zone zone, int memo) implements Effect {

        public Continue {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(37, source, step, side, zone.ordinal(), memo);
        }
    }

    /// Two board cards trade places (side, row and position). Fizzles unless both are on the board.
    record Swap(int source, int first, int second) implements Effect {

        @Override
        public long stableHash() {
            return hash(38, source, first, second);
        }
    }

    /// "Trigger its end of turn ability": runs `target`'s turn-end ability once, if it is on the
    /// board, has one and is not Locked (no Vitality, Bleeding or Timer tick).
    record TriggerTurnEnd(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(39, source, target);
        }
    }

    /// Moves `target` (from a hand, deck, row or graveyard) to the top or bottom of its owner's deck.
    /// Leaving the board resets it like a shuffle into the deck; a card moved to the top fires its
    /// "when moved to the top of your deck" ability.
    record PutInDeck(int source, int target, boolean top) implements Effect {

        @Override
        public long stableHash() {
            return hash(40, source, target, top ? 1 : 0);
        }
    }

    /// Sets a board unit's Timer to `value`; reaching 0 from a running timer fires it now.
    record SetTimer(int source, int target, int value) implements Effect {

        @Override
        public long stableHash() {
            return hash(41, source, target, value);
        }
    }

    /// Shows `target` to both players (`CardRevealed`); it stays where it is.
    record Reveal(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(42, source, target);
        }
    }

    /// Like [React], for a card that listens from its hand, deck or graveyard (`zone`): runs its
    /// ability if it is still there.
    record ReactInZone(int source, Zone zone, Reaction reaction, int player, int subject, int amount)
            implements Effect {

        public ReactInZone {
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(reaction, "reaction");
        }

        @Override
        public long stableHash() {
            return hash(43, source, zone.ordinal(), reaction.ordinal(), player, subject, amount);
        }
    }

    /// Adds `delta` to `target`'s counter (Patience, Counter, Scenario chapter), not below 0. Works
    /// wherever the card is.
    record ChangeCounter(int source, int target, int delta) implements Effect {

        @Override
        public long stableHash() {
            return hash(44, source, target, delta);
        }
    }

    /// "Reset its Order ability": a board card's Order gets its charges back and its cooldown ends.
    record ResetOrder(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(45, source, target);
        }
    }

    /// "… a random card …" without an offer: picks one of the candidates of `source`'s creation
    /// `step` with the match PRNG and hands it to the creation's callback, as if it had been
    /// chosen. `memo` reaches both as `ctx.memo()`. Nothing happens without candidates.
    record CreateRandom(int source, int step, int side, Zone zone, int memo) implements Effect {

        public CreateRandom {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(46, source, step, side, zone.ordinal(), memo);
        }
    }

    /// `Infuse`: `target` (on the board, in a hand or a deck) gains infused ability `infusion`
    /// (`CardScripts.infusions()`). A Veiled board unit is not affected.
    record Infuse(int source, int target, int infusion) implements Effect {

        @Override
        public long stableHash() {
            return hash(47, source, target, infusion);
        }
    }

    /// "Infuse it with the `category` category": like [Infuse], for a category.
    record AddCategory(int source, int target, String category) implements Effect {

        public AddCategory {
            Objects.requireNonNull(category, "category");
        }

        @Override
        public long stableHash() {
            return hash(48, concat(new int[]{source, target}, category));
        }
    }

    /// Runs the `trigger` ability of infusion `infusion` for the infused card `source`, which was on
    /// `side` in `zone` when it triggered.
    record FireInfusion(int source, int infusion, Trigger trigger, int side, Zone zone) implements Effect {

        public FireInfusion {
            Objects.requireNonNull(trigger, "trigger");
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(49, source, infusion, trigger.ordinal(), side, zone.ordinal());
        }
    }

    /// Like [React] and [ReactInZone], for an infused ability of `source` in `zone`: runs if the
    /// card still carries the infusion there and, on the board, is not Locked.
    record ReactInfusion(int source, int infusion, Zone zone, Reaction reaction, int player, int subject, int amount)
            implements Effect {

        public ReactInfusion {
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(reaction, "reaction");
        }

        @Override
        public long stableHash() {
            return hash(50, source, infusion, zone.ordinal(), reaction.ordinal(), player, subject, amount);
        }
    }

    /// "Draw a card of your choice": `target` moves from its owner's deck to the end of their hand,
    /// like a draw (`CardDrawn`). Fizzles when it left the deck or the hand is full.
    record DrawCard(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(51, source, target);
        }
    }

    /// "Move it back to your hand": `target` (on the board, in a graveyard or a deck) goes to the end
    /// of its owner's hand, reset like a card leaving the board. Fizzles when the hand is full.
    record ReturnToHand(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(52, source, target);
        }
    }

    /// `Discard`: a card in its owner's hand, or deck ("move it to your graveyard", ADR 0029), goes to
    /// their graveyard (banished when Doomed).
    record Discard(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(53, source, target);
        }
    }

    /// Changes the remaining turns of the row effect on `row` of `side` by `delta`; at 0 it ends.
    /// Nothing happens on a row without an effect.
    record ChangeRowEffectTurns(int source, int side, Row row, int delta) implements Effect {

        public ChangeRowEffectTurns {
            Objects.requireNonNull(row, "row");
        }

        @Override
        public long stableHash() {
            return hash(54, source, side, row.ordinal(), delta);
        }
    }

    /// Moves a board unit to the right end of the same row on the other side ("move to the opposite
    /// row"); its statuses, Spying included, stay. Fizzles when that row is full.
    record MoveAcross(int source, int target) implements Effect {

        @Override
        public long stableHash() {
            return hash(55, source, target);
        }
    }

    /// Moves `target` (from a hand, row or graveyard, or another deck) into `player`'s deck at `at`;
    /// the card now belongs to `player` ("Move an enemy unit to the top of your deck", "shuffle self
    /// into your opponent's deck"). Leaving the board resets it like a shuffle.
    record MoveToDeck(int source, int target, int player, DeckPosition at) implements Effect {

        public MoveToDeck {
            Objects.requireNonNull(at, "at");
        }

        @Override
        public long stableHash() {
            return hash(56, source, target, player, at.ordinal());
        }
    }

    /// Removes up to `amount` armor from a card on the board or in a hand ("lose all Armor"). Not
    /// damage: no Exposed.
    record LoseArmor(int source, int target, int amount) implements Effect {

        @Override
        public long stableHash() {
            return hash(57, source, target, amount);
        }
    }

    /// Moves a deck card `delta` positions towards the top (negative: towards the bottom), stopping at
    /// the ends ("move self up by one position in the deck").
    record MoveInDeck(int source, int target, int delta) implements Effect {

        @Override
        public long stableHash() {
            return hash(58, source, target, delta);
        }
    }

    /// Moves a hand card `delta` positions to the right (negative: to the left), stopping at the ends.
    record MoveInHand(int source, int target, int delta) implements Effect {

        @Override
        public long stableHash() {
            return hash(59, source, target, delta);
        }
    }

    /// Sorts `player`'s deck from the highest provision cost on top to the lowest at the bottom; cards
    /// of equal cost keep their order.
    record SortDeck(int source, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(60, source, player);
        }
    }

    /// From now on `player`'s Create effects offer `offers` cards ("For the rest of the game, your
    /// Create effects show you 5 options instead of 3", ADR 0031).
    record SetCreateOffers(int source, int player, int offers) implements Effect {

        public SetCreateOffers {
            if (offers < 1) {
                throw new IllegalArgumentException("a Create offers at least one card, got " + offers);
            }
        }

        @Override
        public long stableHash() {
            return hash(61, source, player, offers);
        }
    }

    /// Marks where the ability opened by an effect of `source` ends in the queue; it does nothing. With
    /// the rule variant `REACTIONS_AFTER_ABILITY` the reactions to that ability's effects are queued
    /// right behind it (ADR 0036).
    record AbilityEnd(int source) implements Effect {

        @Override
        public long stableHash() {
            return hash(71, source);
        }
    }

    /// "At the end of this turn, the Patience value of allied units is increased by `growth` instead":
    /// `player`'s Patience units grow by `growth` at the end of the current turn (the larger value
    /// wins when two abilities set it; Leticia Charbonneau, ADR 0035).
    record SetPatienceGrowth(int source, int player, int growth) implements Effect {

        public SetPatienceGrowth {
            if (growth < 1) {
                throw new IllegalArgumentException("Patience grows by at least 1, got " + growth);
            }
        }

        @Override
        public long stableHash() {
            return hash(70, source, player, growth);
        }
    }

    /// Moves a deck card to the end of `player`'s hand; it now belongs to `player` ("give the other to
    /// your opponent", ADR 0032). Fizzles when the card left the deck or that hand is full.
    record MoveToHand(int source, int target, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(62, source, target, player);
        }
    }

    /// Asks `side` the script's yes/no question `step` (options 1 = yes, 0 = no; ADR 0034).
    record Ask(int source, int step, int side, Zone zone) implements Effect {

        public Ask {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(63, source, step, side, zone.ordinal());
        }
    }

    /// Shuffles `player`'s deck with the match PRNG.
    record ShuffleDeck(int source, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(64, source, player);
        }
    }

    /// `holder` remembers `card` ("choose a unit … Summon the chosen unit", "one of them").
    record Remember(int source, int holder, int card) implements Effect {

        @Override
        public long stableHash() {
            return hash(65, source, holder, card);
        }
    }

    /// `holder` forgets `card` ("then remove it from the list").
    record Forget(int source, int holder, int card) implements Effect {

        @Override
        public long stableHash() {
            return hash(66, source, holder, card);
        }
    }

    /// Moves a card from the board (without destroying it), a hand or a deck to `player`'s graveyard;
    /// it now belongs to `player` ("move self to your opponent's graveyard").
    record SendToGraveyard(int source, int target, int player) implements Effect {

        @Override
        public long stableHash() {
            return hash(67, source, target, player);
        }
    }

    /// "Increase own base power by `amount`" (negative: decrease): the card's base power and its
    /// current power move together, wherever the card is but banished; a board unit at 0 is destroyed.
    record ChangeBasePower(int source, int target, int amount) implements Effect {

        @Override
        public long stableHash() {
            return hash(74, source, target, amount);
        }
    }

    /// `Ambush` (ADR 0111): a face-down `source` turns face up, then its continuation `step` runs with
    /// `memo` (its Ambush or Spring). Fizzles unless `source` is on the board face down, so a condition
    /// met twice before the flip resolves triggers once.
    record Flip(int source, int step, int side, Zone zone, int memo) implements Effect {

        public Flip {
            Objects.requireNonNull(zone, "zone");
        }

        @Override
        public long stableHash() {
            return hash(75, source, step, side, zone.ordinal(), memo);
        }
    }

    /// Moves a board card `delta` positions to the right on its row (negative: to the left), stopping
    /// at the row's ends ("move self to the rightmost position on this row", ADR 0112). The card stays
    /// on its row: no row move, no `UNIT_MOVED`.
    record MoveInRow(int source, int target, int delta) implements Effect {

        @Override
        public long stableHash() {
            return hash(72, source, target, delta);
        }
    }

    /// One unit's share of a row effect's damage: [Damage] from nobody, then the `ROW_EFFECT_DAMAGED` reactions
    /// if it took armor or power ("whenever Rain or Storm damages enemy units"). The reactions' amount packs
    /// `effect` and the damage dealt ([#packed], [#effect(int)], [#dealt(int)]).
    record RowEffectHit(int source, int target, int amount, RowEffect effect) implements Effect {

        private static final int EFFECT_BITS = 8;
        private static final int EFFECT_MASK = (1 << EFFECT_BITS) - 1;

        public RowEffectHit {
            Objects.requireNonNull(effect, "effect");
        }

        /// The `ROW_EFFECT_DAMAGED` amount for `dealt` damage of `effect`.
        public static int packed(RowEffect effect, int dealt) {
            return dealt << EFFECT_BITS | effect.ordinal();
        }

        /// The row effect a `ROW_EFFECT_DAMAGED` amount names.
        public static RowEffect effect(int packed) {
            return RowEffect.values()[packed & EFFECT_MASK];
        }

        /// The damage dealt a `ROW_EFFECT_DAMAGED` amount names.
        public static int dealt(int packed) {
            return packed >>> EFFECT_BITS;
        }

        @Override
        public long stableHash() {
            return hash(73, source, target, amount, effect.ordinal());
        }
    }

    private static int[] concat(int[] values, String text) {
        var all = Arrays.copyOf(values, values.length + 1 + text.length());
        all[values.length] = text.length();
        for (int i = 0; i < text.length(); i++) {
            all[values.length + 1 + i] = text.charAt(i);
        }
        return all;
    }

    private static long hash(int tag, int... values) {
        var h = new Fnv1a64().putInt(tag);
        for (int value : values) {
            h.putInt(value);
        }
        return h.value();
    }
}
