package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.triggerVeteran;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.veteran;

/// The Skellige base set's Veteran cards (ADR 0111): the units that grow their base power at the start
/// of the second and third round, and Draig Bon-Dhu, who triggers it. Each entry quotes the card text
/// it implements.
public final class SkelligeVeteranCards {

    public static final int AN_CRAITE_GREATSWORD = 200040;
    public static final int KING_BRAN = 203095;
    public static final int EIST_TUIRSEACH = 202883;
    public static final int DRAIG_BON_DHU = 152205;

    private static final String WARRIOR = "Warrior";
    private static final int GREATSWORD_SELF_DAMAGE = 6;
    private static final int EIST_BLOODTHIRST = 3;
    private static final int EIST_SUMMONS = 2;
    private static final int DRAIG_COOLDOWN = 1;

    private SkelligeVeteranCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Veteran. Deploy: Damage self by 6. Whenever an enemy unit takes damage, Heal self by 1.
                card(AN_CRAITE_GREATSWORD, veteran(CardScript.builder())
                        .deploy(ctx -> ctx.damage(ctx.self(), GREATSWORD_SELF_DAMAGE))
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, side, _, _) -> {
                            if (side == ctx.enemy()) {
                                ctx.heal(ctx.self(), 1);
                            }
                        })),
                // Veteran. Deploy: Boost self by 0. Increase the value by 1 whenever excess damage is dealt to
                // enemy units. At the start of the game, trigger the Veteran ability of your units. (The value
                // grows in the hand and the deck, as the counter.)
                card(KING_BRAN, veteran(CardScript.builder())
                        .deploy(ctx -> ctx.boost(ctx.self(), ctx.counter()))
                        .wheneverIn(Zone.HAND, Reaction.EXCESS_DAMAGE, excessOnEnemy())
                        .wheneverIn(Zone.DECK, Reaction.EXCESS_DAMAGE, excessOnEnemy())
                        .gameStart(ctx -> ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> SkelligeKeywords.veteran(ctx.state(), id))
                                .forEach(id -> triggerVeteran(ctx, id)))),
                // Veteran. Deploy (Bloodthirst 3): Draw a card, then Discard a card. Whenever you Discard a
                // non-Neutral unit during your turn, Summon it from your graveyard to this row. Counter: 2
                // Devotion: Also works whenever a non-Neutral unit enters your graveyard during your turn. (The
                // counter counts the Summons; Devotion adds the units destroyed into your graveyard.)
                card(EIST_TUIRSEACH, veteran(CardScript.builder())
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, EIST_BLOODTHIRST)) {
                                ctx.draw(ctx.side());
                                ctx.then(1);
                            }
                        })
                        .step(1, ctx -> ctx.choose(2))
                        .choice(2, EffectContext::hand, EffectContext::discard)
                        .whenever(Reaction.CARD_DISCARDED, eistSummons(false))
                        .whenever(Reaction.UNIT_DESTROYED, eistSummons(true))),
                // Deploy: Move a bronze Warrior from your deck to your graveyard. Zeal. Order: Trigger the Veteran
                // ability of a unit in your graveyard. Cooldown: 1
                card(DRAIG_BON_DHU, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.bronze(s, id) && Targets.unit(s, id)
                                && s.hasCategory(id, WARRIOR)), EffectContext::discard)
                        .order(OrderSpec.cooldown(DRAIG_COOLDOWN), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), SkelligeKeywords::veteran),
                                SkelligeKeywords::triggerVeteran)));
    }

    /// King Bran's value: excess damage dealt to a unit of the other side.
    private static ReactionAbility excessOnEnemy() {
        return (ctx, side, _, _) -> {
            if (side == ctx.enemy()) {
                ctx.addCounter(ctx.self(), 1);
            }
        };
    }

    /// Eist's Summon: a non-Neutral unit of the controller entering their graveyard during their turn,
    /// Discarded (or, with Devotion, destroyed), at most [#EIST_SUMMONS] times.
    private static ReactionAbility eistSummons(boolean devotionOnly) {
        return (ctx, side, unit, _) -> {
            var state = ctx.state();
            if (side != ctx.side() || state.activePlayer() != ctx.side() || ctx.counter() >= EIST_SUMMONS
                    || state.zoneOf(unit) != Zone.GRAVEYARD || !nonNeutralUnit(state, unit)
                    || (devotionOnly && !Conditions.devotion(ctx))) {
                return;
            }
            ctx.addCounter(ctx.self(), 1);
            Board.rowOf(state, ctx.self()).ifPresent(row -> ctx.summonFrom(unit, Zone.GRAVEYARD, row, -1));
        };
    }

    private static boolean nonNeutralUnit(GameState state, int id) {
        return Targets.unit(state, id) && state.def(id).faction() != Faction.NEUTRAL;
    }
}
