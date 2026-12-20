package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;

import java.util.List;

/// `Scenario` artifacts (ADR 0018): the Prologue runs when the artifact is played; each time its
/// controller plays a unit that makes the story progress, the next chapter runs; after the last
/// chapter the Scenario is destroyed (every Scenario is Doomed, so it is banished). The chapter
/// reached is the artifact's counter: 0 after the Prologue, 1 after Chapter 1.
public final class Scenarios {

    /// Category of Scenario artifacts.
    public static final String SCENARIO = "Scenario";

    /// Every Scenario of the 14.4.0 pool has two chapters; `ScenariosTest` checks the dump.
    public static final int CHAPTERS = 2;

    private Scenarios() {
    }

    /// What makes a story progress, tested on a unit its controller just played.
    @FunctionalInterface
    public interface Progress {

        boolean test(EffectContext ctx, int played);
    }

    /// A Scenario: `prologue` on Deploy, then `chapters` in order as `progress` holds for units the
    /// controller plays.
    public static CardScript.Builder scenario(Progress progress, Ability prologue, Ability... chapters) {
        return CardScript.builder()
                .deploy(prologue)
                .whenever(Reaction.UNIT_PLAYED, story(progress, chapters));
    }

    /// The `UNIT_PLAYED` reaction of a Scenario: the next of `chapters` runs as `progress` holds for a unit the
    /// controller plays, and the Scenario is destroyed after the last. A Scenario whose chapter also reacts to plays
    /// ("Chapter 1: Whenever your opponent plays a unit, …") registers its own reaction and runs this from it.
    public static ReactionAbility story(Progress progress, Ability... chapters) {
        var story = List.of(chapters);
        if (story.size() != CHAPTERS) {
            throw new IllegalArgumentException("a Scenario has " + CHAPTERS + " chapters, got " + story.size());
        }
        return (ctx, player, played, _) -> {
            int chapter = ctx.counter();
            if (player != ctx.side() || chapter >= story.size() || !progress.test(ctx, played)) {
                return;
            }
            ctx.addCounter(ctx.self(), 1);
            story.get(chapter).run(ctx);
            if (chapter + 1 == story.size()) {
                ctx.destroy(ctx.self());
            }
        };
    }

    /// Whether `id` is a Scenario artifact on `side`'s rows.
    public static boolean alliedScenario(GameView state, int side, int id) {
        return state.zoneOf(id).isRow() && state.sideOf(id) == side && state.def(id).type() == CardType.ARTIFACT
                && state.hasCategory(id, SCENARIO);
    }

    /// "Set an allied Scenario to the final chapter": its next progress runs the last chapter.
    public static void setToFinalChapter(EffectContext ctx, int scenario) {
        int finalChapter = CHAPTERS - 1;
        int chapter = ctx.state().counter(scenario);
        if (chapter < finalChapter) {
            ctx.addCounter(scenario, finalChapter - chapter);
        }
    }
}
