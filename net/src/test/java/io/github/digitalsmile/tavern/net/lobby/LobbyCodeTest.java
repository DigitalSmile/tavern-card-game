package io.github.digitalsmile.tavern.net.lobby;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LobbyCodeTest {

    @Test
    void aCodeNamesItsAddress() throws Exception {
        for (var text : new String[]{"192.168.1.20", "10.0.0.1", "255.255.255.255", "0.0.0.0", "127.0.0.1"}) {
            for (int port : new int[]{0, 1, 7531, 65535}) {
                var address = new InetSocketAddress(InetAddress.getByName(text), port);
                var code = LobbyCode.of(address).orElseThrow();
                assertTrue(code.matches("[0-9A-Z]{5}-[0-9A-Z]{5}"), code);
                assertEquals(address, LobbyCode.parse(code));
            }
        }
    }

    @Test
    void aCodeIsReadAsCrockfordWritesIt() throws Exception {
        var address = new InetSocketAddress(InetAddress.getByName("192.168.1.20"), 7531);
        var code = LobbyCode.of(address).orElseThrow();
        assertEquals(address, LobbyCode.parse(" " + code.toLowerCase().replace("-", " ") + " "));
        assertEquals(address, LobbyCode.parse(code.replace('0', 'O').replace('1', 'I')));
    }

    @Test
    void notACode() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> LobbyCode.parse("ABCDE"));
        assertThrows(IllegalArgumentException.class, () -> LobbyCode.parse("ABCDE-UUUUU"));
        assertTrue(LobbyCode.of(new InetSocketAddress(InetAddress.getByName("::1"), 7531)).isEmpty(),
                "an IPv6 host shares its address");
    }
}
