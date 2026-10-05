package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 14 (ADR 0024): the Crimson Curse set's unscripted Northern
/// Realms cards; Cintrian Envoy since optional choices came with slice 22 (ADR 0034).
public final class NorthernRealmsCrimsonCurseCards {

    public static final int QUEEN_ADALIA = 202250;
    public static final int WINDHALM_OF_ATTRE = 202254;
    public static final int CINTRIAN_ENVOY = 202261;

    private static final int ENVOY_COOLDOWN = 2;
    private static final int ENVOY_LOOK = 3;
    private static final int ENVOY_CHOICE = 80;
    private static final int ENVOY_FORGET = 81;

    private static final int WINDHALM_BOOST = 2;
    private static final int WINDHALM_GRACE = 10;

    private NorthernRealmsCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Deploy: Spawn and play a base copy of a bronze non-Neutral unit from your hand, then give it a
                // Shield.
                card(QUEEN_ADALIA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                        && s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, unit) -> ctx.createAndPlay(ctx.state().def(unit).id(), -1, Status.SHIELD))),
                // Shield. At the end of your turn, if this unit has Shield, boost it by 2. Order (Grace 10): Gain a
                // Shield.
                card(WINDHALM_OF_ATTRE, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .turnEnd(ctx -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.SHIELD)) {
                                ctx.boost(ctx.self(), WINDHALM_BOOST);
                            }
                        })
                        .order(OrderSpec.once(), Abilities.grace(WINDHALM_GRACE),
                                ctx -> ctx.give(ctx.self(), Status.SHIELD))));
    }

    /// Cards of M2 slice 22 (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Formation. Order: Look at 3 random cards from your deck. You may move 1 to the top of it.
                // Cooldown: 2 (The Envoy remembers the 3 cards while you decide.)
                card(CINTRIAN_ENVOY, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.cooldown(ENVOY_COOLDOWN), ctx -> {
                            ctx.random(ctx.deck(), ENVOY_LOOK).forEach(ctx::remember);
                            ctx.chooseOptional(ENVOY_CHOICE, PendingChoice.NO_MEMO);
                            ctx.then(ENVOY_FORGET);
                        })
                        .choice(ENVOY_CHOICE, ctx -> ctx.state().remembered(ctx.self()).stream()
                                        .filter(id -> ctx.state().zoneOf(id) == Zone.DECK).toList(),
                                (ctx, card) -> ctx.putOnTop(card))
                        .step(ENVOY_FORGET, ctx -> ctx.state().remembered(ctx.self()).forEach(ctx::forget))));
    }
}
