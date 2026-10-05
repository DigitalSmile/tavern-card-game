package io.github.digitalsmile.gwent.app.board;

import dev.goldberry.bind.Observable;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import io.github.digitalsmile.gwent.app.demo.CardLabel;
import io.github.digitalsmile.gwent.app.demo.DemoBoard;
import io.github.digitalsmile.gwent.render.gpu.BoardRenderer;
import io.github.digitalsmile.gwent.render.gpu.FrameCapture;
import io.github.digitalsmile.gwent.render.gpu.RenderSample;
import io.github.digitalsmile.gwent.render.scene.BoardScene;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

/// The Spike A board (ADR 0038): the [BoardScene] drawn by a [BoardRenderer] in a continuous
/// `canvas3d`, [BoardHud]'s widgets over it, and a [SceneInput] around both that hands the scene the
/// pointer the widgets leave alone. Hover lifts a card, a click selects it, a right click or a click
/// on the surface clears the selection.
///
/// @param presentation how the window presents, for the overlay: the application's to say, since
///                     only a launched window knows (ADR 0038)
/// @param samples      told about every frame the renderer draws
/// @param capture      a picture of the scene to take, if any
public record BoardView(DemoBoard board, Observable<String> presentation, Consumer<RenderSample> samples,
                        Optional<FrameCapture> capture) implements Widget.Stateful {

    public static final String ROOT = "board";
    public static final String STAGE = "board-stage";
    public static final String CANVAS = "board-canvas";

    public BoardView {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(presentation, "presentation");
        Objects.requireNonNull(samples, "samples");
        Objects.requireNonNull(capture, "capture");
    }

    @Override
    public State<?> createState() {
        return new BoardState();
    }

    static final class BoardState extends State<BoardView> implements ScenePointer {

        private BoardScene scene;
        private BoardRenderer renderer;
        private BoardStatus status = BoardStatus.INITIAL;

        @Override
        protected void initState() {
            scene = BoardScene.board();
            scene.cards(widget().board().cards());
            renderer = new BoardRenderer(scene, widget().samples(), widget().capture().orElse(null));
        }

        @Override
        public Widget build(BuildContext context) {
            var canvas = new Canvas3d(renderer)
                    .continuous(true)
                    .depth(BoardRenderer.DEPTH)
                    .withAttributes(Attributes.NONE.id(CANVAS));
            var layers = new ArrayList<Widget>();
            layers.add(canvas);
            layers.addAll(BoardHud.of(status, widget().presentation(), () -> setState(() -> status = status.passed()),
                    () -> setState(() -> status = status.turnEnded())));
            return new SceneInput(new Stack(layers, Attributes.NONE.id(STAGE)), this, Attributes.NONE.id(ROOT));
        }

        BoardScene scene() {
            return scene;
        }

        BoardStatus status() {
            return status;
        }

        @Override
        public void moved(ScenePoint point) {
            hover(scene.pick(point.fx(), point.fy(), point.aspect())
                    .map(card -> OptionalInt.of(card.key()))
                    .orElse(OptionalInt.empty()));
        }

        @Override
        public void left() {
            hover(OptionalInt.empty());
        }

        @Override
        public void clicked(PointerEvent.Button button, ScenePoint point) {
            var picked = scene.pick(point.fx(), point.fy(), point.aspect());
            setState(() -> {
                if (button == PointerEvent.Button.PRIMARY && picked.isPresent()) {
                    scene.toggleSelected(picked.get().key());
                    status = status.withLastClick(name(picked.get().key()));
                } else {
                    scene.clearSelection();
                    status = status.withLastClick(picked.map(card -> name(card.key())).orElse("the board")
                            + (button == PointerEvent.Button.PRIMARY ? "" : " (" + button.name().toLowerCase(Locale.ROOT) + ")"));
                }
                status = status.withSelected(named(scene.selected()));
            });
        }

        private void hover(OptionalInt next) {
            if (scene.hover(next)) {
                setState(() -> status = status.withHovered(named(next)));
            }
        }

        private String named(OptionalInt key) {
            return key.isPresent() ? name(key.getAsInt()) : BoardStatus.NONE;
        }

        private String name(int key) {
            return widget().board().label(key).map(CardLabel::describe).orElse("#" + key);
        }
    }
}
