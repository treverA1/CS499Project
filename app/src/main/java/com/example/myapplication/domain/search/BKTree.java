package com.example.myapplication.domain.search;

import org.w3c.dom.Node;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BKTree  {

    private static final class Node {
        final String word;
        final Set<Integer> ids = new LinkedHashSet<>();
        final Map<Integer, Node> children = new HashMap<>();

        Node(String word) {
            this.word = word;
        }
    }

    //A word found in search, with how many edits away it was
    public static final class Match{
        public final String word;
        public final int distance;
        public final Set<Integer> ids;

        Match(String word, int distance, Set<Integer> ids) {
            this.word = word;
            this.distance = distance;
            this.ids= ids;
        }
    }

    private Node root;
    private int size;
    private long lastNodesVisited;

    // Adds a word (or another id for an existing word).
    public void add(String word, int id) {
        if (root == null) {
            root = new Node(word);
            root.ids.add(id);
            size = 1;
            return;
        }
        Node node = root;
        while (true) {
            int d = EditDistance.between(word, node.word);
            if (d == 0) {
                node.ids.add(id);
                return;
            }
            Node child = node.children.get(d);
            if (child == null) {
                Node added = new Node(word);
                added.ids.add(id);
                node.children.put(d, added);
                size++;
                return;
            }
            node = child;
        }
    }

    // Every stored word within maxDistance edits of the query.
    public List<Match> findWithin(String query, int maxDistance) {
        List<Match> matches = new ArrayList<>();
        lastNodesVisited = 0;
        if (root == null) return matches;

        Deque<Node> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Node node = stack.pop();
            lastNodesVisited++;
            int d = EditDistance.between(query, node.word);
            if (d <= maxDistance) {
                matches.add(new Match(node.word, d, new LinkedHashSet<>(node.ids)));
            }

            for (Map.Entry<Integer, Node> edge : node.children.entrySet()) {
                int label = edge.getKey();
                if (label >= d - maxDistance && label <= d + maxDistance) {
                    stack.push(edge.getValue());
                }
            }
        }
        return matches;
    }

    // Distinct words stored.
    public int size() {
        return size;
    }

    // How many nodes the most recent findWithin call compared against.
    public long nodesVisited() {
        return lastNodesVisited;
    }
}
