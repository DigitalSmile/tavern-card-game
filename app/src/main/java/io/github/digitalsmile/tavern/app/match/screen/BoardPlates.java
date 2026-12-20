package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.theme.kit.KitPlate;
import io.github.digitalsmile.tavern.app.theme.kit.UiKit;

import java.util.Objects;
import java.util.Optional;

/// The kit's plates for what is painted over the board (ADR 0164, GB-032): the hovered card's name on the
/// kit's name plate, its ability in the plain small panel the inspect view's card text sits in, and the
/// coin's caption on the small plaque. Without the art set each is the rounded plate drawn from colours
/// (ADR 0053, ADR 0124, ADR 0125), as the stylesheet keeps `tavern.css`'s look.
///
/// @param name    the hovered card's name plate
/// @param ability its ability's box
/// @param caption the coin's caption
public record BoardPlates(Optional<KitPlate> name, Optional<KitPlate> ability, Optional<KitPlate> caption) {

    /// Every plate drawn from colours.
    public static final BoardPlates NONE = new BoardPlates(Optional.empty(), Optional.empty(), Optional.empty());

    /// The kit's sprites the plates wear.
    static final String NAME = "name-plate";
    static final String ABILITY = "panel-plain-small";
    static final String CAPTION = "plaque-small";
    /// How wide a box's frame is drawn, over the padding round its text: inside the padding, so the
    /// text never touches the gilt.
    static final double FRAME = 0.8;

    public BoardPlates {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(caption, "caption");
    }

    /// The plates of `kit`.
    ///
    /// @throws IllegalArgumentException when the kit lacks one of the sprites or has it drawn whole
    public static BoardPlates of(UiKit kit) {
        return new BoardPlates(Optional.of(KitPlate.of(kit.sprite(NAME))), Optional.of(KitPlate.of(kit.sprite(ABILITY))),
                Optional.of(KitPlate.of(kit.sprite(CAPTION))));
    }

    /// The kit's plates when there is a kit, else none.
    public static BoardPlates of(Optional<UiKit> kit) {
        return kit.map(BoardPlates::of).orElse(NONE);
    }

    /// The factor that draws `plate` as tall as `height`: the name plate is a band whose pointed ends
    /// keep their shape only at the sprite's own proportions.
    static double fitted(KitPlate plate, double height) {
        return height * plate.sprite().scale() / plate.sprite().height();
    }

    /// The factor that draws `plate`'s widest side [#FRAME] times `pad` wide.
    static double framing(KitPlate plate, double pad) {
        var insets = plate.sprite().slice().orElseThrow();
        double widest = Math.max(Math.max(insets.left(), insets.right()), Math.max(insets.top(), insets.bottom()));
        return FRAME * pad * plate.sprite().scale() / widest;
    }
}
