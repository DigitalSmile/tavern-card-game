package io.github.digitalsmile.tavern.rules.effect;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Every [Effect] record hashes under a tag of its own (ADR 0207, D1): two records sharing a tag
/// were kept apart only by how many values they hash.
class EffectTagsTest {

    private static final Path SOURCE = Path.of("src/main/java/io/github/digitalsmile/tavern/rules/effect/Effect.java");
    private static final Pattern RECORD = Pattern.compile("^\\s*record (\\w+)\\(");
    private static final Pattern TAG = Pattern.compile("\\bhash\\((\\d+),");

    @Test
    void everyEffectHasATagOfItsOwn() throws IOException {
        var tags = tagsByRecord();
        var owners = new TreeMap<Integer, Set<String>>();
        tags.forEach((record, used) -> used.forEach(tag -> owners.computeIfAbsent(tag, _ -> new TreeSet<>()).add(record)));

        var shared = owners.entrySet().stream().filter(e -> e.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        assertEquals(Map.of(), shared, "tags used by more than one effect");
        tags.forEach((record, used) -> assertEquals(1, used.size(), record + " hashes under " + used));
    }

    @Test
    void everyPermitIsCoveredByTheSourceScan() throws IOException {
        var scanned = tagsByRecord().keySet();
        var permits = Arrays.stream(Effect.class.getPermittedSubclasses()).map(Class::getSimpleName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(permits, new TreeSet<>(scanned));
        assertTrue(permits.size() > 70, "the scan found " + permits.size() + " effects");
    }

    /// The tags each record's `stableHash` uses, read from the source.
    private static Map<String, Set<Integer>> tagsByRecord() throws IOException {
        var tags = new HashMap<String, Set<Integer>>();
        String current = null;
        for (var line : Files.readAllLines(SOURCE)) {
            var record = RECORD.matcher(line);
            if (record.find()) {
                current = record.group(1);
                tags.put(current, new TreeSet<>());
            }
            var tag = TAG.matcher(line);
            while (current != null && tag.find()) {
                tags.get(current).add(Integer.parseInt(tag.group(1)));
            }
        }
        return tags;
    }
}
