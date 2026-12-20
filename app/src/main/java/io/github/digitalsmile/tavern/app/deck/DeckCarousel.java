package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.panel.carousel.Carousel;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.art.ArtCrop;
import io.github.digitalsmile.tavern.app.art.ArtPanel;
import io.github.digitalsmile.tavern.app.art.MenuArt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntConsumer;

/// The decks of a faction one at a time (ADR 0189): the toolkit's [Carousel], each deck a banner over the art
/// of its cover card with its name, its leader ability and its strength, the arrows and the dots under it. It
/// takes the place of a row of buttons, one per deck: only the deck shown is built, under its slide's id.
public final class DeckCarousel {

    /// The class every deck carousel wears, and its slides'.
    public static final String CLASS = "deck-carousel";
    public static final String SLIDE = "deck-slide";

    private DeckCarousel() {
    }

    /// A deck on a slide.
    ///
    /// @param id     the slide's id
    /// @param name   the deck's name
    /// @param cover  the card whose art the banner shows ([MenuArt#cover])
    /// @param leaderName the leader ability's name
    /// @param badge  a number in the banner's corner: the deck's strength
    /// @param note   a line under the name: where the deck comes from
    public record Slide(String id, String name, int cover, String leaderName, Optional<String> badge,
                        Optional<String> note) {

        public Slide {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(leaderName, "leaderName");
            Objects.requireNonNull(badge, "badge");
            Objects.requireNonNull(note, "note");
        }
    }

    /// The carousel `id` of `slides`, `index` shown; the arrows and the dots hand `show` the slide asked for.
    public static Carousel of(String id, List<Slide> slides, int index, IntConsumer show, MenuArt art) {
        Objects.requireNonNull(show, "show");
        var built = new ArrayList<Widget>(slides.size());
        for (var slide : slides) {
            built.add(slide(slide, art));
        }
        return new Carousel(Math.clamp(index, 0, Math.max(0, slides.size() - 1)), show, true, null, built,
                Attributes.NONE.id(id).classes(CLASS));
    }

    /// One deck's banner.
    static Widget slide(Slide slide, MenuArt art) {
        var lines = new ArrayList<Widget>();
        slide.badge().ifPresent(badge -> lines.add(new Row(List.of(new Text(badge,
                Attributes.NONE.id(slide.id() + "-badge").classes("deck-slide-badge"))),
                Attributes.NONE.classes("deck-slide-top"))));
        lines.add(new Text(slide.name(), Attributes.NONE.id(slide.id() + "-name").classes("deck-slide-name")));
        lines.add(new Text(slide.leaderName(), Attributes.NONE.classes("deck-slide-leader")));
        slide.note().ifPresent(note -> lines.add(new Text(note, Attributes.NONE.classes("deck-slide-note"))));
        return ArtPanel.of(art.art(slide.cover(), ArtCrop.BANNER), slide.name(), lines,
                Attributes.NONE.id(slide.id()).classes(SLIDE));
    }
}
