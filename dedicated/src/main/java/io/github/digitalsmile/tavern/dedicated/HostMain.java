package io.github.digitalsmile.tavern.dedicated;

import java.util.List;
import java.util.concurrent.CountDownLatch;

/// `tavern-host`'s entry point (ADR 0201): `tavern-host [--port=7530] [--key=KEY] …` ([HostOptions]). It
/// runs until the process is stopped.
public final class HostMain {

    private HostMain() {
    }

    public static void main(String[] args) throws Exception {
        var argv = List.of(args);
        if (argv.contains("--help")) {
            System.out.println(HostOptions.USAGE);
            return;
        }
        HostOptions options;
        try {
            options = HostOptions.parse(argv);
        } catch (IllegalArgumentException e) {
            System.err.println("tavern-host: " + e.getMessage());
            System.err.println(HostOptions.USAGE);
            System.exit(2);
            return;
        }
        var host = DedicatedHost.start(options, System.out);
        var stopped = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            host.close();
            stopped.countDown();
        }, "tavern-host stop"));
        stopped.await();
    }
}
