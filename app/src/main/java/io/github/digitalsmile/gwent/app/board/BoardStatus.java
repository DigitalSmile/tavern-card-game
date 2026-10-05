package io.github.digitalsmile.gwent.app.board;

import java.util.Objects;

/// What the overlay shows, as text: rebuilt whenever the pointer or a button changes it.
///
/// @param hovered      the card under the pointer, or a dash
/// @param selected     the selected card, or a dash
/// @param lastClick    what the last click that reached the scene hit
/// @param passes       how often Pass was pressed: the clicks the overlay kept from the scene
/// @param turnsEnded   how often End turn was pressed
public record BoardStatus(String hovered, String selected, String lastClick, int passes, int turnsEnded) {

    public static final String NONE = "—";

    public static final BoardStatus INITIAL = new BoardStatus(NONE, NONE, NONE, 0, 0);

    public BoardStatus {
        Objects.requireNonNull(hovered, "hovered");
        Objects.requireNonNull(selected, "selected");
        Objects.requireNonNull(lastClick, "lastClick");
    }

    public BoardStatus withHovered(String value) {
        return new BoardStatus(value, selected, lastClick, passes, turnsEnded);
    }

    public BoardStatus withSelected(String value) {
        return new BoardStatus(hovered, value, lastClick, passes, turnsEnded);
    }

    public BoardStatus withLastClick(String value) {
        return new BoardStatus(hovered, selected, value, passes, turnsEnded);
    }

    public BoardStatus passed() {
        return new BoardStatus(hovered, selected, lastClick, passes + 1, turnsEnded);
    }

    public BoardStatus turnEnded() {
        return new BoardStatus(hovered, selected, lastClick, passes, turnsEnded + 1);
    }
}
