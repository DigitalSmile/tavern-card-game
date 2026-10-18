package io.github.digitalsmile.gwent.net.server;

import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.Identity;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.transport.Transport;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The address, transport and card fingerprint the three servers' builders share.
class EndpointTest {

    private static final InetSocketAddress BOUND = new InetSocketAddress(InetAddress.getLoopbackAddress(), 4321);

    @Test
    void itStartsOnTheLoopbackOverPlainTcpWithoutCards() {
        var endpoint = Endpoint.LOOPBACK;

        assertSame(Transport.PLAIN, endpoint.transport());
        assertTrue(endpoint.address().getAddress().isLoopbackAddress());
        assertEquals(0, endpoint.address().getPort(), "a free port");
        assertEquals(Optional.empty(), endpoint.shared());
        var none = assertThrows(IllegalStateException.class, endpoint::fingerprint);
        assertEquals("no card fingerprint", none.getMessage());
    }

    @Test
    void eachWitherSetsItsPartOnly() {
        var other = new InetSocketAddress(InetAddress.getLoopbackAddress(), 7000);
        var endpoint = Endpoint.LOOPBACK.withCards("abc").withAddress(other);

        assertEquals("abc", endpoint.fingerprint());
        assertEquals(other, endpoint.address());
        assertSame(Transport.PLAIN, endpoint.transport());
        assertEquals(Optional.empty(), endpoint.shared());
    }

    @Test
    void othersAreToldTheSharedHostOnTheBoundPort() throws Exception {
        var lan = InetAddress.getByName("192.168.1.20");

        assertEquals(BOUND, Endpoint.LOOPBACK.told(BOUND), "the bound address unless shared");
        assertEquals(new InetSocketAddress(lan, 4321), Endpoint.LOOPBACK.withShared(lan).told(BOUND));
    }

    @Test
    void aClientOfAnotherProtocolOrOtherCardsIsRefused() {
        var endpoint = Endpoint.LOOPBACK.withCards("abc");
        var ann = Identity.create("Ann");

        assertEquals(Optional.empty(), endpoint.refusal(new Hello(Protocol.VERSION, ann, "abc", false)));
        assertEquals(Optional.of("other cards than the host's"),
                endpoint.refusal(new Hello(Protocol.VERSION, ann, "xyz", false)));
        assertTrue(endpoint.refusal(new Hello(Protocol.VERSION + 1, ann, "abc", false)).orElseThrow()
                .startsWith("protocol "));
        // protocol 7 (ADR 0229): a client of protocol 6 reads Series and Cups otherwise
        assertEquals(7, Protocol.VERSION);
        assertEquals(Optional.of("protocol 6, the host speaks 7"),
                endpoint.refusal(new Hello(6, ann, "abc", false)));
    }
}
