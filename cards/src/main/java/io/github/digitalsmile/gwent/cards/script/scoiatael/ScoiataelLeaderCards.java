package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.BROKILON_SENTINEL;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;

/// The Scoia'tael leader abilities of the base set besides Guerilla Tactics (the starter's):
/// Precision Strike, Nature's Gift, Invigorate and Mahakam Forge. Each entry quotes the card text it
/// implements. A leader's "an allied unit" is any unit on its controller's side.
public final class ScoiataelLeaderCards {

    public static final int PRECISION_STRIKE = 200166;
    public static final int NATURES_GIFT = 200165;
    public static final int INVIGORATE = 201589;
    public static final int MAHAKAM_FORGE = 202575;

    private static final String DWARF = "Dwarf";
    private static final int INVIGORATE_CARDS = 4;

    private ScoiataelLeaderCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Damage a unit by 1. Charges: 3. Once all Charges are used up, Spawn and play a Brokilon
                // Sentinel. (The charge is spent before the Order runs: the last use plays the Sentinel after its
                // damage.)
                card(PRECISION_STRIKE, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> {
                            ctx.choose(1);
                            if (ctx.state().charges(ctx.self()) == 0) {
                                ctx.createAndPlay(BROKILON_SENTINEL);
                            }
                        })
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Symbiosis. Order: Give an allied unit Vitality (2). Charges: 3
                card(NATURES_GIFT, ScoiataelKeywords.leaderSymbiosis(CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.giveVitality(target, 2)))),
                // Order: Boost 4 units in your hand by 1. Charges: 3
                card(INVIGORATE, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.chooseUpTo(1, INVIGORATE_CARDS))
                        .choice(1, ctx -> Board.handUnits(ctx.state(), ctx.side()), (ctx, unit) -> ctx.boost(unit, 1))),
                // Order: Spawn and play Tempering. All Dwarves in your starting deck get 1 Armor. (At the start of
                // the game, in the deck; the armor stays on the card until it leaves the board.)
                card(MAHAKAM_FORGE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(TEMPERING))
                        .gameStart(ctx -> ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> ctx.state().hasCategory(id, DWARF))
                                .forEach(id -> ctx.gainArmor(id, 1)))));
    }
}
