package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.board.art.TablePicture;
import io.github.digitalsmile.tavern.render.face.DigitSheet;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Where the board's signs stand and how they look (ADR 0056): a pure function from the
/// [TableSigns] to [SignProp]s and the [DigitQuad]s of their counts.
///
/// The right column stands by the board (ADR 0066), just outside the frame's right rail
/// ([BoardLayout#SIGNS_X]): each side's medallion level between its two rows, its crowns between the
/// medallion and the coin, the coin on the centre line. It moves with the board, whatever the camera
/// and the window. Each row's tile lies at the row's right end, each pile's diamond on its top. Counts
/// lie flat on their sign's top, upright as the viewer reads them.
public final class SignArrangement {

    /// Sizes in world units: half-widths of the shapes, heights of the digits.
    static final float MEDALLION = 0.26f;
    static final float TRIM = 1.14f;
    static final float MEDALLION_DIGITS = 0.2f;
    static final float CROWN = 0.1f;
    static final float CROWN_GAP = 0.25f;
    /// How much larger a crown is while it lights up, at first.
    static final float CROWN_POP = 0.35f;
    /// A crown picture's half-width (ADR 0119): it lies on the table like the other signs' pictures,
    /// foreshortened by the camera, so it is a little larger than the flat crown to read as well
    /// (ADR 0121), and the pair stands [#CROWN_PICTURE_GAP] apart.
    static final float CROWN_SPRITE = 0.14f;
    static final float CROWN_PICTURE_GAP = 0.3f;
    static final float COIN = 0.22f;
    /// How far past the coin's rim a click still lands on it, over its radius.
    static final float COIN_REACH = 1.35f;
    /// How high the coin rises as it turns over.
    static final float COIN_TOSS = 0.35f;
    /// The turn ring's glow: the card mark's (card.frag, `GLOW_MARK` 2.2 over the sign shader's 2).
    static final float RING_GLOW = 1.1f;
    /// A row tile's half-width, on the rail (ADR 0121): the score tile at the right end of each row
    /// and, with the pictures, the emblem tile at its left end (ADR 0150).
    static final float TILE = 0.22f;
    /// A row count's height: centred on its score tile, which has no emblem to leave room for.
    static final float ROW_DIGITS = 0.14f;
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

    /// The signs of `signs` at `seconds` on the canvas's clock in their paints alone; without `digits`
    /// the counts are not written.
    public static Signs of(TableSigns signs, double seconds, SignPalette palette, Optional<DigitSheet> digits) {
        return of(signs, seconds, palette, digits, false);
    }

    /// The signs of `signs`; with `pictures` (ADR 0119) the coin, the medallions, the row tiles and
    /// the pile diamonds wear the table objects' pictures on their tops, and the crowns are the
    /// painted crowns standing turned to the camera.
    public static Signs of(TableSigns signs, double seconds, SignPalette palette, Optional<DigitSheet> digits,
                           boolean pictures) {
        Objects.requireNonNull(signs, "signs");
        var props = new ArrayList<SignProp>();
        var quads = new ArrayList<DigitQuad>();
        for (var side : Side.values()) {
            medallion(signs, side, medallionAt(side), palette, digits, pictures, props, quads);
            crowns(signs.side(side), crownsAt(side), palette, pictures, props);
        }
        coin(signs, coinAt(), seconds, palette, pictures, props);
        for (var lane : Lane.values()) {
            if (lane.isRow()) {
                rowTiles(lane, signs.row(lane), palette, digits, pictures, props, quads);
            }
        }
        for (var pile : Pile.values()) {
            int count = signs.pile(pile);
            var at = BoardLayout.pileTop(pile, count).position();
            props.add(new SignProp(SignShape.DIAMOND, place(at, 0, DIAMOND), Paint.of(palette.ground()),
                    Paint.of(palette.edge()), Paint.of(palette.edge()),
                    pictures ? TablePicture.PILE.layer() : TablePicture.NONE, TablePicture.NONE));
            digits.ifPresent(sheet -> number(quads, sheet, count, top(at, SignShape.DIAMOND, DIAMOND), PILE_DIGITS,
                    Paint.of(palette.text())));
        }
        return new Signs(props, quads);
    }

    /// `lane`'s tiles (ADR 0150): its score at the right end, the count centred on a tile in its
    /// side's colour; with the pictures, its emblem at the left end, on a tile of its own. Without
    /// the pictures there is no emblem to show, so no left tile.
    private static void rowTiles(Lane lane, int count, SignPalette palette, Optional<DigitSheet> digits,
                                 boolean pictures, List<SignProp> props, List<DigitQuad> quads) {
        var side = lane == Lane.PLAYER_MELEE || lane == Lane.PLAYER_RANGED ? Side.NEAR : Side.FAR;
        var ground = Paint.of(palette.ground());
        var edge = Paint.of(palette.side(side));
        var score = BoardLayout.rowTotal(lane);
        var blank = side == Side.NEAR ? TablePicture.SCORE_NEAR : TablePicture.SCORE_FAR;
        props.add(new SignProp(SignShape.TILE, place(score, 0, TILE), ground, edge, edge,
                pictures ? blank.layer() : TablePicture.NONE, TablePicture.NONE));
        digits.ifPresent(sheet -> number(quads, sheet, count, top(score, SignShape.TILE, TILE), ROW_DIGITS,
                Paint.of(palette.text())));
        if (pictures) {
            props.add(new SignProp(SignShape.TILE, place(BoardLayout.rowEmblem(lane), 0, TILE), ground, edge, edge,
                    tile(lane).layer(), TablePicture.NONE));
        }
    }

    /// The picture of `lane`'s emblem tile: its row's emblem in its side's colour.
    static TablePicture tile(Lane lane) {
        return switch (lane) {
            case PLAYER_MELEE -> TablePicture.MELEE_NEAR;
            case PLAYER_RANGED -> TablePicture.RANGED_NEAR;
            case OPPONENT_MELEE -> TablePicture.MELEE_FAR;
            case OPPONENT_RANGED -> TablePicture.RANGED_FAR;
            default -> throw new IllegalArgumentException(lane + " is not a row");
        };
    }

    /// Where `side`'s medallion lies on the table: by the board, level between its rows.
    public static Vec3 medallionAt(Side side) {
        return new Vec3(BoardLayout.SIGNS_X, 0, side == Side.NEAR ? BoardLayout.MEDALLION_Z : -BoardLayout.MEDALLION_Z);
    }

    /// Where the middle of `side`'s crowns lies on the table.
    public static Vec3 crownsAt(Side side) {
        return new Vec3(BoardLayout.SIGNS_X, 0, side == Side.NEAR ? BoardLayout.CROWNS_Z : -BoardLayout.CROWNS_Z);
    }

    /// Where the coin lies on the table: by the board, on the centre line.
    public static Vec3 coinAt() {
        return new Vec3(BoardLayout.SIGNS_X, 0, 0);
    }

    /// The coin's radius on the table, in world units.
    public static float coinRadius() {
        return COIN;
    }

    /// Whether `point`, a point on the surface (y = 0), is on the coin, the match's turn button (ADR
    /// 0125): within its radius and a third more, so a click on its rim or its ring counts.
    public static boolean onCoin(Vec3 point) {
        var coin = coinAt();
        return Math.hypot(point.x() - coin.x(), point.z() - coin.z()) <= COIN * COIN_REACH;
    }

    /// A side's total on its medallion: a plate in the side's colour over a trim, gold and glowing
    /// while it leads. As the round's winner is decided (ADR 0059) it swells and glows, and settles.
    private static void medallion(TableSigns signs, Side side, Vec3 at, SignPalette palette, Optional<DigitSheet> digits,
                                  boolean pictures, List<SignProp> props, List<DigitQuad> quads) {
        boolean leading = signs.leading(side);
        double compare = signs.side(side).compare();
        float swell = compare < 1 ? (float) Math.sin(Math.PI * compare) : 0;
        float size = MEDALLION * (1 + COMPARE_SWELL * swell);
        float glow = LEADING_GLOW + COMPARE_GLOW * swell;
        var trim = leading || swell > 0 ? new Paint(palette.leading(), glow) : Paint.of(palette.edge());
        props.add(new SignProp(SignShape.PLATE, place(at, 0, size * TRIM), trim, trim, trim));
        float raised = size * TRIM * SignMesh.PLATE_THICKNESS * 0.6f;
        var plate = new Paint(palette.side(side), COMPARE_GLOW * swell / 2);
        var picture = side == Side.NEAR ? TablePicture.MEDALLION_NEAR : TablePicture.MEDALLION_FAR;
        props.add(new SignProp(SignShape.PLATE, place(at, raised, size), plate, trim, trim,
                pictures ? picture.layer() : TablePicture.NONE, TablePicture.NONE));
        var digitsPaint = leading || swell > 0 ? new Paint(palette.leading(), glow) : Paint.of(palette.trailing());
        var on = at.plus(new Vec3(0, raised + size * SignMesh.top(SignShape.PLATE) + OVER, 0));
        digits.ifPresent(sheet -> number(quads, sheet, signs.side(side).total(), on,
                MEDALLION_DIGITS * size / MEDALLION, digitsPaint));
    }

    /// Two crowns side by side, lit in gold with the gem once won; the newest one won grows and glows
    /// as it lights up.
    private static void crowns(SideSigns side, Vec3 at, SignPalette palette, boolean pictures, List<SignProp> props) {
        for (int i = 0; i < CROWNS; i++) {
            var centre = at.plus(new Vec3((i - (CROWNS - 1) / 2f) * (pictures ? CROWN_PICTURE_GAP : CROWN_GAP), 0, 0));
            boolean lit = i < side.crowns();
            boolean igniting = lit && i == side.crowns() - 1 && side.ignite() < 1;
            float fresh = igniting ? (float) (1 - side.ignite()) : 0;
            float scale = CROWN * (1 + CROWN_POP * fresh);
            if (pictures) {
                var paint = new Paint(palette.crown(), lit ? IGNITE_GLOW * fresh : 0);
                var picture = lit ? TablePicture.CROWN_LIT : TablePicture.CROWN_UNLIT;
                props.add(new SignProp(SignShape.SPRITE, lying(centre, CROWN_SPRITE * scale / CROWN), paint, paint,
                        paint, picture.layer(), TablePicture.NONE));
            } else if (lit) {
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
    private static void coin(TableSigns signs, Vec3 at, double seconds, SignPalette palette, boolean pictures,
                             List<SignProp> props) {
        double turning = signs.turning();
        float rise = (float) (COIN_TOSS * Math.sin(Math.PI * turning));
        double up = signs.turn().map(side -> side == Side.NEAR ? 0 : Math.PI).orElse(0.0);
        double angle = up + Math.PI * (1 - turning);
        var centre = at.plus(new Vec3(0, COIN * SignMesh.COIN_HALF + rise, 0));
        var model = Mat4.translation(centre).times(Mat4.rotationX(angle)).times(Mat4.scaling(COIN));
        var near = signs.turn().isPresent() ? palette.near() : palette.neutral();
        var far = signs.turn().isPresent() ? palette.far() : palette.neutral();
        props.add(new SignProp(SignShape.COIN, model, Paint.of(near), Paint.of(far), Paint.of(palette.edge()),
                pictures ? TablePicture.COIN_NEAR.layer() : TablePicture.NONE,
                pictures ? TablePicture.COIN_FAR.layer() : TablePicture.NONE));
        if (signs.turn().equals(Optional.of(Side.NEAR))) {
            // As bright as the band of a card the player can act on, breathing a little (ADR 0121).
            float breath = (float) (RING_GLOW + 0.1 * Math.sin(seconds * 3));
            var ring = new Paint(palette.turn(), breath);
            props.add(new SignProp(SignShape.RING, place(at, OVER, COIN), ring, ring, ring));
        }
    }

    /// The model of a shape lying at `at`, raised by `raise`, `scale` world units to its unit.
    static Mat4 place(Vec3 at, float raise, float scale) {
        return Mat4.translation(at.plus(new Vec3(0, raise, 0))).times(Mat4.scaling(scale));
    }

    /// The model of a picture lying on the table, centred on `at`, `scale` world units to its unit,
    /// its top away from the viewer: seen in the camera's perspective like the table it lies on
    /// (ADR 0121; a sprite turned to the camera looked pasted on the screen).
    static Mat4 lying(Vec3 at, float scale) {
        return Mat4.translation(at.plus(new Vec3(0, OVER, SignMesh.SPRITE_HEIGHT / 2 * scale)))
                .times(Mat4.rotationX(-Math.PI / 2)).times(Mat4.scaling(scale));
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
