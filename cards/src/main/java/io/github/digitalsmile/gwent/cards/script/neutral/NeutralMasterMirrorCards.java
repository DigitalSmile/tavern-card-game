package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.OFFERING;

/// Neutral cards of M2 slice 21 (ADR 0033): the Master Mirror set's unscripted Neutral cards.
public final class NeutralMasterMirrorCards {

    public static final int MASTER_MIRROR = 202592;
    public static final int ONEIROMANCY = 202594;
    public static final int ALLGOD = 202596;

    private static final int ALLGOD_TARGETS = 3;
    private static final int ALLGOD_BOOST = 2;

    private NeutralMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        Ability mirror = ctx -> ctx.createRandom(1, 0);
        ReactionAbility repeat = (ctx, player, card, _) -> {
            if (player == ctx.side() && ctx.state().rightmostPlay(player) == card) {
                mirror.run(ctx);
            }
        };
        return List.of(
                // Veil. Deploy: Transform the leftmost card in your hand into a random legendary card from your
                // faction that was not in your starting deck. Repeat this ability whenever you play the rightmost
                // card from your hand.
                card(MASTER_MIRROR, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(mirror)
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.legendary().and(Sources.faction(ctx.state().leader(ctx.side()).faction())))
                                        .filter(def -> ctx.startingDeck(ctx.side()).stream()
                                                .noneMatch(id -> ctx.state().def(id).id() == def.id()))
                                        .toList(),
                                (ctx, cardId) -> ctx.hand().stream().findFirst().ifPresent(id -> ctx.transform(id, cardId)))
                        .whenever(Reaction.UNIT_PLAYED, repeat)
                        .whenever(Reaction.SPECIAL_PLAYED, repeat)
                        .whenever(Reaction.ARTIFACT_PLAYED, repeat)),
                // Echo. Play any card from your deck.
                card(ONEIROMANCY, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, EffectContext::deck, (ctx, card) -> ctx.playFromDeck(card))),
                // Deploy: Boost 3 units in your deck by 2. Increase the number of targets by 1 for each Offering in
                // your starting deck. (Chosen units.)
                card(ALLGOD, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, ALLGOD_TARGETS + (int) ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> ctx.state().def(id).id() == OFFERING).count()))
                        .choice(1, Targets::deckUnits, (ctx, unit) -> ctx.boost(unit, ALLGOD_BOOST))));
    }
}
