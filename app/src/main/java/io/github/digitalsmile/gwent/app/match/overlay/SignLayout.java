package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.match.overlay.Sign.Crown;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Diamond;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Label;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Oval;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.app.match.view.Tally;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/// Where the board's signs go and what they look like (ADR 0046): a pure function from the
/// scoreboard, the cards' tally and the moment's announcements to [Sign]s in the view's pixels.
///
/// The right column follows the design system's 1080p measurements (2.2, 9.2), scaled with the
/// view's height and kept to the right edge: the opponent's total at y 379, its crowns at 436, the
/// coin at 540, the player's crowns at 628 and total at 698, the hand counts at the column's top
/// and bottom. The "passed" plaques sit at the top centre (the opponent's) and the bottom centre
/// (the player's). Row totals and pile counts are pinned to the board through `project`, so they
/// stay on their row and pile however the window is shaped. Banners go across the middle, last, over
/// everything.
public final class SignLayout {

    /// The reference frame the measurements are in.
    static final double REFERENCE_WIDTH = 1920;
    static final double REFERENCE_HEIGHT = 1080;
    /// The right column's centre and rows (design system 2.2).
    static final double COLUMN_X = 1858;
    static final double COIN_X = 1850;
    static final double COIN_Y = 540;
    static final double TOTAL_Y_PLAYER = 698;
    static final double TOTAL_Y_OPPONENT = 379;
    static final double CROWN_X = 1848;
    static final double CROWN_Y_PLAYER = 628;
    static final double CROWN_Y_OPPONENT = 436;
    static final double HAND_Y_PLAYER = 1050;
    static final double HAND_Y_OPPONENT = 30;
    static final double PLAQUE_Y = 73;
    /// How many cards a hand holds at most, for the `n/10` count.
    static final int HAND_LIMIT = 10;
    /// How many rounds win the match: one crown each.
    static final int CROWNS = 2;

    private SignLayout() {
    }

    /// The signs of one frame.
    ///
    /// @param width   the view's width in pixels
    /// @param height  the view's height in pixels
    /// @param project a point on the board to fractions of the view (x across, y down)
    /// @param passed  what a "passed" plaque says, in the current language (ADR 0048)
    public static List<Sign> of(double width, double height, Function<Vec3, Vec3> project, Scoreboard board,
                                Tally tally, Moment moment, OverlayInks inks, String passed) {
        var out = new ArrayList<Sign>();
        if (width <= 0 || height <= 0) {
            return out;
        }
        var frame = new Frame(width, height);
        rows(frame, project, tally, inks, out);
        piles(frame, project, board, inks, out);
        for (var seat : Seat.values()) {
            total(frame, seat, tally, inks, out);
            crowns(frame, seat, board.side(seat).roundWins(), moment.ignite(seat), inks, out);
            hand(frame, seat, tally.hand(seat), inks, out);
        }
        coin(frame, board, moment.coin(), inks, out);
        for (var seat : Seat.values()) {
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

    private static void rows(Frame frame, Function<Vec3, Vec3> project, Tally tally, OverlayInks inks, List<Sign> out) {
        for (var lane : Lane.values()) {
            if (!lane.isRow()) {
                continue;
            }
            var at = project.apply(BoardLayout.rowTotal(lane));
            double x = at.x() * frame.width();
            double y = at.y() * frame.height();
            double r = frame.size(17);
            var seat = lane == Lane.PLAYER_MELEE || lane == Lane.PLAYER_RANGED ? Seat.PLAYER : Seat.OPPONENT;
            out.add(new Oval(x, y, r, r, inks.disc(), inks.side(seat), frame.size(2.5)));
            out.add(new Label(x, y, frame.size(17), Integer.toString(tally.row(lane)), inks.text()));
        }
    }

    private static void piles(Frame frame, Function<Vec3, Vec3> project, Scoreboard board, OverlayInks inks, List<Sign> out) {
        for (var pile : Pile.values()) {
            var side = board.side(pile.isPlayers() ? Seat.PLAYER : Seat.OPPONENT);
            int count = pile.isDeck() ? side.deck().count() : side.graveyard().count();
            var at = project.apply(BoardLayout.pileTop(pile, count).position());
            double x = at.x() * frame.width();
            double y = at.y() * frame.height();
            out.add(new Diamond(x, y, frame.size(34), inks.disc(), inks.edge()));
            out.add(new Label(x, y, frame.size(15), Integer.toString(count), inks.text()));
        }
    }

    private static void total(Frame frame, Seat seat, Tally tally, OverlayInks inks, List<Sign> out) {
        int mine = tally.total(seat);
        int theirs = tally.total(seat.other());
        boolean leading = mine > theirs;
        double x = frame.right(COLUMN_X);
        double y = frame.y(seat == Seat.PLAYER ? TOTAL_Y_PLAYER : TOTAL_Y_OPPONENT);
        if (leading) {
            out.add(new Plate(x, y, frame.size(87), frame.size(66), frame.size(10), OverlayInks.fade(inks.leading(), 0.3),
                    0, 0));
        }
        out.add(new Plate(x, y, frame.size(75), frame.size(54), frame.size(6), inks.side(seat),
                leading ? inks.leading() : inks.edge(), frame.size(2)));
        out.add(new Label(x, y, frame.size(34), Integer.toString(mine), leading ? inks.leading() : inks.trailing()));
    }

    private static void crowns(Frame frame, Seat seat, int wins, double ignite, OverlayInks inks, List<Sign> out) {
        double y = frame.y(seat == Seat.PLAYER ? CROWN_Y_PLAYER : CROWN_Y_OPPONENT);
        double size = frame.size(22);
        for (int i = 0; i < CROWNS; i++) {
            double x = frame.right(CROWN_X) + (i - (CROWNS - 1) / 2.0) * frame.size(26);
            boolean lit = i < wins;
            if (lit && i == wins - 1 && ignite < 1) {
                double r = frame.size(18 + 14 * ignite);
                out.add(new Oval(x, y, r, r, OverlayInks.fade(inks.crown(), 0.6 * (1 - ignite)), 0, 0));
            }
            out.add(lit ? new Crown(x, y, size, inks.crown(), inks.crownShade(), inks.gem())
                    : new Crown(x, y, size, inks.unlit(), inks.unlit(), inks.unlit()));
        }
    }

    private static void hand(Frame frame, Seat seat, int count, OverlayInks inks, List<Sign> out) {
        out.add(new Label(frame.right(COLUMN_X), frame.y(seat == Seat.PLAYER ? HAND_Y_PLAYER : HAND_Y_OPPONENT),
                frame.size(20), count + "/" + HAND_LIMIT, inks.text()));
    }

    /// The coin, its face the colour of the side whose turn it is, turning over (squeezed across)
    /// as a turn begins; on the player's turn ringed with the glow.
    private static void coin(Frame frame, Scoreboard board, double turning, OverlayInks inks, List<Sign> out) {
        double x = frame.right(COIN_X);
        double y = frame.y(COIN_Y);
        double r = frame.size(34);
        if (board.turn().filter(seat -> seat == Seat.PLAYER).isPresent()) {
            out.add(new Oval(x, y, r + frame.size(9), r + frame.size(9), OverlayInks.fade(inks.turn(), 0.35),
                    inks.turn(), frame.size(3)));
        }
        double across = r * Math.max(0.08, Math.abs(Math.cos(Math.PI * turning)));
        int face = board.turn().map(inks::side).orElse(inks.neutral());
        out.add(new Oval(x, y, across, r, face, inks.edge(), frame.size(3)));
    }

    /// A seat's "passed" plaque, stamped down: from 1.6 times its size and transparent to rest.
    private static void plaque(Frame frame, Seat seat, double stamp, OverlayInks inks, String passed, List<Sign> out) {
        double grow = 1 + 0.6 * (1 - stamp) * (1 - stamp);
        double x = frame.width() / 2;
        double y = seat == Seat.OPPONENT ? frame.y(PLAQUE_Y) : frame.height() - frame.y(PLAQUE_Y);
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
