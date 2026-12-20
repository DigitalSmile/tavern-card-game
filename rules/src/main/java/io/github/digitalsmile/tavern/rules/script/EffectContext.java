package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Effect.AddCategory;
import io.github.digitalsmile.tavern.rules.effect.Effect.Ask;
import io.github.digitalsmile.tavern.rules.effect.Effect.Banish;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeBasePower;
import io.github.digitalsmile.tavern.rules.effect.Effect.Flip;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCounter;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeRowEffectTurns;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.tavern.rules.effect.Effect.Choose;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChooseRow;
import io.github.digitalsmile.tavern.rules.effect.Effect.Continue;
import io.github.digitalsmile.tavern.rules.effect.Effect.Create;
import io.github.digitalsmile.tavern.rules.effect.Effect.CreateInto;
import io.github.digitalsmile.tavern.rules.effect.Effect.CreateRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.Destroy;
import io.github.digitalsmile.tavern.rules.effect.Effect.Discard;
import io.github.digitalsmile.tavern.rules.effect.Effect.Draw;
import io.github.digitalsmile.tavern.rules.effect.Effect.DrawCard;
import io.github.digitalsmile.tavern.rules.effect.Effect.Duel;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.tavern.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.Heal;
import io.github.digitalsmile.tavern.rules.effect.Effect.Infuse;
import io.github.digitalsmile.tavern.rules.effect.Effect.LoseArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.Move;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.Forget;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveAcross;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInRow;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveToDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveToHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayCreated;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayFromDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayFromZone;
import io.github.digitalsmile.tavern.rules.effect.Effect.Purify;
import io.github.digitalsmile.tavern.rules.effect.Effect.PutInDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.React;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReactInfusion;
import io.github.digitalsmile.tavern.rules.effect.Effect.Remember;
import io.github.digitalsmile.tavern.rules.effect.Effect.RemoveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReturnToHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectTick;
import io.github.digitalsmile.tavern.rules.effect.Effect.Reveal;
import io.github.digitalsmile.tavern.rules.effect.Effect.Seize;
import io.github.digitalsmile.tavern.rules.effect.Effect.SendToGraveyard;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetCreateOffers;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetPatienceGrowth;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetPower;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetTimer;
import io.github.digitalsmile.tavern.rules.effect.Effect.ShuffleDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.ShuffleIntoDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.SortDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.Spawn;
import io.github.digitalsmile.tavern.rules.effect.Effect.SpawnRowEffect;
import io.github.digitalsmile.tavern.rules.effect.Effect.Summon;
import io.github.digitalsmile.tavern.rules.effect.Effect.Swap;
import io.github.digitalsmile.tavern.rules.effect.Effect.Transform;
import io.github.digitalsmile.tavern.rules.effect.Effect.TriggerTurnEnd;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// What a script sees and does while one of its abilities runs.
///
/// Reads go straight to the state; changes are only *queued* (in call order) and applied by the
/// engine afterwards, depth-first, so a script never mutates the state itself.
public final class EffectContext {

    private static final ScriptTable NO_SCRIPTS = ScriptTable.of(CardScripts.NONE);

    private final ScriptTable scripts;
    private final GameState state;
    private final int self;
    private final int side;
    private final Zone zone;
    private final List<Effect> out;
    private final int memo;
    private final List<Integer> offers;

    /// @param self  instance running the ability
    /// @param side  its controller when the ability started
    /// @param zone  where it was when the ability started
    /// @param out   receives the queued effects
    public EffectContext(GameState state, int self, int side, Zone zone, List<Effect> out) {
        this(state, self, side, zone, out, PendingChoice.NO_MEMO);
    }

    /// @param memo the value attached to the question or continuation being answered
    public EffectContext(GameState state, int self, int side, Zone zone, List<Effect> out, int memo) {
        this(NO_SCRIPTS, state, self, side, zone, out, memo);
    }

    /// @param scripts the engine's scripts, for [#script(int)]
    public EffectContext(ScriptTable scripts, GameState state, int self, int side, Zone zone, List<Effect> out,
                         int memo) {
        this(scripts, state, self, side, zone, out, memo, List.of());
    }

    /// @param offers the card ids a Create offered, for its callback ([#offers()])
    public EffectContext(ScriptTable scripts, GameState state, int self, int side, Zone zone, List<Effect> out,
                         int memo, List<Integer> offers) {
        this.offers = List.copyOf(offers);
        this.scripts = scripts;
        this.state = state;
        this.self = self;
        this.side = side;
        this.zone = zone;
        this.out = out;
        this.memo = memo;
    }

    // ---------------------------------------------------------------- reads

    /// The match, read-only: a script changes it only through the effects this context queues.
    public GameView state() {
        return state;
    }

    public int self() {
        return self;
    }

    /// The ability's controller.
    public int side() {
        return side;
    }

    public int enemy() {
        return opponent(side);
    }

    /// Where the card was when the ability started.
    public Zone zone() {
        return zone;
    }

    /// The value attached to the question being answered ([#choose(int, int)]) or the step being
    /// run ([#then(int, int)]); `PendingChoice.NO_MEMO` without one.
    public int memo() {
        return memo;
    }

    /// In a Create's callback: the card ids it offered, the picked one included ("move the rest to the
    /// bottom of your deck"); empty elsewhere.
    public List<Integer> offers() {
        return offers;
    }

    /// The row the card was on when the ability started; empty for specials.
    public Optional<Row> row() {
        return zone.row();
    }

    /// The zone the card was played from, if it is a board unit that was played ("if played from the
    /// graveyard"): [GameState#playedFrom].
    public Optional<Zone> playedFrom() {
        return state.playedFrom(self);
    }

    public List<Integer> allyUnits() {
        return Board.units(state, side);
    }

    /// Allied units without the card itself.
    public List<Integer> otherAllyUnits() {
        return allyUnits().stream().filter(id -> id != self).toList();
    }

    public List<Integer> enemyUnits() {
        return Board.units(state, enemy());
    }

    public List<Integer> allUnits() {
        return Board.units(state);
    }

    /// Units on both sides without the card itself.
    public List<Integer> otherUnits() {
        return allUnits().stream().filter(id -> id != self).toList();
    }

    /// Units next to the card, if it is on the board.
    public List<Integer> adjacent() {
        return Board.adjacent(state, self);
    }

    /// Units on the row the card was on (including itself if still there). For a Disloyal unit
    /// that is the opponent's row it was played on.
    public List<Integer> thisRow() {
        int rowSide = Board.isOnBoard(state, self) ? state.sideOf(self) : side;
        return row().map(r -> Board.row(state, rowSide, r)).orElse(List.of());
    }

    /// The enemy row facing the card's row (melee faces melee).
    public List<Integer> oppositeRow() {
        int rowSide = Board.isOnBoard(state, self) ? state.sideOf(self) : side;
        return row().map(r -> Board.row(state, GameState.opponent(rowSide), r)).orElse(List.of());
    }

    /// Cards in the controller's hand, in hand order.
    public List<Integer> hand() {
        return ids(state.cards(side, Zone.HAND));
    }

    /// Cards in the controller's deck, bottom to top.
    public List<Integer> deck() {
        return ids(state.cards(side, Zone.DECK));
    }

    /// Instances `player` had in their starting deck (main cards, wherever they are now), by id.
    public List<Integer> startingDeck(int player) {
        var ids = new ArrayList<Integer>();
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && state.owner(id) == player) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// In a Deathwish: the allied units that stood next to the unit when it was destroyed and are
    /// still on the board ("Deathwish: Boost adjacent allied units"); empty elsewhere.
    public List<Integer> neighboursAtDeath() {
        if (memo == PendingChoice.NO_MEMO) {
            return List.of();
        }
        var ids = new ArrayList<Integer>(2);
        for (int id : new int[]{Fire.leftOf(memo), Fire.rightOf(memo)}) {
            if (id >= 0 && id < state.instanceCount() && Board.isOnBoard(state, id) && state.sideOf(id) == side) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// In a Summoned ability: the zone the card was summoned from ("when Summoned from the graveyard"); empty
    /// elsewhere.
    public Optional<Zone> summonedFrom() {
        return memo >= 0 && memo < Zone.values().length && state.zoneOf(self).isRow()
                ? Optional.of(Zone.values()[memo]) : Optional.empty();
    }

    /// The script of an instance's card, if it has one: what the card really does, where its
    /// keywords only say what its text mentions ("a unit with an Order", "an active Flanking unit").
    public Optional<CardScript> script(int id) {
        return scripts.find(state.def(id).id());
    }

    /// The card's own counter: its Patience value, Counters removed or Scenario chapter reached.
    public int counter() {
        return state.counter(self);
    }

    /// One of `options` picked with the match PRNG ("a random enemy unit"); empty when there are
    /// none. Drawing advances the PRNG, which is part of the state, so replays stay exact.
    public Optional<Integer> random(List<Integer> options) {
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(state.rng().nextInt(options.size())));
    }

    /// Up to `count` distinct `options` picked with the match PRNG, in draw order ("3 random enemy
    /// units"); all of them when there are no more than `count`, still in a random order.
    public List<Integer> random(List<Integer> options, int count) {
        var pool = new ArrayList<>(options);
        var picks = new ArrayList<Integer>(Math.min(count, pool.size()));
        while (picks.size() < count && !pool.isEmpty()) {
            picks.add(pool.remove(state.rng().nextInt(pool.size())));
        }
        return List.copyOf(picks);
    }

    /// The unit a single-target "highest-power" effect picks among `ids` ([Board#highestOne]): with rule
    /// variant `RANDOM_TIES` a tie draws from the match PRNG, which is why it is not a read of [#state()].
    public Optional<Integer> highestOne(Collection<Integer> ids) {
        return Board.highestOne(state, ids);
    }

    /// The unit a single-target "lowest-power" effect picks among `ids` ([Board#lowestOne]); see
    /// [#highestOne].
    public Optional<Integer> lowestOne(Collection<Integer> ids) {
        return Board.lowestOne(state, ids);
    }

    /// One of `tied` ([Board#pickTied]): the first, or with rule variant `RANDOM_TIES` one drawn from the match
    /// PRNG.
    public Optional<Integer> pickTied(List<Integer> tied) {
        return Board.pickTied(state, tied);
    }

    // ---------------------------------------------------------------- queued effects

    /// Adds `delta` to `target`'s counter (not below 0), wherever the card is.
    public void addCounter(int target, int delta) {
        out.add(new ChangeCounter(self, target, delta));
    }

    /// `Infuse`: `target` (board, hand or deck) gains infused ability `infusion`.
    public void infuse(int target, int infusion) {
        out.add(new Infuse(self, target, infusion));
    }

    /// "Infuse it with the `category` category".
    public void infuseCategory(int target, String category) {
        out.add(new AddCategory(self, target, category));
    }

    /// Spawns `cardId` at the right end of `row` of `side` with `power` (`-1` = base) and
    /// `category` added ("Spawn a base copy …, Infuse it with the Cultist category").
    public void spawnWithCategory(int cardId, int side, Row row, int power, String category) {
        out.add(new Spawn(self, cardId, side, row, -1, power, 0, category));
    }

    /// "Reset its Order ability": the board card's Order gets its charges back and its cooldown ends.
    public void resetOrder(int target) {
        out.add(new ResetOrder(self, target));
    }

    /// "… a random …" from the script's creation `step` without an offer: one candidate, drawn
    /// with the match PRNG, goes to the creation's callback ("Spawn a random unit with the same
    /// provision cost"). `memo` reaches both as [#memo()].
    public void createRandom(int step, int memo) {
        out.add(new CreateRandom(self, step, side, zone, memo));
    }

    public void damage(int target, int amount) {
        out.add(new Damage(self, target, amount, false));
    }

    public void damageIgnoringArmor(int target, int amount) {
        out.add(new Damage(self, target, amount, true));
    }

    public void boost(int target, int amount) {
        out.add(new Boost(self, target, amount));
    }

    /// "Increase own base power by `amount`" (Morvudd, Veteran; negative for Fiend's decrease): base and
    /// current power move together, wherever the card is but banished.
    public void increaseBasePower(int target, int amount) {
        out.add(new ChangeBasePower(self, target, amount));
    }

    public void gainArmor(int target, int amount) {
        out.add(new GainArmor(self, target, amount));
    }

    public void setPower(int target, int value) {
        out.add(new SetPower(self, target, value));
    }

    /// Sets the target's power back to its base power.
    public void reset(int target) {
        setPower(target, state.basePower(target));
    }

    public void destroy(int target) {
        out.add(new Destroy(self, target));
    }

    public void banish(int target) {
        out.add(new Banish(self, target));
    }

    public void move(int target, Row row) {
        out.add(new Move(self, target, row));
    }

    public void give(int target, Status status) {
        out.add(new GiveStatus(self, target, status));
    }

    public void remove(int target, Status status) {
        out.add(new RemoveStatus(self, target, status));
    }

    /// Spawns card `cardId` at the right end of `row` of `side`.
    public void spawn(int cardId, int side, Row row) {
        spawnAt(cardId, side, row, -1);
    }

    public void spawnAt(int cardId, int side, Row row, int index) {
        out.add(new Spawn(self, cardId, side, row, index));
    }

    /// Spawns card `cardId` at `index` of `row` of `side` (`-1` = right end) with `power` (`-1` =
    /// base) and `statuses` on top of its own ("Spawn a 1-power Locked copy").
    public void spawnAt(int cardId, int side, Row row, int index, int power, Status... statuses) {
        out.add(new Spawn(self, cardId, side, row, index, power, Status.mask(statuses)));
    }

    /// Removes every status, Vitality and Bleeding included.
    public void purify(int target) {
        out.add(new Purify(self, target));
    }

    /// Restores a damaged unit to its base power.
    public void heal(int target) {
        out.add(new Heal(self, target));
    }

    /// "Heal a unit by `amount`": restores up to `amount` lost power.
    public void heal(int target, int amount) {
        out.add(new Heal(self, target, amount));
    }

    /// "Lose `amount` Armor" (not damage).
    public void loseArmor(int target, int amount) {
        out.add(new LoseArmor(self, target, amount));
    }

    /// "Move to the opposite row": the same row on the other side, statuses kept (unlike Seize).
    public void moveAcross(int target) {
        out.add(new MoveAcross(self, target));
    }

    /// Moves a deck card `delta` positions towards the top ("move self up by one position").
    public void moveInDeck(int target, int delta) {
        out.add(new MoveInDeck(self, target, delta));
    }

    /// Moves a hand card `delta` positions to the right ("move self one position to the right").
    public void moveInHand(int target, int delta) {
        out.add(new MoveInHand(self, target, delta));
    }

    /// Moves a board card `delta` positions to the right on its row (negative: to the left), stopping
    /// at the ends; it does not change rows ("move self to the rightmost position on this row").
    public void moveInRow(int target, int delta) {
        out.add(new MoveInRow(self, target, delta));
    }

    /// Sorts `player`'s deck: the highest provision cost on top.
    public void sortDeck(int player) {
        out.add(new SortDeck(self, player));
    }

    /// "Repeat the Deploy ability" of `target`, as this ability's controller.
    public void repeatDeploy(int target) {
        out.add(new Fire(target, Trigger.DEPLOY, side, state.zoneOf(target)));
    }

    /// "Trigger `target`'s Deathwish ability" while it stays on the board: the Deathwish runs for
    /// the unit's own side from the row it is on (Abaya).
    public void triggerDeathwish(int target) {
        out.add(new Fire(target, Trigger.DEATHWISH, state.sideOf(target), state.zoneOf(target)));
    }

    /// Moves `target` into `player`'s deck at `at`; it becomes `player`'s card ("Move an enemy unit to
    /// the top of your deck").
    public void moveToDeck(int target, int player, DeckPosition at) {
        out.add(new MoveToDeck(self, target, player, at));
    }

    /// `Vitality (turns)`: boost by 1 at the end of each of its controller's turns.
    public void giveVitality(int target, int turns) {
        out.add(new ChangeVitality(self, target, turns));
    }

    /// `Bleeding (turns)`: damage by 1, ignoring armor, at the end of each of its controller's turns.
    public void giveBleeding(int target, int turns) {
        out.add(new ChangeVitality(self, target, -turns));
    }

    /// Summons `target` from a deck to the right end of `row` on the controller's side.
    public void summon(int target, Row row) {
        out.add(new Summon(self, target, side, row));
    }

    /// Summons `target` from `from` (the controller's hand, deck or graveyard) to `index` of `row`
    /// (`-1` = right end) on the controller's side.
    public void summonFrom(int target, Zone from, Row row, int index) {
        out.add(new Summon(self, target, side, row, index, from));
    }

    /// Plays `target` from the controller's deck (a unit asks for its row).
    public void playFromDeck(int target) {
        out.add(new PlayFromDeck(self, target, side));
    }

    /// Plays `target` from the controller's hand (not the turn's card; a unit asks for its row).
    public void playFromHand(int target) {
        out.add(new PlayFromZone(self, target, side, Zone.HAND));
    }

    /// Plays `target` from a graveyard (either player's) for the controller.
    public void playFromGraveyard(int target) {
        out.add(new PlayFromZone(self, target, side, Zone.GRAVEYARD));
    }

    /// Plays `target` from a graveyard (either player's) for `player` ("they also replay Lara Dorren from your
    /// graveyard"): a unit asks `player` for its row.
    public void playFromGraveyard(int target, int player) {
        out.add(new PlayFromZone(self, target, player, Zone.GRAVEYARD));
    }

    /// The board card `target` hears `reaction` once more, with `player`, `subject` and `amount`, as if the event had
    /// happened again: its own "Whenever …" ability and its infusions', no other card's ("this unit triggers Thrive
    /// an additional time", Orchard Mantrap). Nothing for a card that is Locked or off the board by then.
    public void hearAgain(int target, Reaction reaction, int player, int subject, int amount) {
        out.add(new React(target, reaction, player, subject, amount));
        var at = state.zoneOf(target);
        int mask = state.infusions(target);
        for (int infusion = 0; mask != 0; infusion++, mask >>>= 1) {
            if ((mask & 1) != 0) {
                out.add(new ReactInfusion(target, infusion, at, reaction, player, subject, amount));
            }
        }
    }

    /// Reduces the cooldown of a board card's Order by `turns` (not below 0).
    public void reduceCooldown(int target, int turns) {
        out.add(new ChangeCooldown(self, target, -turns));
    }

    /// Puts the Order of a board card or a leader ability on Cooldown for `turns` more turns.
    public void increaseCooldown(int target, int turns) {
        out.add(new ChangeCooldown(self, target, turns));
    }

    /// Creates `cardId` into the controller's hand (lost if the hand is full).
    public void createInHand(int cardId) {
        createInHand(cardId, side);
    }

    /// Creates `cardId` into `player`'s hand ("add it to your opponent's hand").
    public void createInHand(int cardId, int player) {
        out.add(new CreateInto(self, cardId, player, Zone.HAND));
    }

    /// Creates `cardId` and shuffles it into the controller's deck.
    public void createInDeck(int cardId) {
        out.add(new CreateInto(self, cardId, side, Zone.DECK));
    }

    /// Creates `cardId` in the controller's graveyard ("Spawn the other in your graveyard").
    public void createInGraveyard(int cardId) {
        out.add(new CreateInto(self, cardId, side, Zone.GRAVEYARD));
    }

    /// Creates `cardId` at `at` of `player`'s deck ("Spawn a base copy … at the bottom of your deck").
    public void createInDeck(int cardId, int player, DeckPosition at) {
        out.add(new CreateInto(self, cardId, player, Zone.DECK, at));
    }

    /// Moves `target` to the top of its owner's deck (from a hand, the deck, a row or a graveyard).
    public void putOnTop(int target) {
        out.add(new PutInDeck(self, target, true));
    }

    /// Moves `target` to the bottom of its owner's deck.
    public void putOnBottom(int target) {
        out.add(new PutInDeck(self, target, false));
    }

    /// Moves deck card `target` into `player`'s hand; it becomes theirs ("give the other to your
    /// opponent"). Not into a full hand.
    public void moveToHand(int target, int player) {
        out.add(new MoveToHand(self, target, player));
    }

    /// Shows `target` to both players.
    public void reveal(int target) {
        out.add(new Reveal(self, target));
    }

    /// Two board cards trade places.
    public void swap(int first, int second) {
        out.add(new Swap(self, first, second));
    }

    /// "Trigger its end of turn ability" of a board unit.
    public void triggerTurnEnd(int target) {
        out.add(new TriggerTurnEnd(self, target));
    }

    /// Sets a board unit's Timer; 0 fires a running timer now.
    public void setTimer(int target, int value) {
        out.add(new SetTimer(self, target, value));
    }

    /// Puts `effect` on the row a [RowRef] code stands for, for `turns` turns.
    public void spawnRowEffect(int rowCode, RowEffect effect, int turns) {
        var ref = RowRef.of(rowCode);
        out.add(new SpawnRowEffect(self, ref.side(), ref.row(), effect, turns));
    }

    /// "Trigger the row effect" on the row a [RowRef] code stands for: it acts and loses a turn, as at the start
    /// of its row owner's turn; nothing without one ("trigger all remaining Rain", Rioghan the Undying).
    public void triggerRowEffect(int rowCode) {
        var ref = RowRef.of(rowCode);
        out.add(new RowEffectTick(self, ref.side(), ref.row()));
    }

    /// "Split `amount` damage randomly between all units of `side`": one random unit per point.
    public void splitDamage(int side, int amount) {
        for (int i = 0; i < amount; i++) {
            out.add(new DamageRandom(self, side, DamageRandom.BOTH_ROWS, 1));
        }
    }

    /// "Split `amount` damage randomly between all units of `side`, ignoring their Armor".
    public void splitDamageIgnoringArmor(int side, int amount) {
        for (int i = 0; i < amount; i++) {
            out.add(new DamageRandom(self, side, DamageRandom.BOTH_ROWS, 1, true));
        }
    }

    /// "Split `amount` damage randomly between all units on" the row a [RowRef] code stands for.
    public void splitDamageOnRow(int rowCode, int amount) {
        var ref = RowRef.of(rowCode);
        for (int i = 0; i < amount; i++) {
            out.add(new DamageRandom(self, ref.side(), DamageRandom.rowMask(ref.row()), 1));
        }
    }

    /// Queues the script's continuation `step`: it runs after everything queued before it.
    public void then(int step) {
        then(step, PendingChoice.NO_MEMO);
    }

    /// Queues continuation `step` with `memo` ([#memo()] in the step).
    public void then(int step, int memo) {
        out.add(new Continue(self, step, side, zone, memo));
    }

    /// `Ambush` and `Spring` (ADR 0111): this face-down card turns face up, then continuation `step` runs
    /// (the ability's effect). Nothing happens if it is face up by then.
    public void flip(int step) {
        flip(step, PendingChoice.NO_MEMO);
    }

    /// [#flip(int)] with `memo` ([#memo()] in the step), e.g. the card that met the condition.
    public void flip(int step, int memo) {
        out.add(new Flip(self, step, side, zone, memo));
    }

    /// Whether this card lies face down on the board (`Ambush`, ADR 0111).
    public boolean faceDown() {
        return zone.isRow() && state.zoneOf(self).isRow() && state.faceDown(self);
    }

    /// `Transform`: `target` becomes a base copy of `cardId`.
    public void transform(int target, int cardId) {
        out.add(new Transform(self, target, cardId));
    }

    /// Shuffles `target` into its owner's deck.
    public void shuffleIntoDeck(int target) {
        out.add(new ShuffleIntoDeck(self, target));
    }

    public void draw(int player) {
        out.add(new Draw(self, player));
    }

    /// "Move it back to your hand": `target` goes from the board, a graveyard or a deck to its
    /// owner's hand.
    public void returnToHand(int target) {
        out.add(new ReturnToHand(self, target));
    }

    /// `Discard`: a hand card goes to its owner's graveyard.
    public void discard(int target) {
        out.add(new Discard(self, target));
    }

    /// "Move it to your graveyard": a hand or deck card goes to its owner's graveyard (the same
    /// effect as [#discard(int)], which only ever names hand cards).
    public void moveToGraveyard(int target) {
        out.add(new Discard(self, target));
    }

    /// Lengthens (`delta` > 0) or shortens the row effect on the row a [RowRef] code stands for.
    public void changeRowEffect(int rowCode, int delta) {
        var ref = RowRef.of(rowCode);
        out.add(new ChangeRowEffectTurns(self, ref.side(), ref.row(), delta));
    }

    /// Summons `target` from its deck to the right end of `row` on `player`'s side ("each player
    /// Summons …").
    public void summonFor(int target, int player, Row row) {
        out.add(new Summon(self, target, player, row));
    }

    /// "Draw a card of your choice": `target` goes from its owner's deck to their hand.
    public void drawCard(int target) {
        out.add(new DrawCard(self, target));
    }

    /// The instance of the controller's leader ability (in their command zone).
    public int leader() {
        return state.leaderInstance(side);
    }

    /// `Poison`: a unit that already has Poison is destroyed.
    public void poison(int target) {
        give(target, Status.POISON);
    }

    /// `Seize`: moves the unit to the same row on the other side and gives it Spying (or removes
    /// Spying it already had).
    public void seize(int target) {
        out.add(new Seize(self, target));
    }

    /// `Duel`: this card against `target`, this card striking first.
    public void duel(int target) {
        duel(self, target);
    }

    /// `Duel` between two units, `attacker` striking first; its kills count as this card's.
    public void duel(int attacker, int defender) {
        out.add(new Duel(self, attacker, defender));
    }

    /// Adds Order charges to a board card with a limited Order.
    public void gainCharges(int target, int amount) {
        out.add(new GainCharges(self, target, amount));
    }

    /// `Create`: offers this ability's controller [GameState#createOffers] random cards (normally
    /// [GameState#DEFAULT_CREATE_OFFERS]) from the script's creation `step`; the picked card id goes to the creation's
    /// callback.
    public void create(int step) {
        create(step, state.createOffers(side));
    }

    /// Like [#create(int)] with exactly `offers` random offers (fewer when the source is smaller), whatever
    /// [GameState#createOffers] says ("3 of its 5 abilities at random").
    public void create(int step, int offers) {
        out.add(new Create(self, step, side, zone, offers));
    }

    /// "For the rest of the game, your Create effects show you `offers` options".
    public void setCreateOffers(int offers) {
        out.add(new SetCreateOffers(self, side, offers));
    }

    /// "At the end of this turn, the Patience value of allied units is increased by `growth` instead"
    /// (of 1).
    public void setPatienceGrowth(int growth) {
        out.add(new SetPatienceGrowth(self, side, growth));
    }

    /// Like [#create(int)], but every candidate is offered, in the creation's order, without a
    /// random draw ("Spawn and play a base copy of a bronze Soldier from your starting deck").
    public void chooseCard(int step) {
        out.add(new Create(self, step, side, zone, Integer.MAX_VALUE));
    }

    /// "Create and play": a new instance of `cardId` for the controller, played like a card from the
    /// deck (a unit asks for its row).
    public void createAndPlay(int cardId) {
        createAndPlay(cardId, -1);
    }

    /// "Create and play a `power`-power copy".
    public void createAndPlay(int cardId, int power) {
        out.add(new PlayCreated(self, cardId, side, power));
    }

    /// "Create and play … and give it a Shield": `power` `-1` keeps the base power.
    public void createAndPlay(int cardId, int power, Status... statuses) {
        out.add(new PlayCreated(self, cardId, side, power, Status.mask(statuses)));
    }

    /// Asks this ability's controller the script's question `step`.
    public void choose(int step) {
        out.add(new Choose(self, step, side, zone));
    }

    /// Asks question `step` with `memo` attached: its option list and its answer read it as
    /// [#memo()] ("Choose an enemy unit, then damage an adjacent one by its power").
    public void choose(int step, int memo) {
        out.add(new Choose(self, step, side, zone, 1, List.of(), memo));
    }

    /// "You may …": like [#choose(int, int)], with `PendingChoice.DECLINE` as an extra option that picks
    /// nothing (ADR 0034).
    public void chooseOptional(int step, int memo) {
        out.add(new Choose(self, step, side, zone, 1, List.of(), memo, true));
    }

    /// "Up to `picks`": like [#chooseUpTo(int, int)], but each pick may be declined, which ends it.
    public void chooseUpToOptional(int step, int picks) {
        out.add(new Choose(self, step, side, zone, picks, List.of(), PendingChoice.NO_MEMO, true));
    }

    /// The answers of a yes/no question ([#ask(int)]): 1 = yes, 0 = no.
    public static final List<Integer> YES_NO = List.of(1, 0);

    /// Asks the controller the script's yes/no question `step`; its choice lists [#YES_NO] and gets
    /// 1 or 0 back.
    public void ask(int step) {
        out.add(new Ask(self, step, side, zone));
    }

    /// Shuffles `player`'s deck.
    public void shuffleDeck(int player) {
        out.add(new ShuffleDeck(self, player));
    }

    /// The card remembers `card` ([GameState#remembered(int)]).
    public void remember(int card) {
        out.add(new Remember(self, self, card));
    }

    /// The card forgets `card`.
    public void forget(int card) {
        out.add(new Forget(self, self, card));
    }

    /// Moves `target` (board, hand or deck) to `player`'s graveyard; it becomes theirs.
    public void sendToGraveyard(int target, int player) {
        out.add(new SendToGraveyard(self, target, player));
    }

    /// Summons `target` from `from` to the right end of `row` on `player`'s side ("Summon self to a
    /// random enemy row").
    public void summonFrom(int target, Zone from, int player, Row row) {
        out.add(new Summon(self, target, player, row, -1, from));
    }

    /// Asks this ability's controller the script's row question `step`: its choice lists [RowRef]
    /// codes ([#rows(int)]) and gets the picked code back.
    public void chooseRow(int step) {
        out.add(new ChooseRow(self, step, side, zone));
    }

    /// The codes of both rows of `side`, melee first ("an allied row", "an enemy row").
    public List<Integer> rows(int side) {
        return List.of(new RowRef(side, Row.MELEE).code(), new RowRef(side, Row.RANGED).code());
    }

    /// The codes of all four rows, the controller's first ("a row").
    public List<Integer> allRows() {
        var codes = new ArrayList<>(rows(side));
        codes.addAll(rows(enemy()));
        return codes;
    }

    /// Units on the row a [RowRef] code stands for, in board order.
    public List<Integer> unitsOn(int rowCode) {
        var ref = RowRef.of(rowCode);
        return Board.row(state, ref.side(), ref.row());
    }

    /// Asks question `step` up to `picks` times with distinct answers ("damage 3 enemy units");
    /// each answer is applied before the next pick, and it stops when no option is left.
    public void chooseUpTo(int step, int picks) {
        out.add(new Choose(self, step, side, zone, picks, List.of()));
    }

    private static List<Integer> ids(int[] cards) {
        var ids = new ArrayList<Integer>(cards.length);
        for (int id : cards) {
            ids.add(id);
        }
        return ids;
    }
}
