package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.render.model.LogicalPoint;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.render.model.LogicalSize;
import io.github.digitalsmile.tavern.app.board.ScenePoint;
import io.github.digitalsmile.tavern.app.board.ScenePointer;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.hud.TurnCoin;
import io.github.digitalsmile.tavern.app.match.input.Target;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.scene.Gap;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/// The pointer on the match's board: what the widgets over the [BoardScene] leave alone (ADR 0038).
///
/// - **Hover:** the card under the pointer (kept while the pointer is still on it, ADR 0084), the row under
///   it, the coin (ADR 0125) and a graveyard (ADR 0163); the pointer's shape follows them ([BoardCursor],
///   ADR 0135).
/// - **Drag** (ADR 0045): a playable hand card pressed and moved [#DRAG_THRESHOLD] pixels is picked up and
///   floats under the pointer, the row under it opens a gap where it would land, and letting go on a row
///   plays it there; a special plays when let go anywhere on the board; anywhere else it goes back to the
///   hand. The click that ends a drag is ignored.
/// - **Click:** on the coin, the turn's command; on a graveyard, its browser (ADR 0058); else the card or
///   row under it. A unit picked up by a click opens the same gap in the row under the pointer, and a click
///   there plays it into the gap (ADR 0122).
/// - **Right click:** puts a card held either way back in the hand, else shows the card under the pointer
///   whole (ADR 0050).
/// - **A press held on the coin** passes, as Space held does (ADR 0125).
final class BoardPointer implements ScenePointer {

    /// How far a press must move, in pixels, before it is a drag rather than a click.
    static final float DRAG_THRESHOLD = 6;
    /// How far in front of the hand a special must be let go to count as dropped on the board.
    static final float BOARD_EDGE_Z = BoardLayout.HAND_Z - 0.6f;

    private final MatchScreen.ScreenState screen;
    private final BoardScene scene;
    private OptionalInt pressed = OptionalInt.empty();
    private boolean dragging;
    private boolean afterDrag;
    /// The row under the pointer and whether the pointer is on the coin (ADR 0125); whether the
    /// press being held began on the coin.
    private Optional<Lane> rowHovered = Optional.empty();
    private boolean coinHovered;
    private LogicalSize viewport = LogicalSize.of(0, 0);
    private LogicalRect captionBounds = CoinCaption.EMPTY;
    /// Whether a graveyard is under the pointer (ADR 0163).
    private boolean graveyardHovered;
    private boolean coinPressed;
    /// The card hovered when the pointer last left the scene, which SceneInput does at the start of
    /// every move: [#moved] keeps it while the pointer is still on it (ADR 0084).
    private OptionalInt hoveredBeforeMove = OptionalInt.empty();

    /// The pointer of `screen` on `scene`.
    BoardPointer(MatchScreen.ScreenState screen, BoardScene scene) {
        this.screen = Objects.requireNonNull(screen, "screen");
        this.scene = Objects.requireNonNull(scene, "scene");
    }

    private MatchController controller() {
        return screen.controller();
    }

    private boolean busy() {
        return screen.busy();
    }

    private void setState(Runnable change) {
        screen.change(change);
    }

    /// The row under the pointer, if one is.
    Optional<Lane> rowHovered() {
        return rowHovered;
    }

    /// Whether the pointer is on the coin or the turn label beside it.
    boolean coinHovered() {
        return coinHovered;
    }

    /// The turn label's last painted bounds, including its localised text and padding.
    void locateCaption(LogicalSize size, LogicalRect bounds) {
        viewport = size;
        captionBounds = bounds;
    }

    /// Nothing pressed or dragged: a new match begins.
    void reset() {
        pressed = OptionalInt.empty();
        dragging = false;
        scene.drop();
        scene.gap(Optional.empty());
    }

    /// The pointer's shape over the board (ADR 0135): what a press would do where it is.
    BoardCursor cursor() {
        var hovered = scene.hovered();
        boolean marked = hovered.isPresent() && scene.marked().contains(hovered.getAsInt());
        boolean inHand = hovered.isPresent() && scene.cards().stream()
                .anyMatch(card -> card.key() == hovered.getAsInt()
                        && card.placement() instanceof Placement.InLane(var lane) && lane == Lane.PLAYER_HAND);
        return BoardCursor.of(new BoardCursor.Pointer(busy(), dragging || controller().selected().isPresent(),
                coinHovered || graveyardHovered, rowHovered.map(controller().rows()::contains).orElse(false),
                marked && inHand, marked && !inHand));
    }

    @Override
    public void moved(ScenePoint point) {
        // SceneInput clears the hover in the capture phase of every move, before this: the card
        // hovered before that clear is the one the pick keeps (ADR 0084).
        var kept = hoveredBeforeMove.isPresent() ? hoveredBeforeMove : scene.hovered();
        hoveredBeforeMove = OptionalInt.empty();
        var key = scene.pick(point.fx(), point.fy(), point.aspect(), kept)
                .map(card -> OptionalInt.of(card.key()))
                .orElse(OptionalInt.empty());
        if (controller().hover(key)) {
            setState(() -> {
                scene.hover(key);
                screen.showStatus();
            });
        }
        if (!dragging) {
            scene.gap(heldGap(point));
        }
        var surface = scene.surface(point.fx(), point.fy(), point.aspect());
        boolean onCoin = onCoin(point, surface);
        var row = key.isPresent() ? lane(key.getAsInt()) : surface.flatMap(BoardLayout::laneAt);
        if (onCoin != coinHovered || !row.equals(rowHovered)) {
            setState(() -> {
                coinHovered = onCoin;
                rowHovered = row;
            });
        }
        // A graveyard under the pointer, when no card is, lights up as a card would (ADR 0163).
        var pile = key.isPresent() ? Optional.<Pile>empty()
                : surface.flatMap(BoardLayout::pileAt).filter(found -> !found.isDeck());
        if (scene.hoverPile(pile)) {
            setState(() -> graveyardHovered = pile.isPresent());
        }
    }

    /// The row card `key` lies on, if it lies on one.
    private Optional<Lane> lane(int key) {
        return scene.cards().stream().filter(card -> card.key() == key).findFirst()
                .flatMap(card -> card.placement() instanceof Placement.InLane(var lane) && lane.isRow()
                        ? Optional.of(lane) : Optional.empty());
    }

    /// The coin on the table and the label beside it are one turn control.
    private boolean onCoin(ScenePoint point, Optional<Vec3> surface) {
        var local = new LogicalPoint((float) (point.fx() * viewport.width()), (float) (point.fy() * viewport.height()));
        return captionBounds.contains(local) || surface.map(SignArrangement::onCoin).orElse(false);
    }

    private boolean onCoin(ScenePoint point) {
        return onCoin(point, scene.surface(point.fx(), point.fy(), point.aspect()));
    }

    /// Where the unit picked up by a click would land if the row under `point` were clicked: the
    /// gap the row opens for it (ADR 0122); none for a special, off the rows, or when nothing is held.
    private Optional<Gap> heldGap(ScenePoint point) {
        if (busy() || controller().selected().isEmpty() || controller().holdingSpecial()) {
            return Optional.empty();
        }
        return scene.surface(point.fx(), point.fy(), point.aspect())
                .map(this::dropTarget)
                .flatMap(target -> target instanceof Target.OnLane(var lane, int _)
                        ? controller().dropIndex(target).stream().mapToObj(index -> new Gap(lane, index)).findFirst()
                        : Optional.empty());
    }

    /// Puts back the card held, picked up by a click or dragged (a right click or Esc, ADR 0122): it
    /// goes back to the hand and the row closes up. Returns whether one was held.
    boolean putBackHeld() {
        if (!dragging && controller().selected().isEmpty()) {
            return false;
        }
        // The release of the button that dragged it is not a click.
        afterDrag = dragging;
        dragging = false;
        pressed = OptionalInt.empty();
        scene.drop();
        scene.gap(Optional.empty());
        setState(() -> {
            controller().putBack();
            screen.showStatus();
            screen.settle();
        });
        return true;
    }

    @Override
    public void left() {
        if (scene.hovered().isPresent()) {
            hoveredBeforeMove = scene.hovered();
        }
        if (scene.hoverPile(Optional.empty())) {
            setState(() -> graveyardHovered = false);
        }
        if (controller().hover(OptionalInt.empty())) {
            setState(() -> {
                scene.hover(OptionalInt.empty());
                screen.showStatus();
            });
        }
    }

    @Override
    public void pressed(PointerEvent.Button button, ScenePoint point) {
        afterDrag = false;
        pressed = OptionalInt.empty();
        if (button != PointerEvent.Button.PRIMARY || busy()) {
            return;
        }
        // A press held on the coin passes, as Space held does (ADR 0125).
        if (onCoin(point)) {
            coinPressed = true;
            screen.keyboard().holdPass();
            return;
        }
        scene.pick(point.fx(), point.fy(), point.aspect())
                .filter(card -> card.placement().equals(Placement.in(Lane.PLAYER_HAND)))
                .ifPresent(card -> pressed = OptionalInt.of(card.key()));
    }

    @Override
    public void dragged(ScenePoint point, float dx, float dy) {
        if (pressed.isEmpty() || busy()) {
            return;
        }
        int key = pressed.getAsInt();
        if (!dragging) {
            if (Math.hypot(dx, dy) < DRAG_THRESHOLD) {
                return;
            }
            if (!controller().pickUp(key)) {
                pressed = OptionalInt.empty();
                return;
            }
            dragging = true;
            setState(() -> {
                scene.marked(Set.of());
                scene.markedPiles(Set.of());
                screen.showStatus();
            });
        }
        var surface = scene.surface(point.fx(), point.fy(), point.aspect());
        if (surface.isEmpty()) {
            return;
        }
        scene.drag(key, surface.get());
        var target = dropTarget(surface.get());
        var index = controller().dropIndex(target);
        scene.gap(target instanceof Target.OnLane(var lane, int _) && index.isPresent()
                ? Optional.of(new Gap(lane, index.getAsInt())) : Optional.empty());
    }

    @Override
    public void released(PointerEvent.Button button, ScenePoint point) {
        // Goldberry makes clicks of the primary button alone: a right click is its release. A card
        // held is put back (ADR 0122); else the card under the pointer is shown whole.
        if (button == PointerEvent.Button.SECONDARY && putBackHeld()) {
            return;
        }
        if (coinPressed) {
            coinPressed = false;
            screen.keyboard().letGoOfPass();
        }
        if (button == PointerEvent.Button.SECONDARY && !dragging) {
            var card = scene.pick(point.fx(), point.fy(), point.aspect());
            if (card.isPresent() && controller().inspect(card.get().key())) {
                setState(screen::portray);
            }
            return;
        }
        if (!dragging) {
            pressed = OptionalInt.empty();
            return;
        }
        dragging = false;
        afterDrag = true;
        pressed = OptionalInt.empty();
        var surface = scene.surface(point.fx(), point.fy(), point.aspect());
        scene.drop();
        scene.gap(Optional.empty());
        screen.stopBrowsing();
        setState(() -> {
            var target = surface.map(this::dropTarget).orElse(new Target.Elsewhere());
            boolean onBoard = surface.isPresent() && surface.get().z() < BOARD_EDGE_Z;
            if (target instanceof Target.OnLane || (controller().holdingSpecial() && onBoard)) {
                controller().click(target);
                screen.advance();
            } else {
                controller().putBack();
                screen.settle();
            }
        });
    }

    /// Where a card let go over `surface` goes: the row under it at the slot under it, else
    /// nowhere in particular.
    private Target dropTarget(Vec3 surface) {
        var lane = BoardLayout.laneAt(surface);
        if (lane.isEmpty()) {
            return new Target.Elsewhere();
        }
        int count = (int) scene.cards().stream()
                .filter(card -> card.placement() instanceof Placement.InLane(var in) && in == lane.get()
                        && !scene.dragged().equals(OptionalInt.of(card.key())))
                .count();
        return new Target.OnLane(lane.get(), BoardLayout.insertionIndex(lane.get(), surface.x(), count));
    }

    @Override
    public void clicked(PointerEvent.Button button, ScenePoint point) {
        if (afterDrag) {
            afterDrag = false;
            return;
        }
        if (busy()) {
            return;
        }
        if (button == PointerEvent.Button.PRIMARY && onCoin(point)) {
            screen.submitCommand(TurnCoin::clicks);
            return;
        }
        var graveyard = button == PointerEvent.Button.PRIMARY ? graveyardAt(point) : Optional.<TableSide>empty();
        if (graveyard.isPresent()) {
            setState(() -> screen.browse(graveyard.get()));
            return;
        }
        var target = button == PointerEvent.Button.PRIMARY ? target(point) : new Target.Elsewhere();
        // A unit held over a row goes where its gap is open, between the cards, rather than into
        // the slot of the card the pointer happens to be over (ADR 0122).
        var gap = heldGap(point);
        if (gap.isPresent()) {
            target = new Target.OnLane(gap.get().lane(), gap.get().index());
        }
        scene.gap(Optional.empty());
        var clickedOn = target;
        setState(() -> {
            controller().click(clickedOn);
            screen.advance();
            screen.portray();
        });
    }

    /// What the pointer at `point` is over: a card, the free surface of a row, or neither.
    Target target(ScenePoint point) {
        var card = scene.pick(point.fx(), point.fy(), point.aspect());
        if (card.isPresent()) {
            return new Target.OnCard(card.get().key());
        }
        var surface = scene.surface(point.fx(), point.fy(), point.aspect());
        if (surface.isPresent()) {
            var lane = BoardLayout.laneAt(surface.get());
            if (lane.isPresent()) {
                return new Target.OnLane(lane.get(), BoardLayout.insertionIndex(lane.get(), surface.get().x(),
                        count(lane.get())));
            }
        }
        return new Target.Elsewhere();
    }

    /// The seat whose graveyard lies under `point`, when no card does (ADR 0058).
    Optional<TableSide> graveyardAt(ScenePoint point) {
        if (scene.pick(point.fx(), point.fy(), point.aspect()).isPresent()) {
            return Optional.empty();
        }
        return scene.surface(point.fx(), point.fy(), point.aspect()).flatMap(BoardLayout::pileAt)
                .filter(pile -> !pile.isDeck())
                .map(pile -> pile.isPlayers() ? TableSide.PLAYER : TableSide.OPPONENT);
    }

    private int count(Lane lane) {
        return (int) scene.cards().stream()
                .filter(card -> card.placement() instanceof Placement.InLane(var in) && in == lane)
                .count();
    }
}
