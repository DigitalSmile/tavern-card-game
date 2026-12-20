package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.transport.Frames;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/// A client that speaks the protocol frame by frame, for what a well-behaved client never sends
/// and for the bytes themselves.
public final class RawClient implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final WireCodec codec = Protocol.codec(Tables.DATA.pool());

    public RawClient(InetSocketAddress address) throws IOException {
        socket = new Socket(address.getAddress(), address.getPort());
        socket.setSoTimeout(Tables.SECONDS * 1000);
        socket.setTcpNoDelay(true);
        in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    public void send(ClientMessage message) throws IOException {
        sendText(JsonWriter.compact(codec.write(ClientMessage.class, message)));
    }

    public void sendText(String text) throws IOException {
        Frames.write(out, text.getBytes(StandardCharsets.UTF_8));
    }

    /// Writes `bytes` as they are, frame or not.
    public void sendBytes(byte[] bytes) throws IOException {
        out.write(bytes);
        out.flush();
    }

    /// The next frame's bytes; empty once the host closed the connection.
    public Optional<byte[]> nextFrame() throws IOException {
        try {
            return Frames.read(in, Protocol.SERVER_FRAME_LIMIT);
        } catch (IOException e) {
            if (socket.isClosed()) {
                throw e;
            }
            return Optional.empty();
        }
    }

    /// The next message; empty once the host closed the connection.
    public Optional<ServerMessage> next() throws IOException {
        return nextFrame().map(this::decode);
    }

    public ServerMessage decode(byte[] frame) {
        return codec.read(ServerMessage.class, JsonReader.parse(new String(frame, StandardCharsets.UTF_8)));
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
