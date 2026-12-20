package io.github.digitalsmile.tavern.render.gpu;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

/// What a [GpuOwner] keeps, for any kind of resource `R`: the resources in the order they were owned,
/// closed in the reverse of that order by [#close], each at most once, the ones already closed
/// skipped. A resource let go early ([#release]) is closed then and leaves the list.
///
/// @param <R> the kind of resource
final class Ownership<R> {

    private final List<R> owned = new ArrayList<>();
    private final Predicate<? super R> closed;
    private final Consumer<? super R> closer;

    /// @param closed whether a resource is closed already
    /// @param closer closes a resource
    Ownership(Predicate<? super R> closed, Consumer<? super R> closer) {
        this.closed = Objects.requireNonNull(closed, "closed");
        this.closer = Objects.requireNonNull(closer, "closer");
    }

    /// Owns `resource`, after everything owned so far, and returns it.
    <T extends R> T own(T resource) {
        owned.add(Objects.requireNonNull(resource, "resource"));
        return resource;
    }

    /// Closes `resource` now and forgets it; nothing for `null`.
    void release(R resource) {
        if (resource == null) {
            return;
        }
        for (int i = 0; i < owned.size(); i++) {
            if (owned.get(i) == resource) {
                owned.remove(i);
                break;
            }
        }
        closeOne(resource);
    }

    /// Closes every resource it owns, the last owned first, and forgets them, so it may own again.
    void close() {
        for (var resource : owned.reversed()) {
            closeOne(resource);
        }
        owned.clear();
    }

    private void closeOne(R resource) {
        if (!closed.test(resource)) {
            closer.accept(resource);
        }
    }
}
