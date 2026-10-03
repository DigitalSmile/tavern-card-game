package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.artifact;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NEUTRAL;

/// Neutral cards of M2 batch 7: the row effects (Frost, Fog, Rain, Storm, Dragon's Dream) and the cards
/// that call them, start-of-turn and start-of-round abilities (Berengar, Phoenix), two-step choices
/// (Red Haze, Mastercrafted Spear) and the top of the deck. Each entry quotes the card text it implements.
public final class NeutralStarterCards {

    public static final int BITING_FROST = 113302;
    public static final int IMPENETRABLE_FOG = 113305;
    public static final int TORRENTIAL_RAIN = 113312;
    public static final int SKELLIGE_STORM = 113203;
    public static final int DRAGONS_DREAM = 201637;
    public static final int AVALLACH = 132105;
    public static final int TEMPEST = 202203;
    public static final int BERENGAR = 202784;
    public static final int PHOENIX = 201579;
    public static final int PHOENIX_HATCHLING = 202114;
    public static final int RED_HAZE = 202211;
    public static final int FISHER_KING = 202197;
    public static final int TRAVELING_MERCHANT = 202215;
    public static final int THE_LAST_WISH = 113102;
    public static final int MASTERCRAFTED_SPEAR = 201656;

    private static final String WITCHER = "Witcher";

    private NeutralStarterCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Spawn Frost on an enemy row for 3 turns.
                special(BITING_FROST, "Biting Frost", NEUTRAL, BRONZE, 4, Abilities.rowEffect(RowEffect.FROST, 3)),
                // Spawn Fog on an enemy row for 3 turns.
                special(IMPENETRABLE_FOG, "Impenetrable Fog", NEUTRAL, BRONZE, 4, Abilities.rowEffect(RowEffect.FOG, 3)),
                // Spawn Rain on an enemy row for 3 turns.
                special(TORRENTIAL_RAIN, "Torrential Rain", NEUTRAL, BRONZE, 4, Abilities.rowEffect(RowEffect.RAIN, 3)),
                // Spawn Storm on an enemy row for 2 turns.
                special(SKELLIGE_STORM, "Skellige Storm", NEUTRAL, GOLD, 6, Abilities.rowEffect(RowEffect.STORM, 2)),
                // Spawn Dragon's Dream on an enemy row for 3 turns.
                special(DRAGONS_DREAM, "Dragon's Dream", NEUTRAL, GOLD, 9, Abilities.rowEffect(RowEffect.DRAGONS_DREAM, 3)),
                // Deploy: Spawn and play Biting Frost, Impenetrable Fog, or Torrential Rain.
                unit(AVALLACH, "Avallac'h", NEUTRAL, GOLD, 6, 0, 9, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(BITING_FROST, IMPENETRABLE_FOG, TORRENTIAL_RAIN),
                                (ctx, cardId) -> ctx.createAndPlay(cardId))),
                // Play all copies of Biting Frost, Impenetrable Fog, or Torrential Rain from your deck.
                special(TEMPEST, "Tempest", NEUTRAL, GOLD, 7, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(BITING_FROST, IMPENETRABLE_FOG, TORRENTIAL_RAIN),
                                (ctx, cardId) -> Targets.deck(ctx, (s, id) -> s.def(id).id() == cardId)
                                        .forEach(ctx::playFromDeck))),
                // At the start of your turn, if there are no allied Witchers on this row, destroy self.
                unit(BERENGAR, "Berengar", NEUTRAL, GOLD, 11, 0, 6, CardScript.builder()
                        .turnStart(ctx -> {
                            boolean witchers = ctx.thisRow().stream().anyMatch(id -> id != ctx.self()
                                    && Targets.category(WITCHER).test(ctx.state(), id));
                            if (!witchers) {
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Deploy: Gain Vitality (5). At the start of the round, while in your graveyard, Banish self, then
                // Spawn Phoenix Hatchling on a random allied row.
                unit(PHOENIX, "Phoenix", NEUTRAL, GOLD, 5, 0, 10, CardScript.builder()
                        .deploy(ctx -> ctx.giveVitality(ctx.self(), 5))
                        .roundStart(ctx -> {
                            if (ctx.zone() == Zone.GRAVEYARD) {
                                ctx.banish(ctx.self());
                                ctx.random(ctx.rows(ctx.side())).map(RowRef::of)
                                        .ifPresent(ref -> ctx.spawn(PHOENIX_HATCHLING, ref.side(), ref.row()));
                            }
                        })),
                // Doomed. Zeal. Order: Transform into Phoenix.
                artifact(PHOENIX_HATCHLING, "Phoenix Hatchling", NEUTRAL, GOLD, 0, CardScript.builder()
                        .statuses(Status.DOOMED, Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), PHOENIX))),
                // Choose an enemy unit, then damage one adjacent enemy unit by its power.
                special(RED_HAZE, "Red Haze", NEUTRAL, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.enemyUnits().stream()
                                        .filter(id -> !Board.adjacent(ctx.state(), id).isEmpty()).toList(),
                                (ctx, first) -> ctx.choose(2, first))
                        .choice(2, ctx -> Board.adjacent(ctx.state(), ctx.memo()),
                                (ctx, target) -> ctx.damage(target, ctx.state().power(ctx.memo())))),
                // Deploy (Ranged): Move any card from your deck to the top.
                unit(FISHER_KING, "Fisher King", NEUTRAL, GOLD, 6, 0, 6, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, EffectContext::deck, (ctx, target) -> ctx.putOnTop(target))),
                // Deploy (Ranged): Shuffle a card from your hand into your deck, then draw a card.
                unit(TRAVELING_MERCHANT, "Traveling Merchant", NEUTRAL, BRONZE, 5, 0, 5, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            ctx.choose(1);
                            ctx.draw(ctx.side());
                        }))
                        .choice(1, EffectContext::hand, (ctx, target) -> ctx.shuffleIntoDeck(target))),
                // Look at the top 2 cards from your deck, then play one and Banish the other.
                special(THE_LAST_WISH, "The Last Wish", NEUTRAL, GOLD, 6, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.topOfDeck(ctx, ctx.side(), 2), (ctx, chosen) -> {
                            var others = Targets.topOfDeck(ctx, ctx.side(), 2).stream().filter(id -> id != chosen).toList();
                            ctx.playFromDeck(chosen);
                            others.forEach(ctx::banish);
                        })),
                // Damage an enemy unit by 6. Deathblow: Damage another enemy unit by the excess damage dealt.
                special(MASTERCRAFTED_SPEAR, "Mastercrafted Spear", NEUTRAL, BRONZE, 6, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 6))
                        .deathblow((ctx, kill) -> {
                            if (kill.excess() > 0) {
                                ctx.choose(2, kill.excess());
                            }
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))));
    }
}
