package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.app.match.view.Marking;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.ScreenAnchor;
import io.github.digitalsmile.gwent.rules.card.CardType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/// The numbers of the visible cards, painted over the scene on a Goldberry `canvas` (ADR 0043):
/// a unit's power at its badge (top left), in the boosted or damaged colour when it differs from
/// the printed value, and its armor at the top right; the charges left of an Order or a leader
/// ability, or its cooldown, above the name at the bottom centre (the counter coin, ADR 0046,
/// ADR 0049). The numbers change in play, so the face cache leaves them out (ADR 0049); they stay
/// here until digits are drawn in 3D (design system, "only digits in 3D").
///
/// In the artwork style the faces draw the power and armor themselves, in gwent.one's digits (ADR
/// 0053); `numbers` says so, and the labels then leave out what the faces show. The hovered card's
/// name shows in a plate just above it (ADR 0053), large enough to read, and its ability in a box
/// just below it ([AbilityBox], ADR 0124).
///
/// The canvas handles no pointer, so clicks on a number reach the scene behind it.
///
/// @param numbers whether the faces draw the power and armor
public record CardLabels(Supplier<BoardScene> scene, Supplier<Map<Integer, CardView>> views, LabelInks inks,
                         BooleanSupplier numbers)
        implements StyledPainter {

    /// The badge's centre and the armor's in card space: 0.12 in from the face's top corners.
    static final Vec3 BADGE = new Vec3(-CardMesh.WIDTH / 2 + 0.12f, CardMesh.HEIGHT / 2 - 0.12f, CardMesh.THICKNESS / 2);
    static final Vec3 ARMOR = new Vec3(CardMesh.WIDTH / 2 - 0.12f, CardMesh.HEIGHT / 2 - 0.12f, CardMesh.THICKNESS / 2);
    /// The counter's centre: the middle of the face's lower part (design system 3, "Counter"), just above
    /// the name ribbon or banner (ADR 0049), which covers the bottom fifth.
    static final Vec3 COUNTER = new Vec3(0, -CardMesh.HEIGHT / 2 + 0.29f, CardMesh.THICKNESS / 2);

    /// The top middle of the face: where the name plate stands.
    static final Vec3 TOP = new Vec3(0, CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2);
    /// The face's corners: the ability's box stands below their bounds (ADR 0124).
    static final List<Vec3> FACE_CORNERS = List.of(
            new Vec3(-CardMesh.WIDTH / 2, -CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2),
            new Vec3(CardMesh.WIDTH / 2, -CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2),
            new Vec3(CardMesh.WIDTH / 2, CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2),
            new Vec3(-CardMesh.WIDTH / 2, CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2));
    /// The ability's box: at least this share of the view's width, the gap between it and the card,
    /// and its margin from the view's bottom, over the view's height.
    static final double ABILITY_WIDTH = 0.16;
    static final double ABILITY_GAP = 0.008;
    static final double ABILITY_MARGIN = 0.01;

    public CardLabels {
        Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(views, "views");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(numbers, "numbers");
    }

    /// Labels for every number: the simple style's.
    public CardLabels(Supplier<BoardScene> scene, Supplier<Map<Integer, CardView>> views, LabelInks inks) {
        this(scene, views, inks, () -> false);
    }

    /// The hovered card's name and where its plate's bottom middle goes (fractions of the view).
    public record NameTag(float fx, float fy, String name) {
    }

    /// The hovered card's ability and the card's bounds on the screen as drawn now (fractions of the
    /// view): its box stands below them.
    public record AbilityTag(float left, float top, float right, float bottom, String text) {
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
        nameTag(size.width() / (double) size.height()).ifPresent(tag -> {
            var plate = Font.on(style.font().face(), Math.max(15, size.height() * 0.022));
            double width = plate.widthOf(tag.name());
            double pad = plate.size() * 0.6;
            double height = plate.size() * 1.5;
            double x = Math.clamp(tag.fx() * size.width() - width / 2 - pad, 4, size.width() - width - 2 * pad - 4);
            double y = Math.max(4, tag.fy() * size.height() - height - plate.size() * 0.3);
            frame.fillPath(Path.roundRect(x, y, width + 2 * pad, height, height / 3), inks.disc());
            plate.draw(frame, x + pad, y + (height + plate.ascent() - plate.descent()) / 2, tag.name(), inks.power(0));
        });
        abilityTag(size.width() / (double) size.height()).ifPresent(tag -> {
            var box = abilityBox(tag, size.width(), size.height(),
                    (text, at) -> Font.on(style.font().face(), at).widthOf(text));
            frame.fillPath(Path.roundRect(box.left(), box.top(), box.width(), box.height(), box.pad()), inks.disc());
            var text = Font.on(style.font().face(), box.size());
            double baseline = box.top() + box.pad() + text.ascent();
            for (var line : box.lines()) {
                text.draw(frame, box.left() + box.pad(), baseline, line, inks.power(0));
                baseline += box.size() * AbilityBox.LEADING;
            }
        });
    }

    /// The hovered card's name plate, if the hovered card can be seen.
    public Optional<NameTag> nameTag(double aspect) {
        var scene = this.scene.get();
        var hovered = scene.hovered();
        if (hovered.isEmpty()) {
            return Optional.empty();
        }
        var view = views.get().get(hovered.getAsInt());
        if (view == null || view.hidden()) {
            return Optional.empty();
        }
        return scene.anchors(TOP, aspect).stream()
                .filter(anchor -> anchor.key() == hovered.getAsInt())
                .findFirst()
                .map(anchor -> new NameTag(anchor.fx(), anchor.fy(), view.card().orElseThrow().name()));
    }

    /// The box of `tag` on a view `width` × `height` pixels: centred under the card, as wide as it or
    /// [#ABILITY_WIDTH] of the view, whichever is wider, kept inside the view, and moved up over the
    /// card only as far as keeps it on the screen.
    static AbilityBox abilityBox(AbilityTag tag, double width, double height, AbilityBox.Measure measure) {
        double boxWidth = Math.min(width, Math.max((tag.right() - tag.left()) * width, ABILITY_WIDTH * width));
        double centre = (tag.left() + tag.right()) / 2 * width;
        double left = Math.clamp(centre - boxWidth / 2, 0, width - boxWidth);
        double top = tag.bottom() * height + ABILITY_GAP * height;
        double limit = height * (1 - ABILITY_MARGIN);
        return AbilityBox.fit(tag.text(), left, top, boxWidth, Math.max(0, limit - top), measure).above(limit);
    }

    /// The hovered card's ability, if it can be seen and has one, with the card's bounds on a view of
    /// `aspect`.
    public Optional<AbilityTag> abilityTag(double aspect) {
        var scene = this.scene.get();
        var hovered = scene.hovered();
        if (hovered.isEmpty() || scene.dissolve(hovered.getAsInt()) > 0) {
            return Optional.empty();
        }
        var view = views.get().get(hovered.getAsInt());
        if (view == null || view.hidden() || view.card().orElseThrow().ability().isBlank()) {
            return Optional.empty();
        }
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (var corner : FACE_CORNERS) {
            var anchor = scene.anchors(corner, aspect).stream().filter(found -> found.key() == hovered.getAsInt())
                    .findFirst();
            if (anchor.isEmpty()) {
                return Optional.empty();
            }
            left = Math.min(left, anchor.get().fx());
            right = Math.max(right, anchor.get().fx());
            top = Math.min(top, anchor.get().fy());
            bottom = Math.max(bottom, anchor.get().fy());
        }
        return Optional.of(new AbilityTag(left, top, right, bottom, view.card().orElseThrow().ability().strip()));
    }

    /// The labels for a view of `aspect`: power for every visible unit, armor above zero, charges
    /// above zero, else a cooldown above zero; not the power or armor the faces draw, and nothing on
    /// a card a dissolve is burning away (ADR 0063).
    public List<Label> labels(double aspect) {
        var scene = this.scene.get();
        var views = this.views.get();
        var out = new ArrayList<Label>();
        var badges = scene.anchors(BADGE, aspect);
        var armors = scene.anchors(ARMOR, aspect);
        var counters = scene.anchors(COUNTER, aspect);
        for (int i = 0; i < badges.size(); i++) {
            var view = views.get(badges.get(i).key());
            if (view == null || view.hidden() || scene.dissolve(badges.get(i).key()) > 0) {
                continue;
            }
            var card = view.card().orElseThrow();
            boolean drawn = numbers.getAsBoolean();
            if (card.def().type() == CardType.UNIT && !Marking.powerOnFace(card.power(), drawn)) {
                out.add(label(badges.get(i), Integer.toString(card.power()), inks.power(card.powerDelta())));
            }
            if (card.armor() > 0 && !Marking.armorOnFace(card.armor(), drawn)) {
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
