package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.weather.Weather;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// What the board shows besides the cards (ADR 0046): the round, whose turn the coin shows, per
/// seat the crowns, the pass plaque and the piles, and the rows' weather (ADR 0069). The scores are
/// the cards' own: see [Tally].
///
/// @param round    the round being played, 0 before the first
/// @param turn     whose turn it is; empty before the coin is tossed and once the match is over
/// @param player   the viewer's side
/// @param opponent the other side
/// @param weather  the rows with a row effect, and which
public record Scoreboard(int round, Optional<TableSide> turn, SideBoard player, SideBoard opponent,
                         Map<Lane, Weather> weather) {

    /// Before anything is dealt.
    public static final Scoreboard EMPTY = new Scoreboard(0, Optional.empty(), SideBoard.EMPTY, SideBoard.EMPTY);

    public Scoreboard {
        Objects.requireNonNull(turn, "turn");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(opponent, "opponent");
        weather = Map.copyOf(weather);
    }

    /// A board with no weather.
    public Scoreboard(int round, Optional<TableSide> turn, SideBoard player, SideBoard opponent) {
        this(round, turn, player, opponent, Map.of());
    }

    public SideBoard side(TableSide seat) {
        return seat == TableSide.PLAYER ? player : opponent;
    }

    /// The same board with `seat`'s side replaced.
    public Scoreboard with(TableSide seat, SideBoard value) {
        return seat == TableSide.PLAYER ? new Scoreboard(round, turn, value, opponent, weather)
                : new Scoreboard(round, turn, player, value, weather);
    }

    public Scoreboard withRound(int value) {
        return new Scoreboard(value, turn, player, opponent, weather);
    }

    public Scoreboard withTurn(Optional<TableSide> value) {
        return new Scoreboard(round, value, player, opponent, weather);
    }

    /// The same board with `lane`'s weather `value` (empty for none).
    public Scoreboard withWeather(Lane lane, Optional<Weather> value) {
        var next = new EnumMap<Lane, Weather>(Lane.class);
        next.putAll(weather);
        value.ifPresentOrElse(w -> next.put(lane, w), () -> next.remove(lane));
        return new Scoreboard(round, turn, player, opponent, next);
    }
}
