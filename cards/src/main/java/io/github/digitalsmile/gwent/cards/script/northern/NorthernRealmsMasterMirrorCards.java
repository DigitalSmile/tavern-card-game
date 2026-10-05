package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.Reaction;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 21 (ADR 0033): the Master Mirror set's unscripted Northern Realms
/// cards.
public final class NorthernRealmsMasterMirrorCards {

    public static final int AMPHIBIOUS_ASSAULT = 202646;
    public static final int KING_BELOHUN = 202647;

    private static final int ASSAULT_LIMIT = 9;
    private static final int BELOHUN_POWER = 5;
    private static final int BELOHUN_DEVOTION_POWER = 6;

    private NorthernRealmsMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Echo. Play a non-Neutral unit from your deck with a provision cost of 9 or less. Boost it by 1 for
                // each provision below the limit.
                card(AMPHIBIOUS_ASSAULT, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.def(id).faction() != Faction.NEUTRAL
                                        && s.def(id).provision() <= ASSAULT_LIMIT),
                                (ctx, unit) -> {
                                    ctx.boost(unit, ASSAULT_LIMIT - ctx.state().def(unit).provision());
                                    ctx.playFromDeck(unit);
                                })),
                // Whenever you play a unit with power less than 5, set its power to 5. Devotion: Increase the power
                // limit to 6.
                card(KING_BELOHUN, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            int limit = Conditions.devotion(ctx) ? BELOHUN_DEVOTION_POWER : BELOHUN_POWER;
                            if (player == ctx.side() && ctx.state().power(unit) < limit) {
                                ctx.setPower(unit, limit);
                            }
                        })));
    }
}
