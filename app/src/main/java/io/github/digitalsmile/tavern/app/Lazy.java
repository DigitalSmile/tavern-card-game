package io.github.digitalsmile.tavern.app;

import java.util.Objects;
import java.util.function.Supplier;

/// A value made the first time it is asked for, then kept: the game's parts that are looked for or
/// read once (the profile file, the stored settings, the avatars, the boards' pictures, the plates, the
/// Modern decks). Asked for from several threads at once, it is still made once; the threads that did
/// not make it wait for it.
///
/// @param <T> the value's type
final class Lazy<T> implements Supplier<T> {

    private final Supplier<? extends T> make;
    private volatile T value;

    private Lazy(Supplier<? extends T> make) {
        this.make = Objects.requireNonNull(make, "make");
    }

    /// The value `make` makes, made at the first [#get].
    static <T> Lazy<T> of(Supplier<? extends T> make) {
        return new Lazy<>(make);
    }

    /// The value, made now when it was never asked for.
    ///
    /// @throws NullPointerException when the value made is `null`
    @Override
    public T get() {
        var found = value;
        if (found != null) {
            return found;
        }
        synchronized (this) {
            if (value == null) {
                value = Objects.requireNonNull(make.get(), "made");
            }
            return value;
        }
    }

    /// Whether the value was made.
    boolean made() {
        return value != null;
    }
}
