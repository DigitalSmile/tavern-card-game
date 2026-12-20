package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Neutral cards of the Master Mirror set (ADR 0033).
public final class NeutralMasterMirrorCards {

    public static final int MASTER_MIRROR = 202592;
    public static final int ONEIROMANCY = 202594;
    public static final int ALLGOD = 202596;
    public static final int PACT = 202598;
    public static final int WILL_O_THE_WISP = 202599;
    public static final int SIEGFRIED_OF_DENESLE = 202595;
    public static final int MARLENE_DE_TRASTAMARA = 202597;
    public static final int FORTUNE_TELLER = 202602;
    public static final int OFFERING = 202601;
    public static final int SQUIRREL = 202600;
    public static final int ETHEREAL = 202593;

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
                        .deployTarget(EffectContext::deck, (ctx, card) -> ctx.playFromDeck(card))),
                // Deploy: Boost 3 units in your deck by 2. Increase the number of targets by 1 for each Offering in
                // your starting deck. (Chosen units.)
                card(ALLGOD, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, ALLGOD_TARGETS + (int) ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> ctx.state().def(id).id() == OFFERING).count()))
                        .choice(1, Targets::deckUnits, (ctx, unit) -> ctx.boost(unit, ALLGOD_BOOST))),
                // Boost a unit by 6 and give it Doomed.
                card(PACT, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 6);
                            ctx.give(target, Status.DOOMED);
                        })),
                // Destroy a Doomed unit.
                card(WILL_O_THE_WISP, CardScript.builder()
                        .deployTarget(Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.DOOMED)),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Purify all other units.
                card(SIEGFRIED_OF_DENESLE, CardScript.builder()
                        .deploy(ctx -> ctx.otherUnits().forEach(ctx::purify))),
                // Doomed. Order: If not Doomed, gain Resilience.
                card(MARLENE_DE_TRASTAMARA, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .order(OrderSpec.once(), ctx -> {
                            if (!ctx.state().hasStatus(ctx.self(), Status.DOOMED)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                            }
                        })),
                // Deploy (Melee): Give Doomed to a unit. Deploy (Ranged): Give Veil to a unit.
                card(FORTUNE_TELLER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElse(Row.MELEE) == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.DOOMED))
                        .choice(2, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.VEIL))),
                // Destroy a unit with 4 or less power, then boost a unit in your deck by 2.
                card(OFFERING, CardScript.builder()
                        .deployTarget(Targets.where(Targets::anyUnit, (s, id) -> s.power(id) <= 4), (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.random(Targets.deck(ctx, Targets::unit)).ifPresent(id -> ctx.boost(id, 2));
                        })),
                // Deploy: Banish a card from your opponent's graveyard.
                card(SQUIRREL, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true),
                                (ctx, target) -> ctx.banish(target))),
                // Doomed. Deploy: Gain Zeal. Order: Transform unit to the right into base copy of self.
                card(ETHEREAL, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.give(ctx.self(), Status.ZEAL))
                        .order(OrderSpec.once(), ctx -> Board.rightOf(ctx.state(), ctx.self())
                                .ifPresent(id -> ctx.transform(id, ETHEREAL)))));
    }
}
