package io.github.digitalsmile.gwent.cards.script.infusion;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Map;
import java.util.TreeMap;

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

    /// Category The Eternal Eclipse's followers share.
    public static final String CULTIST = "Cultist";

    private static final int CULTISTS_FOR_CEREMONY = 3;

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
                Board.lowestPower(ctx.state(), ctx.enemyUnits().stream().filter(ctx.state()::infused).toList())
                        .stream().findFirst().ifPresent(target -> ctx.damage(target, 3));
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
        return Map.copyOf(infusions);
    }

    /// Cultists on `side`'s rows.
    public static int cultists(GameState state, int side) {
        return (int) Board.units(state, side).stream().filter(id -> state.hasCategory(id, CULTIST)).count();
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
