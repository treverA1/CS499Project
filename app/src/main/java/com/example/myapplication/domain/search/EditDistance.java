package com.example.myapplication.domain.search;

//Levenshtein edit distance: the fewest single-character insertions, deletions,or substitutions needed to turn one string into another.
public final class EditDistance {

    private EditDistance() { }

    public static int between(String a, String b) {
        if (a.equals(b)) return 0;
        if (a.isEmpty()) return b.length();
        if (b.isEmpty()) return a.length();

        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;                       // turning "" into b's first j chars = j inserts
        }

        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;                        // turning a's first i chars into "" = i deletes
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= b.length(); j++) {
                int substitute = previous[j - 1] + (ca == b.charAt(j - 1) ? 0 : 1);
                int delete = previous[j] + 1;
                int insert = current[j - 1] + 1;
                current[j] = Math.min(substitute, Math.min(delete, insert));
            }
            int[] swap = previous;                 // reuse the arrays instead of allocating new ones
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
