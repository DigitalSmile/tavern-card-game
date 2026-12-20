package io.github.digitalsmile.tavern.net.client;

import java.io.Serial;

/// The host did not take the client in: another protocol, other cards, no free Seat.
public final class RefusedException extends Exception {

    @Serial
    private static final long serialVersionUID = 1L;

    public RefusedException(String reason) {
        super(reason);
    }
}
