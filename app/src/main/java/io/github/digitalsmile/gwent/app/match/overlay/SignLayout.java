package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.match.overlay.Sign.Label;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.TableSide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// Where the board's flat signs go and what they look like (ADR 0046, ADR 0056): a pure function
/// from the scoreboard and the moment's announcements to [Sign]s in the view's
/// pixels. The totals, crowns, coin, row totals and pile counts are props in the scene since
/// ADR 0056 (`render.sign`); what stays flat is what the design system calls widgets (9.2).
///
/// The "passed" plaques sit at the top centre (the opponent's) and the bottom centre (the player's),
/// 1080p measurements scaled with the view's height. Banners go across the middle, last, over
/// everything. The hands' `n/10` counts are gone since ADR 0161: the hands show their cards.
public final class SignLayout {

    /// The reference frame the measurements are in.
    static final double REFERENCE_HEIGHT = 1080;
    static final double PLAQUE_Y = 73;

    private SignLayout() {
    }

    /// The signs of one frame.
    ///
    /// @param width  the view's width in pixels
    /// @param height the view's height in pixels
    /// @param passed what a "passed" plaque says, in the current language (ADR 0048)
    public static List<Sign> of(double width, double height, Scoreboard board, Moment moment,
                                OverlayInks inks, String passed) {
        var out = new ArrayList<Sign>();
        if (width <= 0 || height <= 0) {
            return out;
        }
        var frame = new Frame(width, height);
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

        double y(double y) {
            return y * scale();
        }

        double size(double value) {
            return value * scale();
        }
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
