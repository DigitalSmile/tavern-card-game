package io.github.digitalsmile.gwent.render.sign;

import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.face.DigitSheet;
import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Where the board's signs stand and how they look (ADR 0056): a pure function from the
/// [TableSigns] to [SignProp]s and the [DigitQuad]s of their counts.
///
/// The right column takes the design system's 1080p measurements (2.2, 9.2), kept to the right edge
/// of the view and brought down onto the table through the camera, so it stays at the edge however
/// the window is shaped: the far side's medallion at y 379 and crowns at 436, the coin at 540, the
/// near side's crowns at 628 and medallion at 698. Each row's tile lies at the row's right end, each
/// pile's diamond on its top. Counts lie flat on their sign's top, upright as the viewer reads them.
public final class SignArrangement {

    /// The reference frame the column's measurements are in.
    static final double REFERENCE_WIDTH = 1920;
    static final double REFERENCE_HEIGHT = 1080;
    static final double MEDALLION_X = 1858;
    static final double MEDALLION_Y_NEAR = 698;
    static final double MEDALLION_Y_FAR = 379;
    static final double CROWN_X = 1848;
    static final double CROWN_Y_NEAR = 628;
    static final double CROWN_Y_FAR = 436;
    static final double COIN_X = 1850;
    static final double COIN_Y = 540;

    /// Sizes in world units: half-widths of the shapes, heights of the digits.
    static final float MEDALLION = 0.26f;
    static final float TRIM = 1.14f;
    static final float MEDALLION_DIGITS = 0.2f;
    static final float CROWN = 0.1f;
    static final float CROWN_GAP = 0.25f;
    /// How much larger a crown is while it lights up, at first.
    static final float CROWN_POP = 0.35f;
    static final float COIN = 0.22f;
    /// How high the coin rises as it turns over.
    static final float COIN_TOSS = 0.35f;
    static final float TILE = 0.15f;
    static final float ROW_DIGITS = 0.13f;
    static final float DIAMOND = 0.2f;
    static final float PILE_DIGITS = 0.12f;
    /// How far a count floats over its sign's top, so the two never fight for depth.
    static final float OVER = 0.004f;
    /// The glow of the leading medallion's trim, and of a crown as it lights up.
    static final float LEADING_GLOW = 0.45f;
    static final float IGNITE_GLOW = 1.6f;
    /// How much the round winner's medallion swells and glows at the height of the compare.
    static final float COMPARE_SWELL = 0.35f;
    static final float COMPARE_GLOW = 1.2f;
    /// How many crowns each side has: a match takes two rounds.
    static final int CROWNS = 2;

    /// The props and the counts' digits of one frame.
    public record Signs(List<SignProp> props, List<DigitQuad> digits) {

        public Signs {
            props = List.copyOf(props);
            digits = List.copyOf(digits);
        }
    }

    private SignArrangement() {
    }

    /// The signs of `signs` seen through `camera` in a view of `aspect`, at `seconds` on the canvas's
    /// clock; without `digits` the counts are not written.
    public static Signs of(TableSigns signs, Camera camera, double aspect, double seconds, SignPalette palette,
                           Optional<DigitSheet> digits) {
        Objects.requireNonNull(signs, "signs");
        var props = new ArrayList<SignProp>();
        var quads = new ArrayList<DigitQuad>();
        for (var side : Side.values()) {
            medallion(signs, side, column(camera, aspect, MEDALLION_X, side == Side.NEAR ? MEDALLION_Y_NEAR : MEDALLION_Y_FAR),
                    palette, digits, props, quads);
            crowns(signs.side(side), column(camera, aspect, CROWN_X, side == Side.NEAR ? CROWN_Y_NEAR : CROWN_Y_FAR),
                    palette, props);
        }
        coin(signs, column(camera, aspect, COIN_X, COIN_Y), seconds, palette, props);
        for (var lane : Lane.values()) {
            if (lane.isRow()) {
                var side = lane == Lane.PLAYER_MELEE || lane == Lane.PLAYER_RANGED ? Side.NEAR : Side.FAR;
                var at = BoardLayout.rowTotal(lane);
                props.add(new SignProp(SignShape.TILE, place(at, 0, TILE), Paint.of(palette.ground()),
                        Paint.of(palette.side(side)), Paint.of(palette.side(side))));
                digits.ifPresent(sheet -> number(quads, sheet, signs.row(lane), top(at, SignShape.TILE, TILE), ROW_DIGITS,
                        Paint.of(palette.text())));
            }
        }
        for (var pile : Pile.values()) {
            int count = signs.pile(pile);
            var at = BoardLayout.pileTop(pile, count).position();
            props.add(new SignProp(SignShape.DIAMOND, place(at, 0, DIAMOND), Paint.of(palette.ground()),
                    Paint.of(palette.edge()), Paint.of(palette.edge())));
            digits.ifPresent(sheet -> number(quads, sheet, count, top(at, SignShape.DIAMOND, DIAMOND), PILE_DIGITS,
                    Paint.of(palette.text())));
        }
        return new Signs(props, quads);
    }

    /// Where the column's reference point `(x, y)` of the 1080p frame, kept to the right edge of a
    /// view of `aspect`, meets the table.
    public static Vec3 column(Camera camera, double aspect, double x, double y) {
        double fx = 1 - (REFERENCE_WIDTH - x) / (REFERENCE_HEIGHT * aspect);
        var ray = camera.ray(fx, y / REFERENCE_HEIGHT, aspect);
        if (ray.direction().y() >= 0) {
            throw new IllegalStateException("the camera does not see the table at " + x + ", " + y);
        }
        return ray.at(-ray.origin().y() / ray.direction().y());
    }

    /// A side's total on its medallion: a plate in the side's colour over a trim, gold and glowing
    /// while it leads. As the round's winner is decided (ADR 0059) it swells and glows, and settles.
    private static void medallion(TableSigns signs, Side side, Vec3 at, SignPalette palette, Optional<DigitSheet> digits,
                                  List<SignProp> props, List<DigitQuad> quads) {
        boolean leading = signs.leading(side);
        double compare = signs.side(side).compare();
        float swell = compare < 1 ? (float) Math.sin(Math.PI * compare) : 0;
        float size = MEDALLION * (1 + COMPARE_SWELL * swell);
        float glow = LEADING_GLOW + COMPARE_GLOW * swell;
        var trim = leading || swell > 0 ? new Paint(palette.leading(), glow) : Paint.of(palette.edge());
        props.add(new SignProp(SignShape.PLATE, place(at, 0, size * TRIM), trim, trim, trim));
        float raised = size * TRIM * SignMesh.PLATE_THICKNESS * 0.6f;
        var plate = new Paint(palette.side(side), COMPARE_GLOW * swell / 2);
        props.add(new SignProp(SignShape.PLATE, place(at, raised, size), plate, trim, trim));
        var digitsPaint = leading || swell > 0 ? new Paint(palette.leading(), glow) : Paint.of(palette.trailing());
        var on = at.plus(new Vec3(0, raised + size * SignMesh.top(SignShape.PLATE) + OVER, 0));
        digits.ifPresent(sheet -> number(quads, sheet, signs.side(side).total(), on,
                MEDALLION_DIGITS * size / MEDALLION, digitsPaint));
    }

    /// Two crowns side by side, lit in gold with the gem once won; the newest one won grows and glows
    /// as it lights up.
    private static void crowns(SideSigns side, Vec3 at, SignPalette palette, List<SignProp> props) {
        for (int i = 0; i < CROWNS; i++) {
            var centre = at.plus(new Vec3((i - (CROWNS - 1) / 2f) * CROWN_GAP, 0, 0));
            boolean lit = i < side.crowns();
            boolean igniting = lit && i == side.crowns() - 1 && side.ignite() < 1;
            float fresh = igniting ? (float) (1 - side.ignite()) : 0;
            float scale = CROWN * (1 + CROWN_POP * fresh);
            if (lit) {
                float glow = IGNITE_GLOW * fresh;
                props.add(new SignProp(SignShape.CROWN, place(centre, 0, scale), new Paint(palette.crown(), glow),
                        new Paint(palette.band(), glow), new Paint(palette.gem(), glow)));
            } else {
                var unlit = Paint.of(palette.unlit());
                props.add(new SignProp(SignShape.CROWN, place(centre, 0, scale), unlit, unlit, unlit));
            }
        }
    }

    /// The coin: its top the near side's colour, its bottom the far side's, the side whose turn it is
    /// up. As a turn begins it rises and turns over; on the near side's turn the glow ring lies
    /// around it, breathing.
    private static void coin(TableSigns signs, Vec3 at, double seconds, SignPalette palette, List<SignProp> props) {
        double turning = signs.turning();
        float rise = (float) (COIN_TOSS * Math.sin(Math.PI * turning));
        double up = signs.turn().map(side -> side == Side.NEAR ? 0 : Math.PI).orElse(0.0);
        double angle = up + Math.PI * (1 - turning);
        var centre = at.plus(new Vec3(0, COIN * SignMesh.COIN_HALF + rise, 0));
        var model = Mat4.translation(centre).times(Mat4.rotationX(angle)).times(Mat4.scaling(COIN));
        var near = signs.turn().isPresent() ? palette.near() : palette.neutral();
        var far = signs.turn().isPresent() ? palette.far() : palette.neutral();
        props.add(new SignProp(SignShape.COIN, model, Paint.of(near), Paint.of(far), Paint.of(palette.edge())));
        if (signs.turn().equals(Optional.of(Side.NEAR))) {
            float breath = (float) (0.9 + 0.35 * Math.sin(seconds * 3));
            var ring = new Paint(palette.turn(), breath);
            props.add(new SignProp(SignShape.RING, place(at, OVER, COIN), ring, ring, ring));
        }
    }

    /// The model of a shape lying at `at`, raised by `raise`, `scale` world units to its unit.
    static Mat4 place(Vec3 at, float raise, float scale) {
        return Mat4.translation(at.plus(new Vec3(0, raise, 0))).times(Mat4.scaling(scale));
    }

    /// The middle of the top of `shape` lying at `at` at `scale`, a hair over it.
    private static Vec3 top(Vec3 at, SignShape shape, float scale) {
        return at.plus(new Vec3(0, SignMesh.top(shape) * scale + OVER, 0));
    }

    /// `number` (clamped to 0 or more) written flat on the table, centred on `centre`, its digits
    /// `height` high, upright as the viewer reads them: up is away from the viewer (-z).
    static void number(List<DigitQuad> out, DigitSheet sheet, int number, Vec3 centre, float height, Paint paint) {
        int value = Math.max(0, number);
        float x = centre.x() - sheet.width(value) * height / 2;
        float bottom = centre.z() + height / 2;
        for (char c : Integer.toString(value).toCharArray()) {
            var glyph = sheet.glyph(c - '0');
            float width = glyph.aspect() * height;
            // The quad's x across, its y up the digit (towards -z), its normal up.
            var model = Mat4.ofRows(
                    width, 0, 0, x,
                    0, 0, 1, centre.y(),
                    0, -height, 0, bottom,
                    0, 0, 0, 1);
            out.add(new DigitQuad(model, glyph.box(), paint));
            x += width;
        }
    }
}
