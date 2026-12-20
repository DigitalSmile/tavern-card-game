package io.github.digitalsmile.tavern.app.keys;

import dev.goldberry.input.key.Key;
import dev.goldberry.input.key.Mod;
import dev.goldberry.input.key.Shortcut;

import java.util.Objects;

/// What a key asks for (ADR 0087), whichever screen answers it. F11, the window's fullscreen, is
/// the application's and not here (ADR 0081); Space, held to pass, is the match's scene input's, which
/// hears it go up as well as down (ADR 0091).
public enum Control {

    /// Esc: closes the topmost panel or goes back a page; in a match with nothing open, the menu.
    BACK(Shortcut.of(Key.ESCAPE)),
    /// Enter: the turn's or the picker's affirmative command (Done, End turn).
    CONFIRM(Shortcut.of(Key.ENTER)),
    /// L: the leader ability.
    LEADER(Shortcut.of(Key.L)),
    /// H: hides the card picker to look at the board, and brings it back.
    HIDE_PICKER(Shortcut.of(Key.H)),
    /// G: the player's graveyard, open or closed.
    YOUR_GRAVEYARD(Shortcut.of(Key.G)),
    /// Shift+G: the opponent's graveyard, open or closed.
    ENEMY_GRAVEYARD(Mod.SHIFT.and(Key.G));

    private final Shortcut shortcut;

    Control(Shortcut shortcut) {
        this.shortcut = Objects.requireNonNull(shortcut, "shortcut");
    }

    /// The key, as the window binds it.
    public Shortcut shortcut() {
        return shortcut;
    }
}
