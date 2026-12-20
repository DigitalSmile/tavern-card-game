package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/// The rows a row question lets the player click (ADR 0125), outlined over the scene on a Goldberry
/// `canvas`: each row's area as the board draws it, a thin band in the legal-target ink
/// (`target-valid`) over a faint wash, and the row under the pointer brighter and thicker. It handles
/// no pointer, so the click reaches the scene behind it.
///
/// @param camera  the board camera
/// @param rows    the rows that answer the question now; empty for none
/// @param hovered the row under the pointer, if it is one of them
/// @param ink     the outline's colour, opaque ARGB
public record RowMarks(Supplier<Camera> camera, Supplier<Set<Lane>> rows, Supplier<Optional<Lane>> hovered, int ink)
        implements StyledPainter {

    /// The wash and the band, as alphas: resting and under the pointer.
    static final int WASH = 0x22;
    static final int WASH_HOVERED = 0x48;
    static final int BAND = 0xB0;
    static final int BAND_HOVERED = 0xFF;

    public RowMarks {
        Objects.requireNonNull(camera, "camera");
        Objects.requireNonNull(rows, "rows");
        Objects.requireNonNull(hovered, "hovered");
    }

    /// One row's outline: its corners on the screen as fractions of the view, clockwise from the far
    /// left, and whether the pointer is over it.
    public record Outline(Lane lane, List<Vec3> corners, boolean hovered) {

        public Outline {
            corners = List.copyOf(corners);
        }
    }

    /// The outlines on a view of `aspect`, in the lanes' order.
    public List<Outline> outlines(double aspect) {
        var marked = rows.get();
        var over = hovered.get();
        var out = new ArrayList<Outline>();
        for (var lane : Lane.values()) {
            if (!marked.contains(lane)) {
                continue;
            }
            float z = BoardLayout.laneZ(lane);
            float x = BoardLayout.ROW_HALF_WIDTH;
            float depth = BoardLayout.ROW_HALF_DEPTH;
            var view = camera.get();
            var corners = List.of(
                    view.screen(new Vec3(-x, 0, z - depth), aspect),
                    view.screen(new Vec3(x, 0, z - depth), aspect),
                    view.screen(new Vec3(x, 0, z + depth), aspect),
                    view.screen(new Vec3(-x, 0, z + depth), aspect));
            out.add(new Outline(lane, corners, over.equals(Optional.of(lane))));
        }
        return out;
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        double band = Math.max(2, size.height() * 0.0025);
        for (var outline : outlines(size.width() / (double) size.height())) {
            var path = Path.builder();
            for (int i = 0; i < outline.corners().size(); i++) {
                var corner = outline.corners().get(i);
                double x = corner.x() * size.width();
                double y = corner.y() * size.height();
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            var shape = path.close().build();
            frame.fillPath(shape, alpha(outline.hovered() ? WASH_HOVERED : WASH));
            frame.strokePath(shape, Stroke.of(outline.hovered() ? band * 1.6 : band),
                    alpha(outline.hovered() ? BAND_HOVERED : BAND));
        }
    }

    private int alpha(int alpha) {
        return alpha << 24 | ink & 0xFFFFFF;
    }
}
