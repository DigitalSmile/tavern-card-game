package io.github.digitalsmile.gwent.app.board;

import dev.goldberry.bind.Observable;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.overlay.hud.Hud;
import dev.goldberry.widgets.text.Text;

import java.util.List;

/// The widgets the demo board of `SpikeA` draws over the board (ADR 0038), each placed by `board.css`:
///
/// - top left, plain text that lets the pointer through: what is hovered and selected;
/// - bottom left, plain text: what the last click on the scene hit;
/// - top right, Goldberry's frame-rate `hud` and how the window presents;
/// - bottom right, a [HudPanel] with two buttons: clicks on it never reach the scene.
public final class BoardHud {

    public static final String STATUS = "board-status";
    public static final String CLICK = "board-click";
    public static final String METER = "board-meter";
    public static final String ACTIONS = "board-actions";
    public static final String PASS = "board-pass";
    public static final String END_TURN = "board-end-turn";

    private BoardHud() {
    }

    /// The overlay's widgets for `status`, `onPass` and `onEndTurn` run by the buttons, and
    /// `presentation` saying how the window presents.
    public static List<Widget> of(BoardStatus status, Observable<String> presentation, Runnable onPass,
                                  Runnable onEndTurn) {
        var info = new Column(List.of(
                new Text("Spike A: SDL_GPU board in Goldberry", Attributes.NONE.classes("board-title")),
                new Text("Hover: " + status.hovered()),
                new Text("Selected: " + status.selected())),
                Attributes.NONE.id(STATUS).classes("board-text"));
        var click = new Text("Scene click: " + status.lastClick(), Attributes.NONE.id(CLICK).classes("board-text"));
        var meter = new Column(List.of(
                new Hud(Hud.DEFAULT, Attributes.NONE),
                Text.of(presentation)),
                Attributes.NONE.id(METER).classes("board-text"));
        var actions = new HudPanel(List.of(
                new Text("Passes %d · turns ended %d".formatted(status.passes(), status.turnsEnded())),
                new Row(List.of(
                        new Button("Pass", onPass).withAttributes(Attributes.NONE.id(PASS)),
                        new Button("End turn", onEndTurn).withAttributes(Attributes.NONE.id(END_TURN))),
                        Attributes.NONE.classes("board-buttons"))),
                Attributes.NONE.id(ACTIONS));
        return List.of(info, click, meter, actions);
    }
}
