package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.ScreenAnchor;
import io.github.digitalsmile.gwent.rules.card.CardType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/// The numbers of the visible cards, painted over the scene on a Goldberry `canvas` (ADR 0043):
/// a unit's power at its badge (top left), in the boosted or damaged colour when it differs from
/// the printed value, and its armor at the top right; the charges left of an Order or a leader
/// ability, or its cooldown, above the name at the bottom centre (the counter coin, ADR 0046,
/// ADR 0049). The numbers change in play, so the face cache leaves them out (ADR 0049); they stay
/// here until digits are drawn in 3D (design system, "only digits in 3D").
///
/// The canvas handles no pointer, so clicks on a number reach the scene behind it.
public record CardLabels(Supplier<BoardScene> scene, Supplier<Map<Integer, CardView>> views, LabelInks inks)
        implements StyledPainter {

    /// The badge's centre and the armor's in card space: 0.12 in from the face's top corners.
    static final Vec3 BADGE = new Vec3(-CardMesh.WIDTH / 2 + 0.12f, CardMesh.HEIGHT / 2 - 0.12f, CardMesh.THICKNESS / 2);
    static final Vec3 ARMOR = new Vec3(CardMesh.WIDTH / 2 - 0.12f, CardMesh.HEIGHT / 2 - 0.12f, CardMesh.THICKNESS / 2);
    /// The counter's centre: the middle of the face's lower part (design system 3, "Counter"), just above
    /// the name ribbon or banner (ADR 0049), which covers the bottom fifth.
    static final Vec3 COUNTER = new Vec3(0, -CardMesh.HEIGHT / 2 + 0.29f, CardMesh.THICKNESS / 2);

    public CardLabels {
        Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(views, "views");
        Objects.requireNonNull(inks, "inks");
    }

    /// One number to draw: where (fractions of the view), what, and in which ink.
    public record Label(float fx, float fy, String text, int ink) {
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        double radius = Math.max(9, size.height() * 0.017);
        var font = Font.on(style.font().face(), radius * 1.15);
        for (var label : labels(size.width() / (double) size.height())) {
            double x = label.fx() * size.width();
            double y = label.fy() * size.height();
            frame.fillPath(Path.circle(x, y, radius), inks.disc());
            double width = font.widthOf(label.text());
            font.draw(frame, x - width / 2, y + (font.ascent() - font.descent()) / 2, label.text(), label.ink());
        }
    }

    /// The labels for a view of `aspect`: power for every visible unit, armor above zero, charges
    /// above zero, else a cooldown above zero.
    public List<Label> labels(double aspect) {
        var scene = this.scene.get();
        var views = this.views.get();
        var out = new ArrayList<Label>();
        var badges = scene.anchors(BADGE, aspect);
        var armors = scene.anchors(ARMOR, aspect);
        var counters = scene.anchors(COUNTER, aspect);
        for (int i = 0; i < badges.size(); i++) {
            var view = views.get(badges.get(i).key());
            if (view == null || view.hidden()) {
                continue;
            }
            var card = view.card().orElseThrow();
            if (card.def().type() == CardType.UNIT) {
                out.add(label(badges.get(i), Integer.toString(card.power()), inks.power(card.powerDelta())));
            }
            if (card.armor() > 0) {
                out.add(label(armors.get(i), Integer.toString(card.armor()), inks.armor()));
            }
            if (card.charges() > 0) {
                out.add(label(counters.get(i), Integer.toString(card.charges()), inks.counter()));
            } else if (card.cooldown() > 0) {
                out.add(label(counters.get(i), Integer.toString(card.cooldown()), inks.counter()));
            }
        }
        return out;
    }

    private static Label label(ScreenAnchor anchor, String text, int ink) {
        return new Label(anchor.fx(), anchor.fy(), text, ink);
    }
}
