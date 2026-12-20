package io.github.digitalsmile.tavern.cards.script.infusion;

import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.monsters.MonstersCursedToadCards;
import io.github.digitalsmile.tavern.cards.script.monsters.MonstersKeywords;
import io.github.digitalsmile.tavern.cards.script.monsters.MonstersUroborosCards;
import io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords;
import io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelUroborosCards;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GOLDEN_FROTH;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.MAHAKAM_ALE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_CHARITY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_CHASTITY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_DILIGENCE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_HUMILITY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_KINDNESS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_PATIENCE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BLESSING_OF_TEMPERANCE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCursedToadCards.SOVE;

/// The infused abilities cards give each other (keyword `Infused`, ADR 0019), by infusion id. An
/// infused ability runs with the infused card as `ctx.self()` and its controller as `ctx.side()`,
/// so "your" in the quoted text is the infused card's controller. The ids are part of the match
/// state (a bit per id): append only.
public final class Infusions {

    /// "Whenever this unit receives a status, damage self by 1" (Tibor Eggebracht).
    public static final int STATUS_PAIN = 0;
    /// "Whenever this unit receives a boost, damage self by 1" (Tainted Ale).
    public static final int BOOST_PAIN = 1;
    /// "Once both players have passed, damage self by 12" (Sangreal).
    public static final int SANGREAL_DOOM = 2;
    /// "Whenever you play a Cultist, boost self by 1, then increase this value by 1 if it was a
    /// bronze" (The Eternal Eclipse, on the board, in the hand and in the deck). The value grows in
    /// the card's counter.
    public static final int CULTIST_FERVOR = 3;
    /// "After this card is played or Summoned, if you control 3 or more Cultists, damage the
    /// lowest-power Infused enemy unit by 3" (Master of Ceremonies).
    public static final int CEREMONY = 4;
    /// "Whenever your opponent plays a Cultist, damage self by 1. Deathwish: Spawn a base copy of
    /// self on the opposite row, Infuse it with the Cultist category, then set its power to the
    /// number of Cultists your opponent controls" (Eternal Eclipse Initiate).
    public static final int INITIATE_MARK = 5;
    /// "Whenever this unit loses Shield, boost it by 2" (Knight-Errant).
    public static final int SHIELD_GUARD = 6;
    /// "At the end of your turn, boost self by 1" (Squire).
    public static final int SQUIRE_DRILL = 7;
    /// "Whenever your opponent plays a card, damage self by 1" (Eltibald).
    public static final int ELTIBALD_CURSE = 8;
    /// "Whenever a card enters or leaves your deck, damage self by 1" (Toxicologist).
    public static final int TOXIN = 9;
    /// "At the end of your turn, damage self for each active Flanking unit on the opposite row"
    /// (Imperial Fleet).
    public static final int BLOCKADE = 10;
    /// Blessing of Chastity on a leader ability: "At the end of your turn, if your leader ability is
    /// not used, boost the lowest-power allied unit by 1" (not used during that turn, ADR 0020).
    public static final int CHASTITY = 11;
    /// Blessing of Temperance: "After using your leader ability, set the lowest-power allied unit
    /// to 10".
    public static final int TEMPERANCE = 12;
    /// Blessing of Charity: "After using your leader ability, play the lowest-provision unit from
    /// your deck".
    public static final int CHARITY = 13;
    /// Blessing of Diligence: "After using your leader ability, randomly split 6 damage among all
    /// enemy units".
    public static final int DILIGENCE = 14;
    /// Blessing of Kindness: "The first time you play a unit on your side of the battlefield each
    /// turn: if it is odd-power, boost it by 1 for each adjacent even-power unit; if it is
    /// even-power, by 1 for each adjacent odd-power unit". The leader ability's counter holds the
    /// turn it last acted.
    public static final int KINDNESS = 15;
    /// Blessing of Patience: "Cooldown: 8": once the leader ability's charges are used up, it gets
    /// a charge back and goes on Cooldown for 8 turns (ADR 0020).
    public static final int PATIENCE = 16;
    /// Blessing of Humility: "Whenever you pass, boost the lowest-power allied unit by 4".
    public static final int HUMILITY = 17;
    /// "Whenever this unit receives a boost from other abilities, boost self by the same amount"
    /// (Bronwen the Bold, ADR 0031). Its own boost comes from the infused card, so it doesn't echo.
    public static final int BOLD_ECHO = 18;
    /// "Whenever this unit is targeted by Mahakam Ale or Golden Froth, boost self by 2" (Ale of the
    /// Ancestors, ADR 0034).
    public static final int ANCESTRAL_ALE = 19;
    /// `Thrive`: "boost self by 1 whenever you play a unit with higher power" (Nekker Warrior, the
    /// Monsters base set).
    public static final int THRIVE = 20;
    /// `Harmony` (Antherion, the Scoia'tael Cursed Toad set).
    public static final int HARMONY = 21;
    /// `Symbiosis` (Naiad Pondkeeper).
    public static final int SYMBIOSIS = 22;
    /// "Whenever your opponent plays an Elf, damage self by 1" (Trickster).
    public static final int ELVEN_TRICK = 23;
    /// "When this card appears on the battlefield, Spawn Eudora Breckenriggs to the right of self and boost her by 1
    /// for each Zoltan in your starting deck" (Eudora Breckenriggs): after it is played or Summoned.
    public static final int EUDORA = 24;
    /// "Deathwish: Spawn Cataclysm on this row for 1 turn" (Endless Voyage).
    public static final int CATACLYSM_WAKE = 25;
    /// "Deathwish: Spawn Cataclysm on this row for 2 turns" (Deranged Corsair).
    public static final int LONG_CATACLYSM_WAKE = 26;
    /// "Whenever this unit takes damage from other abilities, damage self by the same amount" (Bjorn's Drakkar):
    /// damage a card's ability dealt (armor or power), not damage from nobody.
    public static final int DRAKKAR_GRAPPLE = 27;
    /// "Deathwish: Boost the enemy Sove twice by own base power" (Sove): each Sove on the other side.
    public static final int SOVE_PREY = 28;
    /// "Deathwish: Boost the lowest-power allied unit by 2 and worship Dagon" (Dagon: Promised, the Monsters Cursed
    /// Toad set).
    public static final int WORSHIP = 29;
    /// "At the end of your turn, if there's an enemy Aen Elle Slave Trader with higher power than your own, set own
    /// power to 1, then Lock self" (Aen Elle Slave Trader).
    public static final int SLAVE_MARK = 30;
    /// "If this unit has more than 1 power, whenever your opponent Spawns one or more units, damage self by 1. When own
    /// power reaches 1, Infuse this ability to adjacent units which don't have it" (Acid Spit, the Monsters Uroboros
    /// set).
    public static final int ACID = 31;

    /// Category The Eternal Eclipse's followers share.
    public static final String CULTIST = "Cultist";

    private static final String ELF = "Elf";

    private static final int CULTISTS_FOR_CEREMONY = 3;
    private static final int TEMPERANCE_POWER = 10;
    private static final int DILIGENCE_DAMAGE = 6;
    private static final int PATIENCE_COOLDOWN = 8;
    private static final int HUMILITY_BOOST = 4;
    private static final int ANCESTRAL_ALE_BOOST = 2;
    private static final int LONG_CATACLYSM_TURNS = 2;
    private static final int SOVE_PREY_BOOSTS = 2;

    /// Blessings by card id: the infusion each one gives a leader ability (Renfri, ADR 0020).
    private static final Map<Integer, Integer> BLESSINGS = Map.of(
            BLESSING_OF_CHASTITY, CHASTITY,
            BLESSING_OF_TEMPERANCE, TEMPERANCE,
            BLESSING_OF_CHARITY, CHARITY,
            BLESSING_OF_DILIGENCE, DILIGENCE,
            BLESSING_OF_KINDNESS, KINDNESS,
            BLESSING_OF_PATIENCE, PATIENCE,
            BLESSING_OF_HUMILITY, HUMILITY);

    private Infusions() {
    }

    public static Map<Integer, CardScript> all() {
        var infusions = new TreeMap<Integer, CardScript>();
        infusions.put(STATUS_PAIN, CardScript.builder()
                .whenever(Reaction.STATUS_GAINED, onSelf(ctx -> ctx.damage(ctx.self(), 1))).build());
        infusions.put(BOOST_PAIN, CardScript.builder()
                .whenever(Reaction.BOOSTED, onSelf(ctx -> ctx.damage(ctx.self(), 1))).build());
        infusions.put(SANGREAL_DOOM, CardScript.builder()
                .whenever(Reaction.PLAYER_PASSED, (ctx, _, _, _) -> {
                    if (ctx.state().hasPassed(0) && ctx.state().hasPassed(1)) {
                        ctx.damage(ctx.self(), 12);
                    }
                }).build());
        ReactionAbility fervor = (ctx, player, played, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(played, CULTIST)) {
                ctx.boost(ctx.self(), 1 + ctx.counter());
                if (ctx.state().def(played).color() == CardColor.BRONZE) {
                    ctx.addCounter(ctx.self(), 1);
                }
            }
        };
        infusions.put(CULTIST_FERVOR, CardScript.builder()
                .whenever(Reaction.UNIT_PLAYED, fervor)
                .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, fervor)
                .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, fervor).build());
        Ability ceremony = ctx -> {
            if (cultists(ctx.state(), ctx.side()) >= CULTISTS_FOR_CEREMONY) {
                ctx.lowestOne(ctx.enemyUnits().stream().filter(ctx.state()::infused).toList()).ifPresent(target -> ctx.damage(target, 3));
            }
        };
        infusions.put(CEREMONY, CardScript.builder().deploy(ceremony).summoned(ceremony).build());
        infusions.put(INITIATE_MARK, CardScript.builder()
                .whenever(Reaction.UNIT_PLAYED, (ctx, player, played, _) -> {
                    if (player == ctx.enemy() && ctx.state().hasCategory(played, CULTIST)) {
                        ctx.damage(ctx.self(), 1);
                    }
                })
                .deathwish(ctx -> ctx.row().ifPresent(row -> ctx.spawnWithCategory(ctx.state().def(ctx.self()).id(),
                        ctx.enemy(), row, cultists(ctx.state(), ctx.enemy()) + 1, CULTIST)))
                .build());
        infusions.put(SHIELD_GUARD, CardScript.builder()
                .whenever(Reaction.SHIELD_LOST, onSelf(ctx -> ctx.boost(ctx.self(), 2))).build());
        infusions.put(SQUIRE_DRILL, CardScript.builder().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build());
        ReactionAbility curse = (ctx, player, _, _) -> {
            if (player == ctx.enemy()) {
                ctx.damage(ctx.self(), 1);
            }
        };
        infusions.put(ELTIBALD_CURSE, CardScript.builder()
                .whenever(Reaction.UNIT_PLAYED, curse)
                .whenever(Reaction.SPECIAL_PLAYED, curse)
                .whenever(Reaction.ARTIFACT_PLAYED, curse).build());
        infusions.put(TOXIN, CardScript.builder()
                .whenever(Reaction.DECK_CHANGED, (ctx, player, _, _) -> {
                    if (player == ctx.side()) {
                        ctx.damage(ctx.self(), 1);
                    }
                }).build());
        infusions.put(BLOCKADE, CardScript.builder()
                .turnEnd(ctx -> {
                    int flanking = activeFlanking(ctx);
                    if (flanking > 0) {
                        ctx.damage(ctx.self(), flanking);
                    }
                }).build());
        infusions.put(BOLD_ECHO, CardScript.builder()
                .whenever(Reaction.BOOSTED_BY_OTHER, (ctx, _, subject, amount) -> {
                    if (subject == ctx.self()) {
                        ctx.boost(ctx.self(), amount);
                    }
                }).build());
        infusions.put(ANCESTRAL_ALE, CardScript.builder()
                .whenever(Reaction.TARGETED, (ctx, _, unit, source) -> {
                    int cardId = ctx.state().def(source).id();
                    if (unit == ctx.self() && (cardId == MAHAKAM_ALE || cardId == GOLDEN_FROTH)) {
                        ctx.boost(ctx.self(), ANCESTRAL_ALE_BOOST);
                    }
                }).build());
        infusions.put(THRIVE, MonstersKeywords.thrive(CardScript.builder()).build());
        infusions.put(HARMONY, ScoiataelKeywords.harmony(CardScript.builder()).build());
        infusions.put(SYMBIOSIS, ScoiataelKeywords.symbiosis(CardScript.builder()).build());
        infusions.put(ELVEN_TRICK, CardScript.builder()
                .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                    if (player == ctx.enemy() && ctx.state().hasCategory(unit, ELF)) {
                        ctx.damage(ctx.self(), 1);
                    }
                }).build());
        infusions.put(EUDORA, CardScript.builder()
                .deploy(ScoiataelUroborosCards::eudoraAppears)
                .summoned(ScoiataelUroborosCards::eudoraAppears).build());
        infusions.put(CATACLYSM_WAKE, CardScript.builder().deathwish(ctx -> cataclysmHere(ctx, 1)).build());
        infusions.put(LONG_CATACLYSM_WAKE, CardScript.builder()
                .deathwish(ctx -> cataclysmHere(ctx, LONG_CATACLYSM_TURNS)).build());
        infusions.put(DRAKKAR_GRAPPLE, CardScript.builder()
                .whenever(Reaction.DAMAGED_BY_CARD, (ctx, _, unit, packed) -> {
                    if (unit == ctx.self() && Damage.sourceOf(packed) != ctx.self()) {
                        ctx.damage(ctx.self(), Damage.dealtOf(packed));
                    }
                }).build());
        infusions.put(SOVE_PREY, CardScript.builder()
                .deathwish(ctx -> {
                    var state = ctx.state();
                    int base = state.basePower(ctx.self());
                    Board.units(state, ctx.enemy()).stream().filter(id -> state.def(id).id() == SOVE).forEach(sove -> {
                        for (int i = 0; i < SOVE_PREY_BOOSTS; i++) {
                            ctx.boost(sove, base);
                        }
                    });
                }).build());
        infusions.put(WORSHIP, MonstersCursedToadCards.worshipper());
        infusions.put(SLAVE_MARK, MonstersCursedToadCards.slaveMark());
        infusions.put(ACID, MonstersUroborosCards.acid());
        blessings(infusions);
        return Map.copyOf(infusions);
    }

    /// The infusion a blessing card gives a leader ability.
    ///
    /// @throws IllegalArgumentException if `cardId` is no blessing
    public static int blessing(int cardId) {
        var infusion = BLESSINGS.get(cardId);
        if (infusion == null) {
            throw new IllegalArgumentException("card " + cardId + " is no blessing");
        }
        return infusion;
    }

    /// The blessings' card ids, in card id order.
    public static List<Integer> blessings() {
        return BLESSINGS.keySet().stream().sorted().toList();
    }

    /// The blessings Renfri Infuses a leader ability with. Their abilities run with the leader
    /// ability as `ctx.self()`: an Order part runs after the leader ability's own Order.
    private static void blessings(Map<Integer, CardScript> infusions) {
        infusions.put(CHASTITY, CardScript.builder()
                .turnEnd(ctx -> {
                    if (!ctx.state().leaderUsedThisTurn(ctx.side())) {
                        lowestAlly(ctx).ifPresent(id -> ctx.boost(id, 1));
                    }
                }).build());
        infusions.put(TEMPERANCE, CardScript.builder()
                .order(OrderSpec.once(), ctx -> lowestAlly(ctx).ifPresent(id -> ctx.setPower(id, TEMPERANCE_POWER)))
                .build());
        infusions.put(CHARITY, CardScript.builder()
                .order(OrderSpec.once(), ctx -> {
                    var units = Targets.deckUnits(ctx).reversed();
                    units.stream().min(Comparator.comparingInt(id -> ctx.state().def(id).provision()))
                            .ifPresent(ctx::playFromDeck);
                }).build());
        infusions.put(DILIGENCE, CardScript.builder()
                .order(OrderSpec.once(), ctx -> ctx.splitDamage(ctx.enemy(), DILIGENCE_DAMAGE))
                .build());
        infusions.put(KINDNESS, CardScript.builder()
                .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                    var state = ctx.state();
                    if (player != ctx.side() || state.sideOf(unit) != ctx.side() || !state.zoneOf(unit).isRow()
                            || ctx.counter() == state.turn()) {
                        return;
                    }
                    ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                    boolean odd = state.power(unit) % 2 != 0;
                    long matching = Board.adjacent(state, unit).stream()
                            .filter(id -> (state.power(id) % 2 != 0) != odd).count();
                    ctx.boost(unit, (int) matching);
                }).build());
        infusions.put(PATIENCE, CardScript.builder()
                .order(OrderSpec.once(), ctx -> {
                    if (ctx.state().charges(ctx.self()) == 0) {
                        ctx.gainCharges(ctx.self(), 1);
                        ctx.increaseCooldown(ctx.self(), PATIENCE_COOLDOWN);
                    }
                }).build());
        infusions.put(HUMILITY, CardScript.builder()
                .wheneverIn(Zone.COMMAND, Reaction.PLAYER_PASSED, (ctx, player, _, _) -> {
                    if (player == ctx.side()) {
                        lowestAlly(ctx).ifPresent(id -> ctx.boost(id, HUMILITY_BOOST));
                    }
                }).build());
    }

    /// "the lowest-power allied unit": on a tie [Board#pickTied].
    private static Optional<Integer> lowestAlly(EffectContext ctx) {
        return ctx.lowestOne(ctx.allyUnits());
    }

    /// Cultists on `side`'s rows.
    public static int cultists(GameView state, int side) {
        return (int) Board.units(state, side).stream().filter(id -> state.hasCategory(id, CULTIST)).count();
    }

    /// "Deathwish: Spawn Cataclysm on this row for `turns` turns": the row the infused unit died on, its side.
    private static void cataclysmHere(EffectContext ctx, int turns) {
        ctx.row().ifPresent(row -> ctx.spawnRowEffect(new RowRef(ctx.side(), row).code(), RowEffect.CATACLYSM, turns));
    }

    /// A reaction whose subject must be the infused card itself ("whenever this unit …").
    private static ReactionAbility onSelf(Ability ability) {
        return (ctx, _, subject, _) -> {
            if (subject == ctx.self()) {
                ability.run(ctx);
            }
        };
    }

    /// Flanking units on the row facing the infused card that are next to exactly one card. The
    /// script decides: the `flanking` keyword also marks cards that only mention Flanking.
    private static int activeFlanking(EffectContext ctx) {
        var state = ctx.state();
        var row = ctx.row();
        if (row.isEmpty() || !state.zoneOf(ctx.self()).isRow()) {
            return 0;
        }
        int side = GameState.opponent(state.sideOf(ctx.self()));
        var cards = state.cards(side, row.get().zone());
        int count = 0;
        for (int i = 0; i < cards.length; i++) {
            int neighbours = (i > 0 ? 1 : 0) + (i + 1 < cards.length ? 1 : 0);
            if (neighbours == 1 && ctx.script(cards[i]).map(CardScript::flanking).orElse(false)) {
                count++;
            }
        }
        return count;
    }
}
