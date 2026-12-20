package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.present.Cue;
import io.github.digitalsmile.tavern.app.match.view.TableSide;

import java.util.Objects;
import java.util.Optional;

/// A banner across the board (ADR 0046; design system 7): what it says, its cloth, and how long it
/// fades in, holds and fades out, in seconds at speed ×1.
///
/// | Cue | Says | In, hold, out |
/// |---|---|---|
/// | the coin toss | who goes first | 0.2, 0.9, 0.3 |
/// | a turn | whose turn | 0.2, 0.5, 0.2 (design system 7, "Turn change") |
/// | a round scored | won, lost or drawn, with the scores | 0.2, 1.5, 0.3 ("Round end") |
/// | a round begins | its number | 0.2, 0.6, 0.2 |
///
/// A pass has no banner: its plaque is stamped instead.
///
/// @param title    the large line, upper case when drawn
/// @param subtitle the small line under it; empty for none
public record Banner(String title, String subtitle, Cloth cloth, double in, double hold, double out) {

    /// What a banner is made of: a side's colour, the victory cloth, or plain.
    public enum Cloth {
        PLAYER,
        OPPONENT,
        WON,
        PLAIN
    }

    public Banner {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(subtitle, "subtitle");
        Objects.requireNonNull(cloth, "cloth");
    }

    /// The banner `cue` raises, if any, in the language of `texts` (ADR 0048).
    public static Optional<Banner> of(Cue cue, Texts texts) {
        return switch (cue) {
            case Cue.Coin(var first) -> Optional.of(new Banner(
                    texts.get(first == TableSide.PLAYER ? MatchMsg.BANNER_YOU_FIRST : MatchMsg.BANNER_OPPONENT_FIRST),
                    "", cloth(first), 0.2, 0.9, 0.3));
            case Cue.Turn(var seat) -> Optional.of(new Banner(
                    texts.get(seat == TableSide.PLAYER ? MatchMsg.BANNER_YOUR_TURN : MatchMsg.BANNER_OPPONENT_TURN), "",
                    cloth(seat), 0.2, 0.5, 0.2));
            case Cue.Pass _, Cue.ScoreCompare _, Cue.Crowns _, Cue.Sky _, Cue.Strike _ -> Optional.empty();
            case Cue.RoundOver(int round, int player, int opponent, var winner, int _, int _) -> Optional.of(new Banner(
                    texts.get(winner.map(seat -> seat == TableSide.PLAYER ? MatchMsg.BANNER_ROUND_WON : MatchMsg.BANNER_ROUND_LOST)
                            .orElse(MatchMsg.BANNER_ROUND_DRAWN)),
                    texts.get(MatchMsg.BANNER_ROUND_SCORE, round, player, opponent),
                    winner.map(seat -> seat == TableSide.PLAYER ? Cloth.WON : Cloth.OPPONENT).orElse(Cloth.PLAIN), 0.2, 1.5, 0.3));
            case Cue.RoundStart(int round) -> Optional.of(new Banner(texts.get(MatchMsg.ROUND, round), "", Cloth.PLAIN,
                    0.2, 0.6, 0.2));
        };
    }

    private static Cloth cloth(TableSide seat) {
        return seat == TableSide.PLAYER ? Cloth.PLAYER : Cloth.OPPONENT;
    }

    /// Seconds from its start to gone, at speed ×1.
    public double duration() {
        return in + hold + out;
    }

    /// How opaque it is `t` seconds (at speed ×1) after its start: rising, held, falling, then 0.
    public double alpha(double t) {
        if (t < 0 || t >= duration()) {
            return 0;
        }
        if (t < in) {
            return t / in;
        }
        if (t < in + hold) {
            return 1;
        }
        return 1 - (t - in - hold) / out;
    }
}
