package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.match.overlay.Sign.Label;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.TableSide;
import io.github.digitalsmile.gwent.app.match.view.Tally;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// Where the board's flat signs go and what they look like (ADR 0046, ADR 0056): a pure function
/// from the scoreboard, the cards' tally and the moment's announcements to [Sign]s in the view's
/// pixels. The totals, crowns, coin, row totals and pile counts are props in the scene since
/// ADR 0056 (`render.sign`); what stays flat is what the design system calls widgets (9.2).
///
/// The hand counts sit at the top and bottom of the right column (1080p measurements scaled with the
/// view's height and kept to the right edge). The "passed" plaques sit at the top centre (the
/// opponent's) and the bottom centre (the player's). Banners go across the middle, last, over
/// everything.
public final class SignLayout {

    /// The reference frame the measurements are in.
    static final double REFERENCE_WIDTH = 1920;
    static final double REFERENCE_HEIGHT = 1080;
    /// The right column's centre and the hand counts' rows (design system 2.2).
    static final double COLUMN_X = 1858;
    static final double HAND_Y_PLAYER = 1050;
    static final double HAND_Y_OPPONENT = 30;
    static final double PLAQUE_Y = 73;
    /// How many cards a hand holds at most, for the `n/10` count.
    static final int HAND_LIMIT = 10;

    private SignLayout() {
    }

    /// The signs of one frame.
    ///
    /// @param width  the view's width in pixels
    /// @param height the view's height in pixels
    /// @param passed what a "passed" plaque says, in the current language (ADR 0048)
    public static List<Sign> of(double width, double height, Scoreboard board, Tally tally, Moment moment,
                                OverlayInks inks, String passed) {
        var out = new ArrayList<Sign>();
        if (width <= 0 || height <= 0) {
            return out;
        }
        var frame = new Frame(width, height);
        for (var seat : TableSide.values()) {
            hand(frame, seat, tally.hand(seat), inks, out);
        }
        for (var seat : TableSide.values()) {
            if (board.side(seat).passed()) {
                plaque(frame, seat, moment.stamp(seat), inks, passed, out);
            }
        }
        moment.banner().ifPresent(shown -> banner(frame, shown, inks, out));
        return out;
    }

    /// The view's size and the 1080p reference scaled to its height.
    private record Frame(double width, double height) {

        double scale() {
            return height / REFERENCE_HEIGHT;
        }

        /// A reference x of the right column, kept to the right edge.
        double right(double x) {
            return width - (REFERENCE_WIDTH - x) * scale();
        }

        double y(double y) {
            return y * scale();
        }

        double size(double value) {
            return value * scale();
        }
    }

    private static void hand(Frame frame, TableSide seat, int count, OverlayInks inks, List<Sign> out) {
        out.add(new Label(frame.right(COLUMN_X), frame.y(seat == TableSide.PLAYER ? HAND_Y_PLAYER : HAND_Y_OPPONENT),
                frame.size(20), count + "/" + HAND_LIMIT, inks.text()));
    }


    /// A seat's "passed" plaque, stamped down: from 1.6 times its size and transparent to rest.
    private static void plaque(Frame frame, TableSide seat, double stamp, OverlayInks inks, String passed, List<Sign> out) {
        double grow = 1 + 0.6 * (1 - stamp) * (1 - stamp);
        double x = frame.width() / 2;
        double y = seat == TableSide.OPPONENT ? frame.y(PLAQUE_Y) : frame.height() - frame.y(PLAQUE_Y);
        out.add(new Plate(x, y, frame.size(157) * grow, frame.size(43) * grow, frame.size(6),
                OverlayInks.fade(inks.disc(), stamp), OverlayInks.fade(inks.edge(), stamp), frame.size(2)));
        out.add(new Label(x, y, frame.size(24) * grow, passed, OverlayInks.fade(inks.text(), stamp)));
    }

    private static void banner(Frame frame, Moment.Shown shown, OverlayInks inks, List<Sign> out) {
        var banner = shown.banner();
        double alpha = shown.alpha();
        double x = frame.width() / 2;
        double y = frame.height() * 0.45;
        boolean two = !banner.subtitle().isEmpty();
        double height = frame.size(two ? 150 : 110);
        int cloth = switch (banner.cloth()) {
            case PLAYER -> inks.player();
            case OPPONENT -> inks.opponent();
            case WON -> inks.cloth();
            case PLAIN -> inks.neutral();
        };
        out.add(new Plate(x, y, frame.size(760), height, frame.size(8), OverlayInks.fade(cloth, 0.92 * alpha),
                OverlayInks.fade(inks.trim(), alpha), frame.size(3)));
        double titleY = two ? y - frame.size(18) : y;
        out.add(new Label(x, titleY, frame.size(46), banner.title().toUpperCase(Locale.ROOT), OverlayInks.fade(inks.type(), alpha)));
        if (two) {
            out.add(new Label(x, y + frame.size(38), frame.size(22), banner.subtitle(), OverlayInks.fade(inks.type(), alpha)));
        }
    }
}
