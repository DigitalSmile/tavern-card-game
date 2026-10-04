package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.infusion.Infusions.CULTIST;

/// Nilfgaard cards of M2 slice 9 (ADR 0019): Infused abilities and The Eternal Eclipse's Cultists.
public final class NilfgaardInfusedCards {

    public static final int TIBOR_EGGEBRACHT = 162107;
    public static final int VAN_MOORLEHEM_SERVANT = 202550;
    public static final int THE_ETERNAL_ECLIPSE = 203063;
    public static final int MASTER_OF_CEREMONIES = 203064;
    public static final int ETERNAL_ECLIPSE_DEACON = 203065;
    public static final int ETERNAL_ECLIPSE_INITIATE = 203066;
    public static final int TOXICOLOGIST = 203213;
    public static final int IMPERIAL_FLEET = 203243;

    private static final int CEREMONY_TARGETS = 2;

    private NilfgaardInfusedCards() {
    }

    public static List<ScriptedCard> all() {
        Ability entersBattlefield = ctx -> {
            var state = ctx.state();
            if (state.hasPassed(ctx.enemy()) || state.zoneSize(ctx.enemy(), Zone.HAND) >= state.rules().handLimit()) {
                ctx.damage(ctx.self(), 12);
            } else {
                ctx.draw(ctx.enemy());
            }
        };
        return List.of(
                // Immunity. At the end of your turn, Infuse a random enemy unit with "Whenever this unit receives
                // a status, damage self by 1". Whenever this card enters the battlefield, your opponent draws a
                // card. If your opponent has already passed or their hand is full, damage self by 12 instead.
                card(TIBOR_EGGEBRACHT, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .turnEnd(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.infuse(id, Infusions.STATUS_PAIN)))
                        .deploy(entersBattlefield)
                        .summoned(entersBattlefield)),
                // Deploy: Copy all statuses (excluding Infused) from an enemy unit to another enemy unit. Boost
                // self by the number of status copied that way.
                card(VAN_MOORLEHEM_SERVANT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, from) -> ctx.choose(2, from))
                        .choice(2, ctx -> ctx.enemyUnits().stream().filter(id -> id != ctx.memo()).toList(), (ctx, to) -> {
                            int copied = 0;
                            for (var status : Status.values()) {
                                if (ctx.state().hasStatus(ctx.memo(), status)) {
                                    ctx.give(to, status);
                                    copied++;
                                }
                            }
                            ctx.boost(ctx.self(), copied);
                        })),
                // Doomed. Scenario: Progress whenever you play a gold Cultist. Prologue: Spawn Eternal Eclipse
                // Initiate on this row. Chapter 1: Infuse all your non-Disloyal Cultists on the battlefield, in
                // your hand and in your deck with "Whenever you play a Cultist, boost self by 1, then increase
                // this value by 1 if it was a bronze". Chapter 2: Spawn and play Eternal Eclipse Deacon.
                card(THE_ETERNAL_ECLIPSE, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().def(unit).color() == CardColor.GOLD
                                        && ctx.state().hasCategory(unit, CULTIST),
                                ctx -> ctx.spawn(ETERNAL_ECLIPSE_INITIATE, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> Stream.of(Board.units(ctx.state(), ctx.side()), ctx.hand(), ctx.deck())
                                        .flatMap(List::stream)
                                        .filter(id -> ctx.state().hasCategory(id, CULTIST)
                                                && !Targets.keyword("disloyal").test(ctx.state(), id))
                                        .forEach(id -> ctx.infuse(id, Infusions.CULTIST_FERVOR)),
                                ctx -> ctx.createAndPlay(ETERNAL_ECLIPSE_DEACON))
                        .statuses(Status.DOOMED)),
                // At the start of the game, Infuse 2 random gold non-Cultist units in your starting deck with
                // Cultist category and Infuse them with "After this card is played or Summoned, if you control 3
                // or more Cultists, damage the lowest-power Infused enemy unit by 3".
                card(MASTER_OF_CEREMONIES, CardScript.builder()
                        .gameStart(ctx -> {
                            var candidates = new ArrayList<>(ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> ctx.state().zoneOf(id) == Zone.DECK
                                            && Targets.unit(ctx.state(), id)
                                            && ctx.state().def(id).color() == CardColor.GOLD
                                            && !ctx.state().hasCategory(id, CULTIST))
                                    .toList());
                            for (int i = 0; i < CEREMONY_TARGETS && !candidates.isEmpty(); i++) {
                                int picked = ctx.random(candidates).orElseThrow();
                                candidates.remove(Integer.valueOf(picked));
                                ctx.infuseCategory(picked, CULTIST);
                                ctx.infuse(picked, Infusions.CEREMONY);
                            }
                        })),
                // Deploy: Infuse a unit in your hand with the Cultist category. Order: Infuse a unit in your deck
                // with the Cultist category.
                card(ETERNAL_ECLIPSE_DEACON, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, Targets::unit), NilfgaardInfusedCards::makeCultist)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.deck(ctx, Targets::unit), NilfgaardInfusedCards::makeCultist)),
                // Order: Infuse a bronze enemy unit with "Whenever your opponent plays a Cultist, damage self by
                // 1. Deathwish: Spawn a base copy of self on the opposite row, Infuse it with the Cultist
                // category, then set its power to the number of Cultists your opponent controls".
                card(ETERNAL_ECLIPSE_INITIATE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, Targets::bronze),
                                (ctx, target) -> ctx.infuse(target, Infusions.INITIATE_MARK))),
                // Deploy: Infuse an enemy unit with "Whenever a card enters or leaves your deck, damage self by
                // 1", then, if it wasn't a Token, Spawn its base copy at the bottom of your opponent's deck.
                card(TOXICOLOGIST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.infuse(target, Infusions.TOXIN);
                            if (!ctx.state().hasCategory(target, "Token")) {
                                ctx.createInDeck(ctx.state().def(target).id(), ctx.enemy(), DeckPosition.BOTTOM);
                            }
                        })),
                // Zeal. Order: Infuse an enemy unit with "At the end of your turn, damage self for each active
                // Flanking unit on the opposite row". Charge: 1
                card(IMPERIAL_FLEET, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.infuse(target, Infusions.BLOCKADE))));
    }

    private static void makeCultist(EffectContext ctx, int target) {
        ctx.infuseCategory(target, CULTIST);
    }
}
