package io.github.digitalsmile.tavern.tools.grabber;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/// A local stand-in for cards.example with the same URL scheme and page markup (synthetic content).
///
/// Pages link audio with absolute `https://cards.example/…` URLs, like the real site, so tests also
/// cover re-basing onto the configured base URL.
public final class FakeTavernSite implements AutoCloseable {

    public static final String CANONICAL_URL = "https://cards.example";
    public static final String ART_ROOT = "/image/cards/assets/card/art";

    /// Voice lines per card id; 1002 shares a line with 1001, like character variants do.
    public static final Map<Integer, List<String>> VOICE_LINES = Map.of(
            1001, List.of("HERO_A_0001", "HERO_A_0002"),
            1002, List.of("HERO_A_0002"));

    private static final Pattern PAGE = Pattern.compile("^/(\\w+)/card/(\\d+)$");
    private static final Pattern ART = Pattern.compile("^" + ART_ROOT + "/(low|medium|high|max)/(\\d+)\\.(jpg|png)$");
    private static final Pattern PREMIUM = Pattern.compile("^/video/card/premium/(\\d+)\\.(mp4|webm)$");
    /// Every card back except Syndicate's exists, so tests also see a missing one.
    private static final Pattern CARD_BACK = Pattern.compile("^/image/assets/cardback/default-(?!syndicate)[a-z_]+\\.png$");
    private static final Pattern AUDIO = Pattern.compile("^/audio/card/current/(\\w+)/(\\w+)\\.mp3$");

    public static final String CSS = """
            /* frame set */
            .card_asset-border.gold { background-image: url(../img/assets/high/other/border_gold.png); }
            .card_asset-banner.ng { background: url('/img/assets/high/banner/default_nilfgaard.png') no-repeat; }
            .card_asset-rarity { background-image: url("https://cards.example/img/assets/high/other/rarity_epic.png?v=2"); }
            .gone { background: url(../img/assets/high/other/does_not_exist.png); }
            .inline { background: url("data:image/svg+xml;charset=utf8,%3Csvg%3E"); }
            .foreign { background: url(https://fonts.example.com/font.woff2); }
            @font-face { src: url('font/gnum.ttf'); }
            .card_asset-border.gold.max { background-image: url(../img/assets/max/other/border_gold.png); }
            .card_asset-border.gold.low { background-image: url(../img/assets/low/other/border_gold.png); }
            .card_asset-banner.ng.max { background: url('/img/assets/max/banner/default_nilfgaard.png'); }
            /* .commented { background: url(../img/assets/high/other/commented.png); } */
            """;

    private final HttpServer server;
    private final Map<String, AtomicInteger> requests = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> failuresBeforeSuccess = new ConcurrentHashMap<>();

    public FakeTavernSite() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    public URI base() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    /// Answers 503 to the first `count` requests of `path`.
    public void failFirst(String path, int count) {
        failuresBeforeSuccess.put(path, new AtomicInteger(count));
    }

    public int requests(String path) {
        var counter = requests.get(path);
        return counter == null ? 0 : counter.get();
    }

    public int totalRequests() {
        return requests.values().stream().mapToInt(AtomicInteger::get).sum();
    }

    /// Body served for an asset path, so tests can compare file contents.
    public static byte[] assetBody(String path) {
        return ("asset:" + path).getBytes(StandardCharsets.UTF_8);
    }

    public static String page(int cardId, String locale) {
        var lines = new StringBuilder();
        var n = 0;
        for (var line : VOICE_LINES.getOrDefault(cardId, List.of())) {
            n++;
            lines.append("""
                        <li>
                            <a class="card-audio-download" download="Hero - Line.mp3" href="https://cards.example/audio/card/current/%1$s/%2$s.mp3"><i class="material-icons">cloud_download</i></a>
                            <audio preload="none" id="play_%1$s_%3$d" src="https://cards.example/audio/card/current/%1$s/%2$s.mp3"></audio>
                            <a class="audio-play pointer"  onclick="document.getElementById('play_%1$s_%3$d').play()">&#8227; %1$s caption %3$d &amp; more…</a>
                        </li>
                    """.formatted(locale, line, n));
        }
        return """
                <!DOCTYPE html><html><head>
                <meta property="og:site_name" content="Nilfgaard - Game version 14.9.0 - cards.example"/>
                <link rel="stylesheet" type="text/css" href="/ss/site.css">
                <link rel="icon" href="/favicon.ico">
                </head><body>
                <div class="card-wrap card-data" data-res="medium" data-id="%1$d" data-artid="501j" data-power="7" data-armor="0" data-provision="9" data-faction="nilfgaard" data-set="baseset" data-color="gold" data-type="unit" data-rarity="legendary" >
                    <div class="card-name">%2$s Card %1$d</div>
                    <div class="card-category">Soldier, Officer</div>
                    <div class="card-body-ability"><span class="keyword deploy">Deploy</span>: Damage a unit by 3.<br />
                Then boost self by 1.<br />
                                    </div>
                    <div class="card-body-keyword"><span class="keyword">Deploy:</span> Trigger this ability when played.                    </div>
                    <div class="card-audio" onclick="showId('cardAudio')">Audio</div>
                    <div id="cardAudio" style="display:none"><ul>
                %3$s
                    </ul></div>
                    <div class="card-body-flavor">%2$s flavor.                    </div>
                </div>
                <a class="dropdown-toggle" href="#">Game version 14.9.0</a>
                </body></html>
                """.formatted(cardId, locale.toUpperCase(Locale.ROOT), lines);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var path = exchange.getRequestURI().getPath();
            requests.computeIfAbsent(path, _ -> new AtomicInteger()).incrementAndGet();
            var failures = failuresBeforeSuccess.get(path);
            if (failures != null && failures.getAndDecrement() > 0) {
                exchange.getResponseHeaders().add("Retry-After", "0");
                send(exchange, 503, "busy".getBytes(StandardCharsets.UTF_8));
                return;
            }
            var pageMatch = PAGE.matcher(path);
            if (pageMatch.matches()) {
                var id = Integer.parseInt(pageMatch.group(2));
                if (id >= 1001 && id <= 1006) {
                    send(exchange, 200, page(id, pageMatch.group(1)).getBytes(StandardCharsets.UTF_8));
                } else {
                    send(exchange, 404, new byte[0]);
                }
                return;
            }
            if (path.equals("/ss/site.css")) {
                send(exchange, 200, CSS.getBytes(StandardCharsets.UTF_8));
                return;
            }
            var premium = PREMIUM.matcher(path);
            if (premium.matches()) {
                send(exchange, premium.group(1).equals("1001") ? 200 : 404, assetBody(path));
                return;
            }
            // Art 503 and the max-size banners exist only at smaller sizes, like some assets on the site.
            if ((ART.matcher(path).matches() && !path.equals("/image/cards/assets/card/art/max/503.jpg"))
                    || AUDIO.matcher(path).matches() || CARD_BACK.matcher(path).matches()
                    || (path.startsWith("/img/assets/") && !path.contains("does_not_exist")
                    && !path.startsWith("/img/assets/max/banner/"))
                    || path.equals("/ss/font/gnum.ttf")) {
                send(exchange, 200, assetBody(path));
                return;
            }
            send(exchange, 404, new byte[0]);
        }
    }

    private static void send(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        if (body.length > 0) {
            exchange.getResponseBody().write(body);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
