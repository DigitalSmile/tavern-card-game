package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.canvas.Canvas;
import io.github.digitalsmile.gwent.app.board.SceneInput;
import io.github.digitalsmile.gwent.app.board.ScenePoint;
import io.github.digitalsmile.gwent.app.board.ScenePointer;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.match.input.Target;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.gpu.BoardRenderer;
import io.github.digitalsmile.gwent.render.gpu.FrameCapture;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/// The match on the board (M3 slice 1, ADR 0043): the [BoardScene] of the [MatchController]'s
/// table in a continuous `canvas3d`, the card numbers ([CardLabels]) and the HUD ([MatchHud]) over
/// it, and a [SceneInput] around all of them that turns the pointer the widgets leave alone into
/// clicks on cards and rows.
///
/// @param newMatch makes a fresh controller: at start and from the result panel
/// @param ai       works out the opponent's moves
/// @param inks     the colours of the card numbers
/// @param capture  a picture of the scene to take, if any
public record MatchScreen(Supplier<MatchController> newMatch, AiRunner ai, LabelInks inks,
                          Optional<FrameCapture> capture) implements Widget.Stateful {

    public static final String ROOT = "match";
    public static final String STAGE = "match-stage";
    public static final String CANVAS = "match-canvas";
    public static final String LABELS = "match-labels";

    public MatchScreen {
        Objects.requireNonNull(newMatch, "newMatch");
        Objects.requireNonNull(ai, "ai");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(capture, "capture");
    }

    @Override
    public State<?> createState() {
        return new ScreenState();
    }

    static final class ScreenState extends State<MatchScreen> implements ScenePointer {

        private MatchController controller;
        private BoardScene scene;
        private BoardRenderer renderer;

        @Override
        protected void initState() {
            scene = BoardScene.board();
            renderer = new BoardRenderer(scene, _ -> {
            }, widget().capture().orElse(null));
            controller = widget().newMatch().get();
            sync();
        }

        @Override
        public Widget build(BuildContext context) {
            var layers = new ArrayList<Widget>();
            layers.add(new Canvas3d(renderer)
                    .continuous(true)
                    .depth(BoardRenderer.DEPTH)
                    .withAttributes(Attributes.NONE.id(CANVAS)));
            var labels = new CardLabels(() -> scene, () -> controller.table().views(), widget().inks());
            layers.add(new Canvas(labels, null, Attributes.NONE.id(LABELS), _ -> true));
            layers.addAll(MatchHud.of(controller.status(), this::command, this::restart));
            return new SceneInput(new Stack(layers, Attributes.NONE.id(STAGE)), this, Attributes.NONE.id(ROOT));
        }

        MatchController controller() {
            return controller;
        }

        BoardScene scene() {
            return scene;
        }

        @Override
        public void moved(ScenePoint point) {
            var key = scene.pick(point.fx(), point.fy(), point.aspect())
                    .map(card -> OptionalInt.of(card.key()))
                    .orElse(OptionalInt.empty());
            if (controller.hover(key)) {
                setState(() -> scene.hover(key));
            }
        }

        @Override
        public void left() {
            if (controller.hover(OptionalInt.empty())) {
                setState(() -> scene.hover(OptionalInt.empty()));
            }
        }

        @Override
        public void clicked(PointerEvent.Button button, ScenePoint point) {
            var target = button == PointerEvent.Button.PRIMARY ? target(point) : new Target.Elsewhere();
            setState(() -> {
                controller.click(target);
                sync();
            });
        }

        /// What the pointer at `point` is over: a card, the free surface of a row, or neither.
        Target target(ScenePoint point) {
            var card = scene.pick(point.fx(), point.fy(), point.aspect());
            if (card.isPresent()) {
                return new Target.OnCard(card.get().key());
            }
            var surface = scene.surface(point.fx(), point.fy(), point.aspect());
            if (surface.isPresent()) {
                var lane = BoardLayout.laneAt(surface.get());
                if (lane.isPresent()) {
                    return new Target.OnLane(lane.get(), BoardLayout.insertionIndex(lane.get(), surface.get().x(),
                            count(lane.get())));
                }
            }
            return new Target.Elsewhere();
        }

        private int count(Lane lane) {
            return (int) scene.cards().stream()
                    .filter(card -> card.placement() instanceof Placement.InLane(var in) && in == lane)
                    .count();
        }

        private void command(Action action) {
            setState(() -> {
                controller.command(action);
                sync();
            });
        }

        private void restart() {
            setState(() -> {
                controller = widget().newMatch().get();
                sync();
            });
        }

        /// Puts the controller's table into the scene and starts the AI's move when it is due.
        private void sync() {
            scene.cards(controller.table().cards());
            scene.marked(controller.marks());
            if (!scene.selected().equals(controller.selected())) {
                scene.clearSelection();
                controller.selected().ifPresent(scene::toggleSelected);
            }
            var current = controller;
            current.aiTurnIfDue().ifPresent(turn -> widget().ai().run(turn, action -> {
                if (isMounted() && controller == current) {
                    setState(() -> {
                        current.aiAnswered(turn.revision(), action);
                        sync();
                    });
                }
            }));
        }
    }
}
