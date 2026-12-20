package io.github.digitalsmile.tavern.net.lobby;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Optional;

/// A lobby's code (game-flow 7.5: "The host shares a code or an address", ADR 0199): an IPv4 address
/// and a port written in ten letters and digits of Crockford's base 32, in two groups, `XXXXX-XXXXX`.
/// It carries nothing but the address, so it is no secret: the host's identity and the Seats are not
/// in it. An IPv6 host shares its address instead.
public final class LobbyCode {

    private static final String ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    private static final int LENGTH = 10;

    private LobbyCode() {
    }

    /// The code of `address`, or empty for an IPv6 one.
    public static Optional<String> of(InetSocketAddress address) {
        if (!(address.getAddress() instanceof Inet4Address ipv4)) {
            return Optional.empty();
        }
        long bits = 0;
        for (byte part : ipv4.getAddress()) {
            bits = bits << 8 | (part & 0xff);
        }
        bits = bits << 16 | address.getPort();
        var text = new StringBuilder();
        for (int i = LENGTH - 1; i >= 0; i--) {
            text.append(ALPHABET.charAt((int) (bits >>> (5 * i) & 31)));
        }
        text.insert(LENGTH / 2, '-');
        return Optional.of(text.toString());
    }

    /// The address a code names. Read as Crockford reads: in either case, with `O` for 0, `I` and `L`
    /// for 1, dashes and spaces anywhere.
    ///
    /// @throws IllegalArgumentException when it is not a code
    public static InetSocketAddress parse(String code) {
        var clean = code.strip().toUpperCase(Locale.ROOT).replace("-", "").replace(" ", "")
                .replace('O', '0').replace('I', '1').replace('L', '1');
        if (clean.length() != LENGTH) {
            throw new IllegalArgumentException("not a lobby code: " + code);
        }
        long bits = 0;
        for (int i = 0; i < LENGTH; i++) {
            int digit = ALPHABET.indexOf(clean.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("not a lobby code: " + code);
            }
            bits = bits << 5 | digit;
        }
        int port = (int) (bits & 0xffff);
        var bytes = new byte[4];
        for (int i = 0; i < 4; i++) {
            bytes[i] = (byte) (bits >>> (16 + 8 * (3 - i)));
        }
        try {
            return new InetSocketAddress(InetAddress.getByAddress(bytes), port);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("not a lobby code: " + code, e);
        }
    }
}
