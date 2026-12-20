package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Nilfgaard cards of the Way of the Witcher set (ADR 0027; Vypper: ADR 0034).
public final class NilfgaardWayOfTheWitcherCards {

    public static final int IVAR_EVIL_EYE = 202791;
    public static final int GORTHUR_GVAED = 202793;
    public static final int KOLGRIM = 202794;
    public static final int WARRITT_THE_ALL_SEEING = 202795;
    public static final int VIPER_WITCHER = 202796;
    public static final int VIPER_WITCHER_MENTOR = 202797;
    public static final int VIPER_WITCHER_ALCHEMIST = 202798;
    public static final int COATED_WEAPONS = 202800;
    public static final int VYPPER = 202792;
    public static final int VIPER_WITCHER_ADEPT = 202799;

    private static final int VYPPER_SPYING = 80;

    private static final int IVAR_ADRENALINE = 2;
    private static final int IVAR_DAMAGE = 4;
    private static final int KOLGRIM_ADRENALINE = 1;
    private static final int VIPER_BLEEDING = 2;
    private static final int VIPER_ADRENALINE = 6;
    private static final int MENTOR_ADRENALINE = 2;
    private static final int COATED_DAMAGE = 5;
    private static final String TOKEN = "Token";

    private NilfgaardWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Deploy: Swap this unit's power with an enemy unit. Adrenaline 2: Damage an enemy unit by 4
                // instead.
                card(IVAR_EVIL_EYE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(Conditions.adrenaline(ctx, IVAR_ADRENALINE) ? 2 : 1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int own = ctx.state().power(ctx.self());
                            ctx.setPower(ctx.self(), ctx.state().power(target));
                            ctx.setPower(target, own);
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, IVAR_DAMAGE))),
                // Resilience. Deploy: Spawn and play a Viper Witcher Adept, Viper Witcher, Viper Witcher Mentor,
                // or Viper Witcher Alchemist. Order: Move a card from your opponent's graveyard to the top of
                // their deck.
                card(GORTHUR_GVAED, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(VIPER_WITCHER_ADEPT, VIPER_WITCHER, VIPER_WITCHER_MENTOR,
                                VIPER_WITCHER_ALCHEMIST), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true),
                                (ctx, card) -> ctx.putOnTop(card))),
                // Adrenaline 1: At the end of your turn, boost self by the difference between the number of cards
                // in the players' decks.
                card(KOLGRIM, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.adrenaline(ctx, KOLGRIM_ADRENALINE)) {
                                var state = ctx.state();
                                ctx.boost(ctx.self(), Math.abs(state.zoneSize(ctx.side(), Zone.DECK)
                                        - state.zoneSize(ctx.enemy(), Zone.DECK)));
                            }
                        })),
                // Deploy (Melee): Move the highest-cost card in your opponent's deck to the top of it. Deploy
                // (Ranged): Move the lowest-cost card in your opponent's deck on the top of it.
                card(WARRITT_THE_ALL_SEEING, CardScript.builder()
                        .deploy(ctx -> byCost(ctx, ctx.row().equals(Optional.of(Row.MELEE)))
                                .ifPresent(ctx::putOnTop))),
                // Deploy: Give an enemy unit Bleeding (2). Adrenaline 6: If it's not a Token, Spawn a base copy of
                // that unit at the top of your opponent's deck.
                card(VIPER_WITCHER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1, Conditions.adrenaline(ctx, VIPER_ADRENALINE) ? 1 : 0))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.giveBleeding(target, VIPER_BLEEDING);
                            if (ctx.memo() == 1 && !ctx.state().hasCategory(target, TOKEN)) {
                                ctx.createInDeck(ctx.state().def(target).id(), ctx.enemy(), DeckPosition.TOP);
                            }
                        })),
                // Deploy: Set the power of this card to match the provision cost of the top card in your
                // opponent's deck. Adrenaline 2: … the highest-cost card in your opponent's deck instead.
                card(VIPER_WITCHER_MENTOR, CardScript.builder()
                        .deploy(ctx -> (Conditions.adrenaline(ctx, MENTOR_ADRENALINE)
                                ? byCost(ctx, true)
                                : Targets.topOfDeck(ctx, ctx.enemy(), 1).stream().findFirst())
                                .ifPresent(card -> ctx.setPower(ctx.self(), ctx.state().def(card).provision())))),
                // Deploy (Melee): Reveal a random unit from your opponent's deck and boost self by its power.
                card(VIPER_WITCHER_ALCHEMIST, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.random(enemyDeckUnits(ctx)).ifPresent(unit -> {
                                    ctx.reveal(unit);
                                    ctx.boost(ctx.self(), ctx.state().power(unit));
                                });
                            }
                        })),
                // Damage an enemy unit by 5. Deathblow: If it wasn't a Token, Banish it and Spawn a base copy of it
                // on top of opponent's deck.
                card(COATED_WEAPONS, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, COATED_DAMAGE))
                        .deathblow((ctx, kill) -> {
                            if (!ctx.state().hasCategory(kill.victim(), TOKEN)) {
                                ctx.banish(kill.victim());
                                ctx.createInDeck(ctx.state().def(kill.victim()).id(), ctx.enemy(), DeckPosition.TOP);
                            }
                        })),
                // At the end of your turn, boost self by 1 if your opponent has more cards in the deck than you.
                card(VIPER_WITCHER_ADEPT, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.state().zoneSize(ctx.enemy(), Zone.DECK) > ctx.state().zoneSize(ctx.side(), Zone.DECK)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })));
    }

    /// The highest-cost (`highest`) or lowest-cost card of the opponent's deck; the one nearest the top
    /// on a tie.
    /// The highest- or lowest-cost card of the opponent's deck: on a tie the one nearest the top, or
    /// with rule variant `RANDOM_TIES` a random one ([EffectContext#pickTied]).
    private static Optional<Integer> byCost(EffectContext ctx, boolean highest) {
        var state = ctx.state();
        var deck = state.cards(ctx.enemy(), Zone.DECK);
        var tied = new ArrayList<Integer>();
        for (int i = deck.length - 1; i >= 0; i--) {
            int card = deck[i];
            int compared = tied.isEmpty() ? 1 : Integer.compare(cost(state, card), cost(state, tied.getFirst()));
            if (!tied.isEmpty() && !highest) {
                compared = -compared;
            }
            if (compared > 0) {
                tied.clear();
            }
            if (compared >= 0) {
                tied.add(card);
            }
        }
        return ctx.pickTied(tied);
    }

    private static int cost(GameView state, int card) {
        return state.def(card).provision();
    }

    private static List<Integer> enemyDeckUnits(EffectContext ctx) {
        return Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.DECK)).boxed()
                .filter(card -> Targets.unit(ctx.state(), card)).toList();
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // At the end of the round, move self to your opponent's graveyard. At the end of your turn, while in
                // the graveyard, Banish the lowest-cost card from it. If Vypper is the only card in the graveyard,
                // give it Doomed and Spying, then Summon self to a random enemy row. ("Your" is the graveyard's
                // owner, who now owns Vypper.)
                card(VYPPER, CardScript.builder()
                        .roundEnd(ctx -> ctx.sendToGraveyard(ctx.self(), ctx.enemy()))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player != ctx.side()) {
                                return;
                            }
                            var others = Arrays.stream(ctx.state().cards(ctx.side(), Zone.GRAVEYARD)).boxed()
                                    .filter(id -> id != ctx.self()).toList();
                            if (others.isEmpty()) {
                                ctx.give(ctx.self(), Status.DOOMED);
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, ctx.enemy(), Targets.randomRow(ctx));
                                ctx.then(VYPPER_SPYING);
                            } else {
                                others.stream().min(Comparator.comparingInt(id -> ctx.state().def(id).provision()))
                                        .ifPresent(ctx::banish);
                            }
                        })
                        .step(VYPPER_SPYING, ctx -> {
                            if (ctx.state().zoneOf(ctx.self()).isRow()) {
                                ctx.give(ctx.self(), Status.SPYING);
                            }
                        })));
    }
}
