package io.github.digitalsmile.tavern.net.transport;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.json.codec.WireException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/// One peer over a socket (ADR 0197): messages of type `O` go out as frames of compact JSON, messages
/// of type `I` come in. Reading and writing each run on a virtual thread of their own, so a slow peer
/// never holds up whoever sends to it: [#send] only queues.
///
/// The [Listener] hears every message in order on the reading thread, then once that the connection
/// closed and why: the peer left, a frame or a message it refused, or [#close()].
///
/// @param <I> what comes in
/// @param <O> what goes out
public final class Connection<I, O> implements AutoCloseable {

    private final Socket socket;
    private final WireCodec codec;
    private final Class<I> in;
    private final Class<O> out;
    private final int limit;
    private final BlockingQueue<Outgoing> queue = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean started = new AtomicBoolean();
    private volatile Listener<I> listener;

    /// @param limit the longest frame this side reads
    public Connection(Socket socket, WireCodec codec, Class<I> in, Class<O> out, int limit) throws IOException {
        this.socket = Objects.requireNonNull(socket, "socket");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.in = Objects.requireNonNull(in, "in");
        this.out = Objects.requireNonNull(out, "out");
        this.limit = limit;
        socket.setTcpNoDelay(true);
    }

    /// Starts reading into `listener` and writing what is queued.
    public void start(Listener<I> listener) {
        if (!started.compareAndSet(false, true)) {
            throw new IllegalStateException("started twice");
        }
        this.listener = Objects.requireNonNull(listener, "listener");
        var name = "net " + socket.getRemoteSocketAddress();
        Thread.ofVirtual().name(name + " in").start(this::readLoop);
        Thread.ofVirtual().name(name + " out").start(this::writeLoop);
    }

    /// Queues `message`; nothing once closed.
    public void send(O message) {
        Objects.requireNonNull(message, "message");
        if (!closed.get()) {
            queue.add(new Outgoing.Message(encode(message)));
        }
    }

    /// Queues `message` and closes the connection once it is written: a refusal, a farewell.
    public void sendAndClose(O message) {
        send(message);
        closeWhenSent();
    }

    /// Closes the connection once everything queued so far is written.
    public void closeWhenSent() {
        if (!closed.get()) {
            queue.add(new Outgoing.End());
        }
    }

    /// Closes at once; what is still queued is dropped.
    @Override
    public void close() {
        finish(Optional.empty());
    }

    public boolean closed() {
        return closed.get();
    }

    private byte[] encode(O message) {
        return JsonWriter.compact(codec.write(out, message)).getBytes(StandardCharsets.UTF_8);
    }

    private void readLoop() {
        try {
            var stream = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            while (!closed.get()) {
                var frame = Frames.read(stream, limit);
                if (frame.isEmpty()) {
                    finish(Optional.empty());
                    return;
                }
                I message;
                try {
                    message = codec.read(in, JsonReader.parse(new String(frame.get(), StandardCharsets.UTF_8)));
                } catch (JsonException | WireException e) {
                    finish(Optional.of(e));
                    return;
                }
                listener.received(message);
            }
        } catch (IOException e) {
            finish(closed.get() ? Optional.empty() : Optional.of(e));
        } catch (RuntimeException e) {
            finish(Optional.of(e));
        }
    }

    private void writeLoop() {
        try {
            var stream = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            while (true) {
                switch (queue.take()) {
                    case Outgoing.Message(var payload) -> Frames.write(stream, payload);
                    case Outgoing.End _ -> {
                        finish(Optional.empty());
                        return;
                    }
                }
            }
        } catch (IOException e) {
            finish(closed.get() ? Optional.empty() : Optional.of(e));
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void finish(Optional<Throwable> why) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        queue.clear();
        queue.add(new Outgoing.End());
        try {
            socket.close();
        } catch (IOException _) {
            // closing anyway
        }
        var heard = listener;
        if (heard != null) {
            heard.closed(why);
        }
    }

    /// Hears a connection.
    public interface Listener<I> {

        /// The next message, on the reading thread.
        void received(I message);

        /// The connection closed: `why` is empty for a peer that left or a [#close()].
        void closed(Optional<Throwable> why);
    }

    private sealed interface Outgoing {

        record Message(byte[] payload) implements Outgoing {
        }

        record End() implements Outgoing {
        }
    }
}
