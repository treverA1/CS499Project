package com.example.myapplication.domain.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.Set;

public class TrieTest {

    private Trie trie;

    @Before
    public void setUp() {
        trie = new Trie();
        trie.insert("hydraulic pump", 1);
        trie.insert("hydraulic filter", 2);
        trie.insert("hose clamp", 3);
        trie.insert("pump", 1);
    }

    @Test
    public void prefix_findsAllKeysThatStartWithIt() {
        assertEquals(Set.of(1, 2), trie.withPrefix("hyd", 20));
        assertEquals(Set.of(1, 2, 3), trie.withPrefix("h", 20));
    }

    @Test
    public void prefix_withNoMatches_isEmpty() {
        assertTrue(trie.withPrefix("valve", 20).isEmpty());
    }

    @Test
    public void prefix_respectsLimit() {
        assertEquals(2, trie.withPrefix("h", 2).size());
    }

    @Test
    public void exact_onlyMatchesWholeKey() {
        assertEquals(Set.of(1), trie.exact("pump"));
        assertTrue(trie.exact("pum").isEmpty());
    }

    @Test
    public void sharedPrefixes_shareNodes() {
        Trie small = new Trie();
        small.insert("pump", 1);
        int before = small.nodeCount();
        small.insert("pumps", 2);                 // only one new node for the extra "s"
        assertEquals(before + 1, small.nodeCount());
    }
}
