package io.github.digitalsmile.tavern.tools.grabber.manifest;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;

/// One file the grabber handled.
///
/// @param kind   asset kind in CLI spelling (`art`, `premium`, `audio`, `ui`, `page`)
/// @param path   path relative to the output root
/// @param status `ok`, `missing`, `failed` or `planned`
/// @param bytes  file size; 0 unless `ok`
/// @param sha256 hex digest; empty when unknown
/// @param detail failure reason or HTTP status; empty when `ok`
public record ManifestEntry(String kind, String url, String path, String status, long bytes, String sha256,
                            String detail) {

    public static final String OK = "ok";
    public static final String MISSING = "missing";
    public static final String FAILED = "failed";
    public static final String PLANNED = "planned";

    public JsonObject toJson() {
        var json = JsonObject.builder()
                .put("kind", kind)
                .put("url", url)
                .put("path", path)
                .put("status", status);
        if (bytes > 0) {
            json.put("bytes", bytes);
        }
        if (!sha256.isEmpty()) {
            json.put("sha256", sha256);
        }
        if (!detail.isEmpty()) {
            json.put("detail", detail);
        }
        return json.build();
    }

    public static ManifestEntry fromJson(JsonObject json) {
        return new ManifestEntry(
                json.string("kind", ""),
                json.string("url", ""),
                json.string("path"),
                json.string("status", ""),
                json.find("bytes").map(JsonValue::asLong).orElse(0L),
                json.string("sha256", ""),
                json.string("detail", ""));
    }
}
