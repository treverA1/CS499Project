package com.example.myapplication.domain.search;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

//A prefix tree. Each level of the tree is one more character.
public class Trie {

    private static final class Node {
        final Map<Character, Node> children = new HashMap<>();
        final Set<Integer> ids = new LinkedHashSet<>();   // parts whose key ends at this node
    }

    private final Node root = new Node();
    private int nodeCount = 1;

    // Stores key -> id. O(L) for a key of length L.
    public void insert(String key, int id) {
        Node node = root;
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            Node next = node.children.get(c);
            if (next == null) {
                next = new Node();
                node.children.put(c, next);
                nodeCount++;
            }
            node = next;
        }
        node.ids.add(id);
    }

    // Ids whose key equals the given key exactly. O(L).
    public Set<Integer> exact(String key) {
        Node node = find(key);
        return node == null ? new LinkedHashSet<>() : new LinkedHashSet<>(node.ids);
    }

    public Set<Integer> withPrefix(String prefix, int limit) {
        Set<Integer> results = new LinkedHashSet<>();
        Node start = find(prefix);
        if (start == null) return results;

        Deque<Node> stack = new ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty() && results.size() < limit) {
            Node node = stack.pop();
            for (int id : node.ids) {
                results.add(id);
                if (results.size() >= limit) break;
            }
            for (Node child : node.children.values()) {
                stack.push(child);
            }
        }
        return results;
    }

    public int nodeCount() {
        return nodeCount;
    }

    private Node find(String key) {
        Node node = root;
        for (int i = 0; i < key.length() && node != null; i++) {
            node = node.children.get(key.charAt(i));
        }
        return node;
    }
}
