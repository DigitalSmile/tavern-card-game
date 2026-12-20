package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GOLDEN_FROTH;

/// Neutral cards of the Price of Power set (ADR 0029), and
/// Elder Bear, the card Bearification turns artifacts into.
public final class NeutralPriceOfPowerCards {

    public static final int TELEPORTATION = 202930;
    public static final int MEGASCOPE = 202931;
    public static final int BEARIFICATION = 203002;
    public static final int THE_MUSHY_TRUFFLE = 203061;
    public static final int ALISSA_HENSON = 203062;
    public static final int ELDER_BEAR = 152405;
    public static final int DWIMVEANDRA = 203003;

    private static final int MEGASCOPE_TIMER = 2;
    private static final int BEAR_BOOST = 4;
    private static final String LOCATION = "Location";

    private NeutralPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Reset an allied unit's power. If it's a bronze unit, replay it instead.
                card(TELEPORTATION, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, unit) -> {
                            if (Targets.bronze(ctx.state(), unit)) {
                                Abilities.replay(ctx, unit);
                            } else {
                                ctx.reset(unit);
                            }
                        })),
                // Deploy: Choose a bronze allied unit. Timer 2: Spawn a base copy of chosen unit to the right of
                // Megascope. (The counter keeps the chosen card id.)
                card(MEGASCOPE, CardScript.builder()
                        .deployTarget(
                                ctx -> ctx.allyUnits().stream().filter(id -> Targets.bronze(ctx.state(), id)).toList(),
                                (ctx, unit) -> ctx.addCounter(ctx.self(), ctx.state().def(unit).id() - ctx.counter()))
                        .timer(MEGASCOPE_TIMER, ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.spawnAt(ctx.counter(), ctx.side(), ctx.row().orElseThrow(),
                                        ctx.state().indexOf(ctx.self()) + 1);
                            }
                        })),
                // Transform an artifact into an Elder Bear. If it's on your side of the battlefield, also boost it
                // by 4.
                card(BEARIFICATION, CardScript.builder()
                        .deployTarget(NeutralPriceOfPowerCards::artifacts, (ctx, artifact) -> {
                            ctx.transform(artifact, ELDER_BEAR);
                            if (ctx.state().sideOf(artifact) == ctx.side()) {
                                ctx.boost(artifact, BEAR_BOOST);
                            }
                        })),
                // Resilience. Deploy: Spawn and play a Bonded unit from your starting deck. Order: Spawn and play
                // Golden Froth.
                card(THE_MUSHY_TRUFFLE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.startingDeck(false, Sources.unit().and(Sources.keyword("bonded"))),
                                EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(GOLDEN_FROTH))),
                // Deploy: Shuffle a special card from your graveyard into your deck. If it was a bronze, also
                // shuffle one additional copy of that special.
                card(ALISSA_HENSON, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.side(), NeutralPriceOfPowerCards::special),
                                (ctx, special) -> {
                                    ctx.shuffleIntoDeck(special);
                                    if (Targets.bronze(ctx.state(), special)) {
                                        ctx.createInDeck(ctx.state().def(special).id());
                                    }
                                })),
                // No ability.
                card(ELDER_BEAR, CardScript.builder()),
                // Deploy (Melee): Set an allied Scenario to the final chapter. Deploy (Ranged): Refresh the
                // Order of an allied Location.
                card(DWIMVEANDRA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> Board.cards(ctx.state(), ctx.side()).stream()
                                        .filter(id -> Scenarios.alliedScenario(ctx.state(), ctx.side(), id)).toList(),
                                Scenarios::setToFinalChapter)
                        .choice(2, ctx -> Board.cards(ctx.state(), ctx.side()).stream()
                                        .filter(id -> ctx.state().def(id).type() == CardType.ARTIFACT
                                                && ctx.state().hasCategory(id, LOCATION)).toList(),
                                (ctx, location) -> ctx.resetOrder(location))));
    }

    /// Artifacts on either side of the battlefield.
    private static List<Integer> artifacts(EffectContext ctx) {
        var state = ctx.state();
        return IntStream.range(0, GameState.PLAYERS).boxed()
                .flatMap(side -> Board.cards(state, side).stream())
                .filter(id -> state.def(id).type() == CardType.ARTIFACT).toList();
    }

    private static boolean special(GameView state, int id) {
        return state.def(id).type() == CardType.SPECIAL;
    }
}
