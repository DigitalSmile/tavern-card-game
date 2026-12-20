package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup;
import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.Marking;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.scene.ScreenAnchor;
import io.github.digitalsmile.tavern.rules.card.CardType;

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
/// In the artwork style the faces draw the power and armor themselves, in the card database's digits (ADR
/// 0053); `numbers` says so, and the labels then leave out what the faces show. The hovered card's
/// name shows in a plate just above it (ADR 0053), large enough to read, and its ability in a box
/// just below it, or beside it where there is no room below ([AbilityBox], ADR 0124, ADR 0152).
///
/// The canvas paints the numbers, in the toolkit's Inter (ADR 0132); the name plate and the ability
/// are painted by [CardTags] on a canvas of their own, in the game's text face. Neither handles the
/// pointer, so clicks on a number reach the scene behind it.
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
    /// The ability's type (ADR 0152): this share of the view's height, and never below
    /// [#ABILITY_SMALLEST] pixels, about the name plate's; the box is [#ABILITY_EMS] times that wide,
    /// or as wide as the card when it is wider.
    static final double ABILITY_SIZE = 0.021;
    static final double ABILITY_SMALLEST = 16;
    static final double ABILITY_EMS = 20;
    /// The gap between the box and the card, and the box's margin from the view's edges, over the
    /// view's height: clear of the hint line at the bottom, so a hand card's box stands beside it.
    static final double ABILITY_GAP = 0.008;
    static final double ABILITY_MARGIN = 0.04;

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
    /// view): its box stands below them, or beside them.
    ///
    /// @param cardId its card id, for the ability's markup (ADR 0155); [#NO_CARD] without one
    public record AbilityTag(float left, float top, float right, float bottom, String text, int cardId) {

        /// No card id: the text is set without markup.
        public static final int NO_CARD = -1;

        /// A tag whose text has no markup.
        public AbilityTag(float left, float top, float right, float bottom, String text) {
            this(left, top, right, bottom, text, NO_CARD);
        }
    }

    /// One number to draw: where (fractions of the view), what, and in which ink.
    public record Label(float fx, float fy, String text, int ink) {
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        var visible = labels(size.width() / (double) size.height());
        if (visible.isEmpty()) {
            return;
        }
        double radius = Math.max(9, size.height() * 0.017);
        // A sized Goldberry font owns native glyph buffers for the duration of this paint.
        try (var font = Font.on(style.font().face(), radius * 1.15)) {
            double centre = (font.ascent() - font.descent()) / 2;
            for (var label : visible) {
                double x = label.fx() * size.width();
                double y = label.fy() * size.height();
                frame.fillPath(Path.circle(x, y, radius), inks.disc());
                double width = font.widthOf(label.text());
                font.draw(frame, x - width / 2, y + centre, label.text(), label.ink());
            }
        }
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

    /// The box of `tag` on a view `width` × `height` pixels (ADR 0152), its text at
    /// [#abilitySize]: centred under the card when it fits above the view's bottom margin; else beside
    /// the card, at its right or else at its left, level with the card's top as far as the view lets
    /// it; else, where neither side has room, under the card and moved up over it just as far as
    /// keeps it on the screen (ADR 0124).
    static AbilityBox abilityBox(AbilityTag tag, double width, double height, AbilityBox.Measure measure) {
        return abilityBox(tag, AbilityMarkup.plain(tag.text()), width, height, measure);
    }

    /// [#abilityBox(AbilityTag, double, double, AbilityBox.Measure)] with the ability in `parts`, its
    /// markup's paragraphs, whose keywords are accented (ADR 0155).
    static AbilityBox abilityBox(AbilityTag tag, List<AbilityMarkup.Part> parts, double width, double height,
                                 AbilityBox.Measure measure) {
        double size = abilitySize(height);
        double cardLeft = tag.left() * width;
        double cardRight = tag.right() * width;
        double boxWidth = Math.min(width - 2 * ABILITY_MARGIN * height, Math.max(cardRight - cardLeft, size * ABILITY_EMS));
        var box = AbilityBox.set(parts, 0, 0, boxWidth, size, measure);
        double gap = ABILITY_GAP * height;
        double margin = ABILITY_MARGIN * height;
        double limit = height - margin;
        double centred = Math.clamp((cardLeft + cardRight) / 2 - boxWidth / 2, margin,
                Math.max(margin, width - margin - boxWidth));
        double below = tag.bottom() * height + gap;
        if (below + box.height() <= limit) {
            return box.at(centred, below);
        }
        double level = Math.clamp(tag.top() * height, margin, Math.max(margin, limit - box.height()));
        if (cardRight + gap + boxWidth <= width - margin) {
            return box.at(cardRight + gap, level);
        }
        if (cardLeft - gap - boxWidth >= margin) {
            return box.at(cardLeft - gap - boxWidth, level);
        }
        return box.at(centred, below).above(limit);
    }

    /// The ability's font size on a view `height` pixels high.
    static double abilitySize(double height) {
        return Math.max(ABILITY_SMALLEST, height * ABILITY_SIZE);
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
        var card = view.card().orElseThrow();
        return Optional.of(new AbilityTag(left, top, right, bottom, card.ability().strip(), card.def().id()));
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
