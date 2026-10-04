package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.CLEAR_SKIES;

/// Neutral cards of M2 slice 8 (ADR 0018): a Counter, a Scenario and the mage who turns stories to
/// their last page.
public final class NeutralProgressCards {

    public static final int ALZUR = 202776;
    public static final int RAGH_NAR_ROOG = 113101;
    public static final int DWIMVEANDRA = 203003;

    private static final int ALZUR_COUNTER = 3;
    private static final String LOCATION = "Location";

    private NeutralProgressCards() {
    }

    public static List<ScriptedCard> all() {
        ReactionAbility alzur = (ctx, player, spell, _) -> {
            var def = ctx.state().def(spell);
            if (player == ctx.side() && def.categories().contains("Spell") && ctx.counter() < ALZUR_COUNTER) {
                ctx.createRandom(1, def.provision());
                ctx.addCounter(ctx.self(), 1);
            }
        };
        return List.of(
                // Whenever you play a Spell, Spawn a random unit with the same provision cost on this row.
                // Counter: 3
                card(ALZUR, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, alzur)
                        .whenever(Reaction.ARTIFACT_PLAYED, alzur)
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.unit()).filter(def -> def.provision() == ctx.memo()).toList(),
                                (ctx, cardId) -> ctx.spawn(cardId, ctx.side(), ctx.row().orElseThrow()))),
                // Doomed. Scenario: Progress whenever you play a gold unit. Prologue: Spawn Cataclysm on both
                // enemy rows for 2 turns. Chapter 1: Damage an enemy unit by 5. Chapter 2: Spawn and play Clear
                // Skies.
                card(RAGH_NAR_ROOG, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().def(unit).color() == CardColor.GOLD,
                                ctx -> ctx.rows(ctx.enemy()).forEach(row -> ctx.spawnRowEffect(row, RowEffect.CATACLYSM, 2)),
                                ctx -> ctx.choose(1),
                                ctx -> ctx.createAndPlay(CLEAR_SKIES))
                        .statuses(Status.DOOMED)
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))),
                // Deploy (Melee): Set an allied Scenario to the final chapter. Deploy (Ranged): Refresh the
                // Order of an allied Location.
                card(DWIMVEANDRA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> Board.cards(ctx.state(), ctx.side()).stream()
                                        .filter(id -> Scenarios.alliedScenario(ctx.state(), ctx.side(), id)).toList(),
                                Scenarios::setToFinalChapter)
                        .choice(2, ctx -> Board.cards(ctx.state(), ctx.side()).stream()
                                        .filter(id -> ctx.state().def(id).type() == CardType.ARTIFACT
                                                && ctx.state().def(id).categories().contains(LOCATION)).toList(),
                                (ctx, location) -> ctx.resetOrder(location))));
    }
}
