package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScript.Availability;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Optional;

/// Recurring ability text as reusable pieces.
public final class Abilities {

    /// `Order (Melee)`: usable only while on the melee row.
    public static final Availability ON_MELEE = (state, self) -> state.zoneOf(self) == Row.MELEE.zone();
    /// `Order (Ranged)`: usable only while on the ranged row.
    public static final Availability ON_RANGED = (state, self) -> state.zoneOf(self) == Row.RANGED.zone();

    private static final String DRAGON = "Dragon";

    /// Choice step [#rowEffect] uses for its row question.
    private static final int ROW_EFFECT_STEP = 90;

    private Abilities() {
    }

    /// "Spawn `effect` on an enemy row for `turns` turns": a row question, then the row effect.
    public static CardScript.Builder rowEffect(RowEffect effect, int turns) {
        return CardScript.builder()
                .deploy(ctx -> ctx.chooseRow(ROW_EFFECT_STEP))
                .choice(ROW_EFFECT_STEP, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> ctx.spawnRowEffect(row, effect, turns));
    }

    /// `Echo`: adds "at the beginning of the round, move this card from the graveyard to the top of
    /// its owner's deck and give it Doomed" to `script`.
    public static CardScript.Builder echo(CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (ctx.zone() == Zone.GRAVEYARD) {
                ctx.putOnTop(ctx.self());
                ctx.give(ctx.self(), Status.DOOMED);
            }
        });
    }

    /// `Formation`: played on the melee row, gain Zeal; on the ranged row, boost self by 1.
    public static Ability formation() {
        return ctx -> {
            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                ctx.give(ctx.self(), Status.ZEAL);
            } else {
                ctx.boost(ctx.self(), 1);
            }
        };
    }

    /// `Deploy (Melee): …` / `Deploy (Ranged): …`: runs `ability` only when played on `row`.
    public static Ability on(Row row, Ability ability) {
        return ctx -> {
            if (ctx.row().equals(Optional.of(row))) {
                ability.run(ctx);
            }
        };
    }

    /// `Assimilate n`: adds "boost self by `n` whenever you play a card that is not from your
    /// starting deck" (units and specials) to `script`.
    public static CardScript.Builder assimilate(int n, CardScript.Builder script) {
        return script.whenever(Reaction.UNIT_PLAYED, Conditions.assimilate(n))
                .whenever(Reaction.SPECIAL_PLAYED, Conditions.assimilate(n));
    }

    /// `Resupply`: adds "whenever you play a Warfare card, reduce this card's Cooldown by 1" to
    /// `script` (Warfare specials and artifacts).
    public static CardScript.Builder resupply(CardScript.Builder script) {
        ReactionAbility ability = (ctx, player, subject, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(subject, "Warfare")) {
                ctx.reduceCooldown(ctx.self(), 1);
            }
        };
        return script.whenever(Reaction.SPECIAL_PLAYED, ability).whenever(Reaction.ARTIFACT_PLAYED, ability);
    }

    /// "At the start of the round, while in hand or deck, evolve": the card becomes `into` at the
    /// start of rounds 2 and 3 (ADR 0018).
    public static CardScript.Builder evolve(int into, CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (evolves(ctx)) {
                ctx.transform(ctx.self(), into);
            }
        });
    }

    /// "Devotion: At the start of the round, while in hand or deck, evolve".
    public static CardScript.Builder evolveWithDevotion(int into, CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (evolves(ctx) && Conditions.devotion(ctx)) {
                ctx.transform(ctx.self(), into);
            }
        });
    }

    /// "While in hand or deck, evolve after you win a round": the card becomes `into` at the start of
    /// the round after one its controller won (ADR 0031).
    public static CardScript.Builder evolveAfterWin(int into, CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (evolves(ctx) && Conditions.wonLastRound(ctx)) {
                ctx.transform(ctx.self(), into);
            }
        });
    }

    private static boolean evolves(EffectContext ctx) {
        return ctx.state().round() > 1 && (ctx.zone() == Zone.HAND || ctx.zone() == Zone.DECK);
    }

    /// `Lineage`: adds "at the start of the game, boost self by the number of Dragons in your starting
    /// deck" (the card itself included) to `script`.
    public static CardScript.Builder lineage(CardScript.Builder script) {
        return script.gameStart(ctx -> ctx.boost(ctx.self(), lineage(ctx)));
    }

    /// The `Lineage` value: Dragons in the controller's starting deck, by their definitions.
    public static int lineage(EffectContext ctx) {
        return (int) ctx.startingDeck(ctx.side()).stream()
                .filter(id -> ctx.state().def(id).categories().contains(DRAGON)).count();
    }

    /// "Replay `target`": it goes back to its owner's hand (reset) and is played from there, not as
    /// the turn's card (ADR 0028). With a full hand it stays where it is.
    public static void replay(EffectContext ctx, int target) {
        ctx.returnToHand(target);
        ctx.playFromHand(target);
    }

    /// "Half of `value`": rounded down, or up with rule variant `HALVES_ROUND_UP` (ADR 0036).
    public static int half(GameView state, int value) {
        return state.rules().has(RuleVariant.HALVES_ROUND_UP) ? (value + 1) / 2 : value / 2;
    }

    /// `Inspired`: the unit's power is above its base power.
    public static boolean inspired(EffectContext ctx) {
        return ctx.state().power(ctx.self()) > ctx.state().def(ctx.self()).power();
    }
}
