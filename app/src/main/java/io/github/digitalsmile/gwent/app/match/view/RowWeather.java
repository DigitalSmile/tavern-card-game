package io.github.digitalsmile.gwent.app.match.view;

import io.github.digitalsmile.gwent.host.view.Snapshot;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.weather.Weather;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.EnumMap;
import java.util.Map;

/// The rules' row effects as the board draws them (ADR 0069; design system 6.4).
public final class RowWeather {

    private RowWeather() {
    }

    /// The weather of `effect`, one each.
    public static Weather of(RowEffect effect) {
        return switch (effect) {
            case FROST -> Weather.FROST;
            case FOG -> Weather.FOG;
            case RAIN -> Weather.RAIN;
            case STORM -> Weather.STORM;
            case CATACLYSM -> Weather.CATACLYSM;
            case BLOOD_MOON -> Weather.BLOOD_MOON;
            case DRAGONS_DREAM -> Weather.DRAGONS_DREAM;
        };
    }

    /// The lane of `row` on `side`, seen from `viewer`.
    public static Lane lane(int side, Row row, int viewer) {
        return MatchProjection.lane(row.zone(), side, viewer).orElseThrow();
    }

    /// Every row's weather in `state`, seen from `viewer`.
    public static Map<Lane, Weather> of(Snapshot state, int viewer) {
        var out = new EnumMap<Lane, Weather>(Lane.class);
        for (int side = 0; side < 2; side++) {
            for (var row : Row.values()) {
                int s = side;
                state.rowEffect(side, row).ifPresent(effect -> out.put(lane(s, row, viewer), of(effect)));
            }
        }
        return out;
    }
}
