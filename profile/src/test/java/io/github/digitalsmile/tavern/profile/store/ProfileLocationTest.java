package io.github.digitalsmile.tavern.profile.store;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileLocationTest {

    private static Path locate(Map<String, String> properties, Map<String, String> environment) {
        return ProfileLocation.locate(properties::get, environment::get);
    }

    private static final Map<String, String> LINUX = Map.of("os.name", "Linux", "user.home", "/home/p");

    @Test
    void thePropertyComesFirstThenTheVariable() {
        var properties = Map.of("os.name", "Linux", "user.home", "/home/p", ProfileLocation.PROPERTY, "/tmp/a.json");
        assertEquals(Path.of("/tmp/a.json"), locate(properties, Map.of(ProfileLocation.ENVIRONMENT, "/tmp/b.json")));
        assertEquals(Path.of("/tmp/b.json"), locate(LINUX, Map.of(ProfileLocation.ENVIRONMENT, "/tmp/b.json")));
    }

    @Test
    void linuxFollowsXdg() {
        assertEquals(Path.of("/home/p/.local/share/tavern/profile.json"), locate(LINUX, Map.of()));
        assertEquals(Path.of("/data/tavern/profile.json"), locate(LINUX, Map.of("XDG_DATA_HOME", "/data")));
        assertEquals(Path.of("/home/p/.local/share/tavern/profile.json"), locate(LINUX, Map.of("XDG_DATA_HOME", " ")));
    }

    @Test
    void macAndWindowsUseTheirPlaces() {
        assertEquals(Path.of("/Users/p/Library/Application Support/Tavern/profile.json"),
                locate(Map.of("os.name", "Mac OS X", "user.home", "/Users/p"), Map.of()));
        assertEquals(Path.of("/roaming/Tavern/profile.json"),
                locate(Map.of("os.name", "Windows 11", "user.home", "/users/p"), Map.of("APPDATA", "/roaming")));
        assertEquals(Path.of("/users/p/AppData/Roaming/Tavern/profile.json"),
                locate(Map.of("os.name", "Windows 11", "user.home", "/users/p"), Map.of()));
    }
}
