package com.example.myapplication.domain.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

public class BKTreeTest {

    @Test
    public void findsTyposWithinDistance() {
        BKTree tree = new BKTree();
        tree.add("hydraulic pump", 1);
        tree.add("hose clamp", 2);
        tree.add("valve", 3);

        List<BKTree.Match> matches = tree.findWithin("hydrolic pump", 2);
        assertEquals(1, matches.size());
        assertEquals("hydraulic pump", matches.get(0).word);
        assertEquals(2, matches.get(0).distance);
    }

    @Test
    public void sameWordTwice_isStoredOnceWithBothIds() {
        BKTree tree = new BKTree();
        tree.add("pump", 1);
        tree.add("pump", 2);
        assertEquals(1, tree.size());
        assertEquals(Set.of(1, 2), tree.findWithin("pump", 0).get(0).ids);
    }

    @Test
    public void emptyTree_returnsNothing() {
        assertTrue(new BKTree().findWithin("pump", 2).isEmpty());
    }

    /**
     * The pruning must never skip a real match. Compare against checking every word,
     * across many random words and queries.
     */
    @Test
    public void matchesBruteForce_onRandomData() {
        Random random = new Random(42);
        List<String> words = new ArrayList<>();
        BKTree tree = new BKTree();
        for (int i = 0; i < 2_000; i++) {
            String word = randomWord(random);
            words.add(word);
            tree.add(word, i);
        }
        for (int q = 0; q < 300; q++) {
            String query = randomWord(random);
            for (int maxDistance = 0; maxDistance <= 2; maxDistance++) {
                Set<String> expected = new TreeSet<>();
                for (String word : words) {
                    if (EditDistance.between(query, word) <= maxDistance) expected.add(word);
                }
                Set<String> actual = new TreeSet<>();
                for (BKTree.Match m : tree.findWithin(query, maxDistance)) actual.add(m.word);
                assertEquals("query=" + query + " max=" + maxDistance, expected, actual);
            }
        }
    }

    private static String randomWord(Random random) {
        int length = 3 + random.nextInt(5);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) sb.append((char) ('a' + random.nextInt(6)));   // small alphabet = many near matches
        return sb.toString();
    }
}
