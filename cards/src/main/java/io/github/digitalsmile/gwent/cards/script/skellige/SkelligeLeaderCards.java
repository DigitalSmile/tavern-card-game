package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;

/// The Skellige leader abilities of the base set besides Reckless Flurry (the starter deck): Battle
/// Trance, Onslaught, Rage of the Sea and Blaze of Glory. Each entry quotes the card text it
/// implements.
public final class SkelligeLeaderCards {

    public static final int BATTLE_TRANCE = 200159;
    public static final int ONSLAUGHT = 200160;
    public static final int RAGE_OF_THE_SEA = 201597;
    public static final int BLAZE_OF_GLORY = 202576;

    private static final String ALCHEMY = "Alchemy";
    private static final String PIRATE = "Pirate";
    private static final String SHIP = "Ship";
    private static final int ONSLAUGHT_DAMAGE = 3;
    private static final int RAIN_TURNS = 2;

    private SkelligeLeaderCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Spawn and play Mardroeme. Whenever you play an Alchemy card, Heal a random allied unit by 1.
                // (A random damaged allied unit: healing a whole one does nothing.)
                card(BATTLE_TRANCE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(MARDROEME))
                        .wheneverIn(Zone.COMMAND, Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(special, ALCHEMY)) {
                                ctx.random(ctx.allyUnits().stream()
                                                .filter(id -> SkelligeKeywords.damaged(ctx.state(), id)).toList())
                                        .ifPresent(id -> ctx.heal(id, 1));
                            }
                        })),
                // Order: Damage an enemy unit by 3. Charges: 2. Whenever an enemy unit becomes damaged, give all
                // Pirates and Ships in your hand 1 Armor. (A unit becomes damaged when damage takes it below its
                // base power while it was at or above it; a unit the damage destroys never becomes damaged.)
                card(ONSLAUGHT, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ONSLAUGHT_DAMAGE))
                        .wheneverIn(Zone.COMMAND, Reaction.UNIT_DAMAGED, (ctx, player, unit, amount) -> {
                            var state = ctx.state();
                            if (player != ctx.enemy() || !Board.isOnBoard(state, unit)) {
                                return;
                            }
                            int base = state.basePower(unit);
                            int after = state.power(unit);
                            if (after < base && after + amount >= base) {
                                ctx.hand().stream()
                                        .filter(id -> state.hasCategory(id, PIRATE) || state.hasCategory(id, SHIP))
                                        .forEach(id -> ctx.gainArmor(id, 1));
                            }
                        })),
                // Order: Spawn Rain on an enemy row for 2 turns, and a Deafening Siren on the opposite row.
                // Charges: 2
                card(RAGE_OF_THE_SEA, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            ctx.spawnRowEffect(row, RowEffect.RAIN, RAIN_TURNS);
                            ctx.spawn(DEAFENING_SIREN, ctx.side(), RowRef.of(row).row());
                        })),
                // Order: Move a non-Neutral unit from your deck to your graveyard, then damage an enemy unit by its
                // power.
                card(BLAZE_OF_GLORY, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id)
                                && s.def(id).faction() != Faction.NEUTRAL), (ctx, unit) -> {
                            ctx.moveToGraveyard(unit);
                            ctx.choose(2, ctx.state().power(unit));
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))));
    }
}
