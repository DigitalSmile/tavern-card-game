package io.github.digitalsmile.tavern.app.keys;

import dev.goldberry.Host;
import dev.goldberry.input.key.Repeat;
import dev.goldberry.input.key.Shortcut;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/// The window's [Control] keys and the screens that answer them (ADR 0087), newest first.
///
/// A window holds one binding per key, the last one made winning. The main menu and the match it
/// opens both answer Esc, so each cannot bind it on its own: the match's binding would replace the
/// menu's, and taking it back when the match ends would leave the menu with none. Instead every
/// key is bound once, here, and each screen pushes its handler while it is mounted. A key goes to
/// the newest handler first, down to the first that does something with it.
///
/// Used on the UI thread only, as every widget state is.
public final class KeyBindings {

    private static final Map<Host, KeyBindings> BY_HOST = new WeakHashMap<>();

    private final BiConsumer<Shortcut, Runnable> bind;
    private final List<KeyHandler> handlers = new ArrayList<>();
    private boolean bound;

    /// @param bind binds a key of the window to an action
    KeyBindings(BiConsumer<Shortcut, Runnable> bind) {
        this.bind = Objects.requireNonNull(bind, "bind");
    }

    /// The bindings of `host`'s window, the same for every screen in it.
    public static KeyBindings of(Host host) {
        Objects.requireNonNull(host, "host");
        return BY_HOST.computeIfAbsent(host, KeyBindings::on);
    }

    /// New bindings on `host`'s window, owning the keys they bind. They hold the host weakly: they are
    /// its value in a weak map, which a strong reference back would keep forever. Every key is a
    /// command or a toggle, so a key held down fires once: its auto-repeats are ignored (GB-022
    /// fixed, ADR 0108).
    private static KeyBindings on(Host host) {
        var owner = new Object();
        var window = new WeakReference<>(host);
        return new KeyBindings((shortcut, action) -> {
            var found = window.get();
            if (found != null) {
                found.shortcut(shortcut, action, owner, Repeat.IGNORE);
            }
        });
    }

    /// Answers the keys with `handler`, before the handlers pushed earlier, until the returned
    /// binding is closed.
    public Binding push(KeyHandler handler) {
        Objects.requireNonNull(handler, "handler");
        if (!bound) {
            bound = true;
            for (var control : Control.values()) {
                bind.accept(control.shortcut(), () -> press(control));
            }
        }
        handlers.add(handler);
        return () -> handlers.remove(handler);
    }

    /// Hands `control` to the handlers, newest first; returns whether one did something with it.
    public boolean press(Control control) {
        Objects.requireNonNull(control, "control");
        for (var handler : List.copyOf(handlers).reversed()) {
            if (handler.handle(control)) {
                return true;
            }
        }
        return false;
    }

    /// A pushed handler; closing it stops it answering.
    @FunctionalInterface
    public interface Binding extends AutoCloseable {

        @Override
        void close();
    }
}
