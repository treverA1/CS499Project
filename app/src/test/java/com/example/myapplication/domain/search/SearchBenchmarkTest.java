package com.example.myapplication.domain.search;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.data.ItemDB;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Compares the original search approach with the new structures on 10,000 sample parts.
 * Prints timings to the test output. It only asserts correctness, never speed, because
 * timings vary by machine.
 *
 * "Original approach" here is a linear scan with an exact, case-sensitive comparison:
 * the same O(n) work the original Room query did per keystroke (without an index on itemName),
 * minus the database overhead, so the real original was slower than this.
 */
public class SearchBenchmarkTest {

    private static final int PART_COUNT = 10_000;
    private static final int RUNS = 200;
    private static final String[] WORDS = {
            "hydraulic", "pump", "filter", "valve", "hose", "clamp", "gasket", "bearing", "seal",
            "actuator", "bracket", "fitting", "regulator", "sensor", "harness", "relay", "bolt",
            "washer", "spring", "coupling", "manifold", "cylinder", "piston", "gear", "shaft"};

    private static List<ItemDB> parts;
    private static PartSearchIndex index;

    @BeforeClass
    public static void buildData() {
        Random random = new Random(7);
        parts = new ArrayList<>();
        for (int i = 1; i <= PART_COUNT; i++) {
            String name = cap(WORDS[random.nextInt(WORDS.length)]) + " "
                    + cap(WORDS[random.nextInt(WORDS.length)]) + " " + i;
            ItemDB part = new ItemDB(String.format(Locale.US, "PN-%05d", i), name, 1, "A1");
            part.id = i;
            parts.add(part);
        }
        long start = System.nanoTime();
        index = new PartSearchIndex(parts);
        System.out.printf("Built index for %,d parts (%,d distinct keys) in %.1f ms%n",
                PART_COUNT, index.distinctKeys(), (System.nanoTime() - start) / 1e6);
    }

    @Test
    public void searchAsYouType_linearScanVsTrie() {
        String target = parts.get(PART_COUNT / 2).itemName.toLowerCase(Locale.US);
        String[] keystrokes = new String[Math.min(9, target.length())];
        for (int i = 0; i < keystrokes.length; i++) keystrokes[i] = target.substring(0, i + 1);

        // Every distinct search key, for the linear-scan comparison
        List<String> allKeys = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ItemDB p : parts) for (String k : PartSearchIndex.keysFor(p)) if (seen.add(k)) allKeys.add(k);
        Trie trie = new Trie();
        for (int i = 0; i < allKeys.size(); i++) trie.insert(allKeys.get(i), i);

        // Warm up the JVM so the timings are fair
        for (int i = 0; i < 50; i++) for (String typed : keystrokes) {
            originalSearch(typed); linearPrefixScan(allKeys, typed, 20); trie.withPrefix(typed, 20);
        }

        long start = System.nanoTime();
        for (int r = 0; r < RUNS; r++) for (String typed : keystrokes) originalSearch(typed);
        double exactMicros = (System.nanoTime() - start) / 1e3 / RUNS;

        start = System.nanoTime();
        for (int r = 0; r < RUNS; r++) for (String typed : keystrokes) linearPrefixScan(allKeys, typed, 20);
        double scanMicros = (System.nanoTime() - start) / 1e3 / RUNS;

        start = System.nanoTime();
        for (int r = 0; r < RUNS; r++) for (String typed : keystrokes) trie.withPrefix(typed, 20);
        double trieMicros = (System.nanoTime() - start) / 1e3 / RUNS;

        System.out.printf("Typing \"%s\" one letter at a time (%d searches) over %,d keys:%n",
                keystrokes[keystrokes.length - 1], keystrokes.length, allKeys.size());
        System.out.printf("  original exact scan (exact match only):   %,8.0f microseconds%n", exactMicros);
        System.out.printf("  linear prefix scan (same results as trie): %,8.0f microseconds%n", scanMicros);
        System.out.printf("  trie prefix search:                        %,8.0f microseconds  (%.0fx faster than the scan)%n",
                trieMicros, scanMicros / trieMicros);

        // Same answers: every key the scan finds for the full prefix, the trie finds too
        String last = keystrokes[keystrokes.length - 1];
        assertEquals(new java.util.HashSet<>(linearPrefixScan(allKeys, last, Integer.MAX_VALUE)),
                     trie.withPrefix(last, Integer.MAX_VALUE));
    }

    /** What prefix search would cost without a trie: check every key. O(n) per keystroke. */
    private static List<Integer> linearPrefixScan(List<String> keys, String prefix, int limit) {
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < keys.size() && found.size() < limit; i++) {
            if (keys.get(i).startsWith(prefix)) found.add(i);
        }
        return found;
    }

    @Test
    public void typoSearch_bruteForceVsBkTree() {
        String typo = "hydrolic";            // a misspelling of "hydraulic"
        int maxDistance = 2;

        // Brute force: compare the typo with every distinct key
        List<String> allKeys = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ItemDB p : parts) for (String k : PartSearchIndex.keysFor(p)) if (seen.add(k)) allKeys.add(k);

        BKTree tree = new BKTree();
        for (int i = 0; i < allKeys.size(); i++) tree.add(allKeys.get(i), i);

        for (int i = 0; i < 20; i++) { bruteForce(allKeys, typo, maxDistance); tree.findWithin(typo, maxDistance); }

        long start = System.nanoTime();
        int bruteMatches = 0;
        for (int r = 0; r < RUNS; r++) bruteMatches = bruteForce(allKeys, typo, maxDistance);
        double bruteMicros = (System.nanoTime() - start) / 1e3 / RUNS;

        start = System.nanoTime();
        int treeMatches = 0;
        for (int r = 0; r < RUNS; r++) treeMatches = tree.findWithin(typo, maxDistance).size();
        double treeMicros = (System.nanoTime() - start) / 1e3 / RUNS;

        System.out.printf("Typo search for \"%s\" (max %d edits) over %,d distinct keys:%n", typo, maxDistance, allKeys.size());
        System.out.printf("  brute force: %,.0f microseconds, compared %,d keys%n", bruteMicros, allKeys.size());
        System.out.printf("  BK-tree:     %,.0f microseconds, compared %,d keys (%.1f%% of the tree)%n",
                treeMicros, tree.nodesVisited(), 100.0 * tree.nodesVisited() / allKeys.size());

        assertEquals(bruteMatches, treeMatches);   // same answers, less work
    }

    /** The original approach: check every part for an exact, case-sensitive name match. */
    private static ItemDB originalSearch(String typed) {
        for (ItemDB p : parts) if (p.itemName.equals(typed)) return p;
        return null;
    }

    private static int bruteForce(List<String> keys, String query, int max) {
        int count = 0;
        for (String k : keys) if (EditDistance.between(query, k) <= max) count++;
        return count;
    }

    private static String cap(String w) {
        return Character.toUpperCase(w.charAt(0)) + w.substring(1);
    }
}
