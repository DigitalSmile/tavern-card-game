package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.effect.Effect.Choose;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.CreateRequested;
import io.github.digitalsmile.tavern.rules.event.Event.OptionRequested;
import io.github.digitalsmile.tavern.rules.event.Event.RowChoiceRequested;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.script.Choice;
import io.github.digitalsmile.tavern.rules.script.Creation;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/// The questions scripts ask: targets (without Immune or Defended units), yes/no, rows and Create's offers, each
/// opening a [PendingChoice]; the answer handed back to the script that asked; and a random creation.
final class ChoiceOps extends ResolverPart {

    private final BoardLifecycle lifecycle;

    ChoiceOps(BoardLifecycle lifecycle) {
        super(lifecycle);
        this.lifecycle = lifecycle;
    }

    /// Hands the answer of a pending choice to the script that asked; for a multi-pick question
    /// the next pick is queued after the answer's effects. Declining an optional question ends it.
    /// A Create's callback sees the offers (`ctx.offers()`). The engine's placement question plays
    /// the unit onto the chosen row instead.
    void answer(GameState state, PendingChoice choice, int selection, List<Effect> produced, List<Event> events) {
        if (choice.placement()) {
            int id = choice.source();
            int side = lifecycle.targetSide(state, choice.player(), id);
            var row = Row.values()[selection];
            lifecycle.placePlayed(state, choice.player(), id, side, row, state.zoneSize(side, row.zone()), choice.zone(),
                    produced, events);
            return;
        }
        var offers = choice.kind() == ChoiceKind.CARD ? choice.options() : List.<Integer>of();
        var ctx = new EffectContext(scripts, state, choice.source(), choice.player(), choice.zone(), produced, choice.memo(),
                offers);
        if (choice.kind() == ChoiceKind.CARD) {
            requireCreation(state, choice.source(), choice.step()).chosen().accept(ctx, selection);
            return;
        }
        if (choice.kind() == ChoiceKind.TARGET && selection == PendingChoice.DECLINE) {
            return;
        }
        requireChoice(state, choice.source(), choice.step()).chosen().accept(ctx, selection);
        if (choice.remaining() > 1) {
            var picked = new ArrayList<>(choice.picked());
            picked.add(selection);
            produced.add(new Choose(choice.source(), choice.step(), choice.player(), choice.zone(),
                    choice.remaining() - 1, picked, choice.memo(), choice.options().contains(PendingChoice.DECLINE)));
        }
    }

    void choose(GameState state, int source, int step, int side, Zone zone, int remaining,
                List<Integer> picked, int memo, boolean optional, int turnPlayer, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var choice = script(state, source).map(s -> s.choices().get(step));
        if (choice.isEmpty() || choice.get() == null) {
            return;
        }
        var options = choice.get().targets()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, memo))
                .stream().filter(option -> !picked.contains(option) && !immune(state, option) && !defended(state, option, side))
                .toList();
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing targets");
        }
        if (options.isEmpty()) {
            return;
        }
        if (optional) {
            options = new ArrayList<>(options);
            options.add(PendingChoice.DECLINE);
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, remaining, picked,
                ChoiceKind.TARGET, memo));
        state.setActivePlayer(side);
        events.add(new ChoiceRequested(side, source, options));
    }

    /// A script's yes/no question: the options its choice lists (1 = yes, 0 = no).
    void ask(GameState state, int source, int step, int side, Zone zone, int turnPlayer, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var question = script(state, source).map(s -> s.choices().get(step));
        if (question.isEmpty() || question.get() == null) {
            return;
        }
        var options = question.get().targets()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing answers");
        }
        if (options.isEmpty()) {
            return;
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.OPTION));
        state.setActivePlayer(side);
        events.add(new OptionRequested(side, source, options));
    }

    void chooseRow(GameState state, int source, int step, int side, Zone zone, int turnPlayer,
                   List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var question = script(state, source).map(s -> s.choices().get(step));
        if (question.isEmpty() || question.get() == null) {
            return;
        }
        var options = question.get().targets().list(new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing rows");
        }
        if (options.isEmpty()) {
            return;
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.ROW));
        state.setActivePlayer(side);
        events.add(new RowChoiceRequested(side, source, options));
    }

    /// Draws up to `offers` distinct candidates with the match PRNG and asks `side` to pick one.
    void create(GameState state, int source, int step, int side, Zone zone, int offers, int turnPlayer,
                List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var ctx = new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO);
        var creation = script(state, source).map(s -> s.creations().get(step));
        if (creation.isEmpty() || creation.get() == null) {
            return;
        }
        var ids = new ArrayList<>(new LinkedHashSet<>(creation.get().candidates()
                .list(ctx, catalog).stream().map(def -> def.id()).toList()));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing candidates");
        }
        if (ids.isEmpty()) {
            return;
        }
        int count = Math.min(offers, ids.size());
        for (int i = 0; i < count && count < ids.size(); i++) {
            int j = i + state.rng().nextInt(ids.size() - i);
            ids.set(j, ids.set(i, ids.get(j)));
        }
        var options = List.copyOf(ids.subList(0, count));
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.CARD));
        state.setActivePlayer(side);
        events.add(new CreateRequested(side, source, options));
    }

    /// One candidate of the creation, drawn with the match PRNG, goes straight to its callback.
    void createRandom(GameState state, int source, int step, int side, Zone zone, int memo,
                      List<Effect> produced, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var found = script(state, source).map(s -> s.creations().get(step));
        if (found.isEmpty() || found.get() == null) {
            return;
        }
        var creation = found.get();
        var ids = new ArrayList<>(new LinkedHashSet<>(creation.candidates()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, memo), catalog).stream()
                .map(CardDef::id).toList()));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing candidates");
        }
        if (ids.isEmpty()) {
            return;
        }
        int cardId = ids.get(state.rng().nextInt(ids.size()));
        creation.chosen().accept(new EffectContext(scripts, state, source, side, zone, produced, memo), cardId);
    }

    private Creation requireCreation(GameState state, int source, int step) {
        var creation = script(state, source).map(s -> s.creations().get(step));
        return creation.orElseThrow(() -> new IllegalStateException(
                "card " + state.def(source).id() + " has no creation step " + step));
    }

    private Choice requireChoice(GameState state, int source, int step) {
        var choice = script(state, source).map(s -> s.choices().get(step));
        return choice.orElseThrow(() -> new IllegalStateException(
                "card " + state.def(source).id() + " has no choice step " + step));
    }

    /// A board unit with Immunity can't be an option of a choice.
    private static boolean immune(GameState state, int option) {
        return option >= 0 && option < state.instanceCount() && onBoard(state, option)
                && state.hasStatus(option, Status.IMMUNITY);
    }

    /// A board unit on the chooser's opponent's side is shielded by another card on its row with
    /// Defender.
    private static boolean defended(GameState state, int option, int chooser) {
        if (option < 0 || option >= state.instanceCount() || !onBoard(state, option)) {
            return false;
        }
        int side = state.sideOf(option);
        if (side == chooser) {
            return false;
        }
        var zone = state.zoneOf(option);
        for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
            int card = state.cardAt(side, zone, index);
            if (card != option && state.hasStatus(card, Status.DEFENDER)) {
                return true;
            }
        }
        return false;
    }
}
