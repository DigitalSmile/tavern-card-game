package io.github.digitalsmile.gwent.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolsMainTest {

    @Test
    void exitCodes() {
        assertEquals(1, ToolsMain.run(List.of()));
        assertEquals(0, ToolsMain.run(List.of("--help")));
        assertEquals(0, ToolsMain.run(List.of("grab", "--help")));
        assertEquals(0, ToolsMain.run(List.of("card-import", "--help")));
        assertEquals(0, ToolsMain.run(List.of("probe-media", "--help")));
        assertEquals(0, ToolsMain.run(List.of("premium", "--help")));
        assertEquals(64, ToolsMain.run(List.of("premium", "--jobs", "0")));
        assertEquals(74, ToolsMain.run(List.of("premium", "--dump", "/nonexistent/dump", "--out", "build/never")));
        assertEquals(0, ToolsMain.run(List.of("premium-coverage", "--help")));
        assertEquals(64, ToolsMain.run(List.of("premium-coverage", "--pool", "elves")));
        assertEquals(74, ToolsMain.run(List.of("premium-coverage", "--dump", "/nonexistent/dump")));
        assertEquals(64, ToolsMain.run(List.of("explode", "--help")));
        assertEquals(64, ToolsMain.run(List.of("probe-media", "--concurrency", "0")));
        assertEquals(74, ToolsMain.run(List.of("probe-media", "--dir", "/nonexistent/premium", "--out", "build/never.json")));
        assertEquals(64, ToolsMain.run(List.of("explode")));
        assertEquals(64, ToolsMain.run(List.of("grab", "--data", "x", "--kinds", "video")));
        assertEquals(74, ToolsMain.run(List.of("card-import", "--data", "/nonexistent/data.json", "--out", "build/never")));
        assertEquals(0, ToolsMain.run(List.of("atlas", "--help")));
        assertEquals(64, ToolsMain.run(List.of("atlas", "--page-size", "1000")));
        assertEquals(74, ToolsMain.run(List.of("atlas", "--dump", "/nonexistent/dump", "--out", "build/never")));
        assertEquals(0, ToolsMain.run(List.of("cues", "--help")));
        assertEquals(64, ToolsMain.run(List.of("cues", "--volume", "11")));
        assertEquals(74, ToolsMain.run(List.of("cues", "--map", "/nonexistent/cue-map.json")));
        assertEquals(0, ToolsMain.run(List.of("palette", "--help")));
        assertEquals(64, ToolsMain.run(List.of("palette")));
        assertEquals(74, ToolsMain.run(List.of("palette", "--samples", "/nonexistent/samples.json")));
    }
}
