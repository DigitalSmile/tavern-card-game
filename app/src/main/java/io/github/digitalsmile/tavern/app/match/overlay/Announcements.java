package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.present.Cue;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The board's announcements as they fire (ADR 0046): the latest banner, the pass plaques being
/// stamped, the coin turning, a crown lighting up. The screen fires a keyframe's cues when it shows
/// the keyframe; the overlay asks for the [Moment] every frame. Times are the scene's clock, in
/// seconds; every clip is shortened by the speed setting. UI thread only.
public final class Announcements {

    /// How long a plaque's stamp, the coin's turn and a crown's lighting take at speed ×1 (design
    /// system 7: "Pass … 300 ms", "Coin flip … 400 ms", "crown ignites 700 ms").
    static final double STAMP = 0.3;
    static final double COIN = 0.4;
    static final double IGNITE = 0.7;
    /// The round's score compare (design system 7: "score compare, 600 ms"; ADR 0059).
    static final double COMPARE = 0.6;

    private final MotionTokens tokens;
    private Optional<Fired> banner = Optional.empty();
    private final Map<TableSide, Double> stamps = new EnumMap<>(TableSide.class);
    private final Map<TableSide, Double> ignites = new EnumMap<>(TableSide.class);
    private final Map<TableSide, Double> compares = new EnumMap<>(TableSide.class);
    private double coin = Double.NEGATIVE_INFINITY;

    private record Fired(Banner banner, double at) {
    }

    public Announcements(MotionTokens tokens) {
        this.tokens = Objects.requireNonNull(tokens, "tokens");
    }

    /// Fires `cues` at `now`, banners in the language of `texts`; a newer banner replaces the one up.
    public void fire(List<Cue> cues, double now, Texts texts) {
        for (var cue : cues) {
            Banner.of(cue, texts).ifPresent(value -> banner = Optional.of(new Fired(value, now)));
            switch (cue) {
                case Cue.Pass(var seat) -> stamps.put(seat, now);
                case Cue.Turn _, Cue.Coin _ -> coin = now;
                case Cue.ScoreCompare(var winner) -> winner.ifPresent(seat -> compares.put(seat, now));
                case Cue.Crowns(var lit, int _, int _) -> lit.forEach(seat -> ignites.put(seat, now));
                case Cue.RoundOver _, Cue.RoundStart _, Cue.Sky _, Cue.Strike _ -> {
                }
            }
        }
    }

    /// Forgets everything: a new match.
    public void clear() {
        banner = Optional.empty();
        stamps.clear();
        ignites.clear();
        compares.clear();
        coin = Double.NEGATIVE_INFINITY;
    }

    /// What shows at `now`.
    public Moment at(double now) {
        double speed = tokens.speed();
        var shown = banner.flatMap(fired -> {
            double alpha = fired.banner().alpha((now - fired.at()) * speed);
            return alpha > 0 ? Optional.of(new Moment.Shown(fired.banner(), alpha)) : Optional.empty();
        });
        var stamping = new EnumMap<TableSide, Double>(TableSide.class);
        stamps.forEach((seat, at) -> stamping.put(seat, progress(now, at, STAMP)));
        var lighting = new EnumMap<TableSide, Double>(TableSide.class);
        ignites.forEach((seat, at) -> lighting.put(seat, progress(now, at, IGNITE)));
        var comparing = new EnumMap<TableSide, Double>(TableSide.class);
        compares.forEach((seat, at) -> comparing.put(seat, progress(now, at, COMPARE)));
        return new Moment(shown, stamping, progress(now, coin, COIN), lighting, comparing);
    }

    private double progress(double now, double at, double seconds) {
        return Math.clamp((now - at) * tokens.speed() / seconds, 0, 1);
    }
}
