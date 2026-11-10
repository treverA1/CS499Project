package com.example.myapplication.domain.search;

import com.example.myapplication.data.ItemDB;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


 //In-memory search over parts: a trie for search-as-you-type and a BK-tree for typos.
 //Each part is indexed under its full name, each word in its name, and its part number, all lowercased, so "hyd", "pump", "hydraulic pu", and "hyd-44" all find "Hydraulic Pump".
 //Results are ranked: exact matches, then prefix matches, then typo matches (closest first).

public class PartSearchIndex {

    public static final int DEFAULT_LIMIT = 20;
    static final int FUZZY_THRESHOLD = 5;      // run the typo search when prefix finds fewer than this
    static final int MIN_FUZZY_LENGTH = 3;     // very short queries match too much to be useful

    private final Trie trie = new Trie();
    private final BKTree bkTree = new BKTree();
    private final Map<Integer, ItemDB> partsById = new HashMap<>();

    // Builds the index from the current parts. O(n * L) for the trie plus the BK-tree inserts.
    public PartSearchIndex(Collection<ItemDB> parts) {
        for (ItemDB part : parts) {
            if (!part.active) continue;
            partsById.put(part.id, part);
            for (String key : keysFor(part)) {
                trie.insert(key, part.id);
                bkTree.add(key, part.id);
            }
        }
    }

    public List<ItemDB> search(String rawQuery) {
        return search(rawQuery, DEFAULT_LIMIT);
    }

    public List<ItemDB> search(String rawQuery, int limit) {
        String query = normalize(rawQuery);
        List<ItemDB> results = new ArrayList<>();
        if (query.isEmpty()) return results;

        // 1. Exact, then 2. prefix, de-duplicated in rank order
        Set<Integer> ranked = new LinkedHashSet<>(trie.exact(query));
        ranked.addAll(trie.withPrefix(query, limit));

        // 3. Typos, only when the prefix search came up short
        if (ranked.size() < FUZZY_THRESHOLD && query.length() >= MIN_FUZZY_LENGTH) {
            int maxDistance = query.length() <= 4 ? 1 : 2;
            List<BKTree.Match> matches = bkTree.findWithin(query, maxDistance);
            matches.sort(Comparator.comparingInt(m -> m.distance));
            for (BKTree.Match match : matches) {
                ranked.addAll(match.ids);
            }
        }

        for (int id : ranked) {
            if (results.size() >= limit) break;
            results.add(partsById.get(id));
        }
        return results;
    }

    // BK-tree nodes compared during the last typo search (for the benchmark).
    public long lastFuzzyNodesVisited() {
        return bkTree.nodesVisited();
    }

    public int distinctKeys() {
        return bkTree.size();
    }

    static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.US).replaceAll("\\s+", " ");
    }

    static Set<String> keysFor(ItemDB part) {
        Set<String> keys = new LinkedHashSet<>();
        String name = normalize(part.itemName);
        if (!name.isEmpty()) {
            keys.add(name);
            for (String word : name.split(" ")) {
                if (!word.isEmpty()) keys.add(word);
            }
        }
        String partNumber = normalize(part.partNumber);
        if (!partNumber.isEmpty()) keys.add(partNumber);
        return keys;
    }
}
