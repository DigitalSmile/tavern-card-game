package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.COW_CARCASS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.THE_GUARDIAN;

/// Nilfgaard cards of the Price of Power set (ADR 0029; Artaud Terranova and Vilgefortz: Renegade:
/// ADR 0034).
public final class NilfgaardPriceOfPowerCards {

    public static final int RIENCE = 202905;
    public static final int DEAD_MANS_TONGUE = 202906;
    public static final int BLIGHTMAKER = 202907;
    public static final int MAGE_ASSASSIN = 202908;
    public static final int MASTER_OF_PUPPETS = 202979;
    public static final int THANEDD_TURNCOAT = 202980;
    public static final int LYDIA_VAN_BREDEVOORT = 203038;
    public static final int IMPERIAL_PRACTITIONER = 203039;
    public static final int ILLUSIONIST = 203040;
    public static final int ARTAUD_TERRANOVA = 202943;
    public static final int VILGEFORTZ_RENEGADE = 203037;
    public static final int FERCART = 202978;

    private static final int ARTAUD_PICK = 80;
    private static final int VILGEFORTZ_GRAVEYARD = 81;
    private static final int VILGEFORTZ_HAND = 82;

    private static final int RIENCE_LOOK = 3;
    private static final String MAGE = "Mage";
    private static final int ASSASSIN_DAMAGE = 2;
    private static final int PUPPETS_COOLDOWN = 2;
    private static final int TURNCOAT_COOLDOWN = 2;

    private NilfgaardPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Deploy: Look at the top 3 units in your deck. Move 1 to your graveyard, then destroy an enemy
                // unit with power equal to that unit's power. Order: Set the power of a unit to match the number
                // of cards in your deck.
                card(RIENCE, CardScript.builder()
                        .deployTarget(ctx -> Targets.topUnits(ctx, ctx.side(), RIENCE_LOOK), (ctx, unit) -> {
                            ctx.moveToGraveyard(unit);
                            ctx.choose(2, ctx.state().power(unit));
                        })
                        .choice(2, ctx -> ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) == ctx.memo()).toList(),
                                (ctx, target) -> ctx.destroy(target))
                        .order(OrderSpec.once(), ctx -> ctx.choose(3))
                        .choice(3, Targets::anyUnit,
                                (ctx, target) -> ctx.setPower(target, ctx.state().zoneSize(ctx.side(), Zone.DECK)))),
                // Banish a card from your deck. If it was a bronze, Banish another bronze card from your deck. Boost
                // an allied unit by the combined provision cost of Banished cards. (The memo carries the sum.)
                card(DEAD_MANS_TONGUE, CardScript.builder()
                        .deployTarget(EffectContext::deck, (ctx, card) -> {
                            int cost = cost(ctx.state(), card);
                            ctx.banish(card);
                            boolean another = Targets.bronze(ctx.state(), card)
                                    && ctx.deck().stream().anyMatch(id -> id != card && Targets.bronze(ctx.state(), id));
                            ctx.choose(another ? 2 : 3, cost);
                        })
                        .choice(2, ctx -> Targets.deck(ctx, Targets::bronze), (ctx, card) -> {
                            ctx.banish(card);
                            ctx.choose(3, ctx.memo() + cost(ctx.state(), card));
                        })
                        .choice(3, Targets::alliedUnit, (ctx, unit) -> ctx.boost(unit, ctx.memo()))),
                // Deploy: Move a card in your deck to the top of it. If it was a Mage, Spawn The Guardian on this
                // row. If it was a special card, Spawn and play a Cow Carcass.
                card(BLIGHTMAKER, CardScript.builder()
                        .deployTarget(EffectContext::deck, (ctx, card) -> {
                            var state = ctx.state();
                            ctx.putOnTop(card);
                            if (state.hasCategory(card, MAGE)) {
                                ctx.spawn(THE_GUARDIAN, ctx.side(), ctx.row().orElseThrow());
                            }
                            if (state.def(card).type() == CardType.SPECIAL) {
                                ctx.createAndPlay(COW_CARCASS);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. When moved to the top of your deck during your turn, Summon self
                // to a random allied row and damage a random enemy unit by 2.
                card(MAGE_ASSASSIN, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ASSASSIN_DAMAGE))
                        .topOfDeck(ctx -> {
                            if (ctx.state().activePlayer() == ctx.side()) {
                                ctx.summonFrom(ctx.self(), Zone.DECK, Targets.randomRow(ctx), -1);
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, ASSASSIN_DAMAGE));
                            }
                        })),
                // Order: Seize a bronze enemy unit, then move self to the opposite row. Cooldown: 2
                card(MASTER_OF_PUPPETS, CardScript.builder()
                        .orderTarget(OrderSpec.cooldown(PUPPETS_COOLDOWN),
                                Targets.where(Targets::enemyUnit, Targets::bronze), (ctx, target) -> {
                                    ctx.seize(target);
                                    ctx.moveAcross(ctx.self());
                                })),
                // Deploy: Give an enemy unit Spying. Order (Conspiracy): Damage an enemy unit by 1. Whenever an enemy
                // unit gains Spying, reduce the Cooldown by 1. Cooldown: 2
                card(THANEDD_TURNCOAT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING))
                        .order(OrderSpec.cooldown(TURNCOAT_COOLDOWN),
                                (state, self) -> !spies(state, 1 - state.sideOf(self)).isEmpty(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> spies(ctx.state(), ctx.enemy()), (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.STATUS_GAINED, (ctx, side, _, status) -> {
                            if (side == ctx.enemy() && status == Status.SPYING.ordinal()) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        })),
                // Deploy (Melee): Create and play a bronze special card from your opponent's faction. Deploy (Ranged):
                // Play a bronze special card from your opponent's graveyard.
                card(LYDIA_VAN_BREDEVOORT, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.create(1);
                            } else {
                                ctx.choose(2);
                            }
                        })
                        .creation(1, Sources.opponentFaction(Sources.bronze().and(Sources.special())), EffectContext::createAndPlay)
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.enemy(), (s, id) -> Targets.bronze(s, id)
                                && s.def(id).type() == CardType.SPECIAL), (ctx, special) -> ctx.playFromGraveyard(special))),
                // Assimilate. Order: Spawn a base copy of the last card that went to your opponent's graveyard on top
                // of your deck.
                card(IMPERIAL_PRACTITIONER, Abilities.assimilate(1, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            var graveyard = ctx.state().cards(ctx.enemy(), Zone.GRAVEYARD);
                            if (graveyard.length > 0) {
                                ctx.createInDeck(ctx.state().def(graveyard[graveyard.length - 1]).id(), ctx.side(),
                                        DeckPosition.TOP);
                            }
                        }))),
                // Deploy: Spawn a base copy of a bronze unit from your opponent's graveyard to the right of self and
                // set its power to 1. Bonded: Don't set its power to 1.
                card(ILLUSIONIST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1, Conditions.bonded(ctx) ? 1 : 0))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> ctx.spawnAt(ctx.state().def(unit).id(), ctx.side(), ctx.row().orElseThrow(),
                                        ctx.state().indexOf(ctx.self()) + 1, ctx.memo() == 1 ? -1 : 1))),
                // Deploy: Play a special card from your hand, then draw a card. Whenever you play a special
                // card, give Spying to a random non-Spying enemy unit.
                card(FERCART, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.draw(ctx.side());
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> s.def(id).type() == CardType.SPECIAL),
                                (ctx, target) -> ctx.playFromHand(target))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits().stream()
                                        .filter(id -> !ctx.state().hasStatus(id, Status.SPYING)).toList())
                                        .ifPresent(id -> ctx.give(id, Status.SPYING));
                            }
                        })));
    }

    private static int cost(GameView state, int card) {
        return state.def(card).provision();
    }

    /// Units of `side` with Spying (the Conspiracy targets).
    private static List<Integer> spies(GameView state, int side) {
        return Board.units(state, side).stream().filter(id -> Conditions.conspiracy(state, id)).toList();
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Assimilate. Deploy: Spawn and play a base copy of any non-Disloyal unit you gave Spying to during this
                // game, excluding self.
                card(ARTAUD_TERRANOVA, Abilities.assimilate(1, CardScript.builder())
                        .deploy(ctx -> ctx.chooseCard(ARTAUD_PICK))
                        .creation(ARTAUD_PICK, (ctx, catalog) -> Arrays.stream(ctx.state().spiedBy(ctx.side())).boxed()
                                        .filter(id -> Targets.unit(ctx.state(), id)
                                                && !ctx.script(id).map(CardScript::disloyal).orElse(false))
                                        .map(id -> ctx.state().def(id))
                                        .filter(def -> def.id() != ARTAUD_TERRANOVA)
                                        .toList(),
                                (ctx, cardId) -> ctx.createAndPlay(cardId))),
                // Deploy: Swap a card from your opponent's graveyard with a card in your hand.
                card(VILGEFORTZ_RENEGADE, CardScript.builder()
                        .deploy(ctx -> {
                            if (!ctx.hand().isEmpty()) {
                                ctx.choose(VILGEFORTZ_GRAVEYARD);
                            }
                        })
                        .choice(VILGEFORTZ_GRAVEYARD, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true),
                                (ctx, theirs) -> ctx.choose(VILGEFORTZ_HAND, theirs))
                        .choice(VILGEFORTZ_HAND, EffectContext::hand, (ctx, mine) -> {
                            ctx.sendToGraveyard(mine, ctx.enemy());
                            ctx.moveToHand(ctx.memo(), ctx.side());
                        })));
    }
}
