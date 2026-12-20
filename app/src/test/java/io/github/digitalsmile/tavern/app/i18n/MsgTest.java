package io.github.digitalsmile.tavern.app.i18n;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MsgTest {

    @Test
    void everyAreaIsAnEnumAndAllHoldsTheirKeys() {
        var count = 0;
        for (var area : Msg.class.getPermittedSubclasses()) {
            assertTrue(area.isEnum(), area.getName());
            count += area.getEnumConstants().length;
        }
        assertEquals(count, Msg.all().size());
        assertTrue(Msg.all().contains(MatchMsg.ROUND));
        assertTrue(Msg.all().contains(SeriesMsg.SERIES_DECLINED));
    }

    @Test
    void namesAreUniqueAcrossTheAreas() {
        var names = new HashSet<String>();
        for (var key : Msg.all()) {
            assertTrue(names.add(key.name()), key.name() + " is in two areas");
        }
    }

    @Test
    void theBundlesHoldExactlyTheKeysOfEveryArea() throws IOException {
        var names = Msg.all().stream().map(Msg::name).collect(Collectors.toCollection(TreeSet::new));
        for (var language : Language.values()) {
            assertEquals(names, bundleKeys("texts_" + language.code() + ".properties"), language.code());
        }
    }

    private static Set<String> bundleKeys(String name) throws IOException {
        try (var in = Texts.class.getResourceAsStream(name)) {
            var properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return new TreeSet<>(properties.stringPropertyNames());
        }
    }
}
