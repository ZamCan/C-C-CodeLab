package com.zamcan.codelab;

import java.security.SecureRandom;

/** The view position is never the answer ID. Save the permutation for a resumed attempt. */
final class ChoiceOrder {
    private static final SecureRandom RANDOM = new SecureRandom();

    static int[] shuffled(int count) {
        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            int j = RANDOM.nextInt(i + 1);
            result[i] = result[j];
            result[j] = i;
        }
        return result;
    }

    static String encode(int[] order) {
        StringBuilder out = new StringBuilder();
        for (int i : order) {
            if (out.length() != 0) out.append(',');
            out.append(i);
        }
        return out.toString();
    }

    static int[] restore(String text, int count) {
        if (text == null) return null;
        String[] parts = text.split(",", -1);
        if (parts.length != count) return null;
        int[] order = new int[count];
        boolean[] used = new boolean[count];
        for (int i = 0; i < count; i++) {
            int value;
            try { value = Integer.parseInt(parts[i]); }
            catch (NumberFormatException e) { return null; }
            if (value < 0 || value >= count || used[value]) return null;
            order[i] = value;
            used[value] = true;
        }
        return order;
    }

    // Choose at most one question per topic and exclude items from the previous round.
    static int[] draw(int topics, int perTopic, int[] last) {
        if (topics < 5 || perTopic < 2) throw new IllegalArgumentException("Incomplete practice bank");
        int[] order = shuffled(topics);
        int[] ids = new int[5];
        for (int i = 0; i < ids.length; i++) {
            int start = order[i] * perTopic;
            int skip = -1;
            if (last != null) {
                for (int old : last) if (old >= start && old < start + perTopic) skip = old - start;
            }
            int pick = RANDOM.nextInt(perTopic - (skip >= 0 ? 1 : 0));
            ids[i] = start + pick + (skip >= 0 && pick >= skip ? 1 : 0);
        }
        return ids;
    }
}
