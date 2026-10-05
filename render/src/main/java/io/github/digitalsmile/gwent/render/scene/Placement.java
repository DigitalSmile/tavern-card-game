package io.github.digitalsmile.gwent.render.scene;

import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.math.Mat4;

import java.util.Objects;

/// Where a scene card is: in a lane, laid out with the lane's other cards, or at a pose of its own
/// (a card in flight, a stress grid).
public sealed interface Placement {

    record InLane(Lane lane) implements Placement {
        public InLane {
            Objects.requireNonNull(lane, "lane");
        }
    }

    record Free(Mat4 pose) implements Placement {
        public Free {
            Objects.requireNonNull(pose, "pose");
        }
    }

    static Placement in(Lane lane) {
        return new InLane(lane);
    }

    static Placement at(Mat4 pose) {
        return new Free(pose);
    }
}
