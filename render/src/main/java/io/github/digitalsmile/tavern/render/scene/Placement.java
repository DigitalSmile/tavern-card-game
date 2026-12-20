package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.Lane;

import java.util.Objects;

/// Where a scene card is: in a lane, laid out with the lane's other cards, or at a pose of its own
/// (a card in flight, a stress grid).
public sealed interface Placement {

    record InLane(Lane lane) implements Placement {
        public InLane {
            Objects.requireNonNull(lane, "lane");
        }
    }

    record Free(CardPose pose) implements Placement {
        public Free {
            Objects.requireNonNull(pose, "pose");
        }
    }

    static Placement in(Lane lane) {
        return new InLane(lane);
    }

    static Placement at(CardPose pose) {
        return new Free(pose);
    }
}
