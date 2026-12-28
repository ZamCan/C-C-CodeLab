package com.zamcan.codelab;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formative feedback for literal program-output predictions, not exam marking.
 * Character similarity is based on edit distance; only matching normalized output is correct.
 */
public final class PredictionFeedback {
    private PredictionFeedback() {}

    private static final long MAX_EDIT_CELLS = 4_000_000L;
    private static final Pattern NUMBER = Pattern.compile(
            "(?<![\\p{L}\\p{N}_])[-+]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][-+]?\\d+)?(?![\\p{L}\\p{N}_])");

    public static final class Result {
        /** -1 when no prediction was submitted or comparison is too large. */
        public final int percent;
        public final boolean exact, submitted, compared, numericMismatch;
        public final String headline, comment, prediction, expected;

        private Result(int percent, boolean exact, boolean submitted, boolean compared,
                boolean numericMismatch, String headline, String comment, String prediction, String expected) {
            this.percent = percent;
            this.exact = exact;
            this.submitted = submitted;
            this.compared = compared;
            this.numericMismatch = numericMismatch;
            this.headline = headline;
            this.comment = comment;
            this.prediction = prediction;
            this.expected = expected;
        }
    }

    /** Ignore line-ending differences, trailing spaces/tabs and optional final line breaks only. */
    public static String normalize(String value) {
        if (value == null) return "";
        return value.replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("[ \\t]+(?=\\n|$)", "").replaceAll("\\n+$", "");
    }

    public static Result compare(String prediction, String expected) {
        String actual = normalize(prediction);
        String target = normalize(expected);
        if (actual.trim().isEmpty()) {
            return new Result(-1, false, false, false, false, "Ready when you are",
                    "You can see the expected output or practise in the compiler without submitting a prediction.",
                    actual, target);
        }
        if (expected == null) {
            return new Result(-1, false, true, false, false, "Try it in the compiler",
                    "The output depends on your input. Run the program to compare with your prediction.",
                    actual, target);
        }
        if (actual.equals(target)) {
            return new Result(100, true, true, true, false, "100% match - Exactly right!",
                    "You predicted the output correctly. Try explaining why the program prints each line.",
                    actual, target);
        }

        int[] a = actual.codePoints().toArray();
        int[] b = target.codePoints().toArray();
        int prefix = 0;
        while (prefix < a.length && prefix < b.length && a[prefix] == b[prefix]) prefix++;
        int suffix = 0;
        while (suffix < a.length - prefix && suffix < b.length - prefix
                && a[a.length - 1 - suffix] == b[b.length - 1 - suffix]) suffix++;
        int aEnd = a.length - suffix;
        int bEnd = b.length - suffix;
        if ((long) (aEnd - prefix) * (bEnd - prefix) > MAX_EDIT_CELLS) {
            return new Result(-1, false, true, false, false, "Compare the outputs",
                    "This answer is too long to score reliably here. " + firstDifference(a, prefix)
                            + " Review the output line by line.", actual, target);
        }

        int distance = distance(a, prefix, aEnd, b, prefix, bEnd);
        int max = Math.max(a.length, b.length);
        // Floor rather than round so any genuine mismatch stays below 100%.
        int percent = (int) (100L * (max - distance) / max);
        boolean numericMismatch = differentNumbers(actual, target);
        String headline, coach;
        if (percent >= 90) {
            headline = percent + "% match - Almost right!";
            coach = "Only a small output difference remains.";
        } else if (percent >= 75) {
            headline = percent + "% match - You were close!";
            coach = "Most characters match. Trace the changed step.";
        } else if (percent >= 50) {
            headline = percent + "% match - Good start!";
            coach = "Some parts match. Review the first difference.";
        } else {
            headline = percent + "% match - Keep practising!";
            coach = "Work through one statement at a time and predict what is printed next.";
        }
        if (numericMismatch) {
            coach += " One or more printed numbers differ; a close character score is not a correct numeric answer.";
        }
        coach += " " + firstDifference(a, prefix);
        return new Result(percent, false, true, true, numericMismatch, headline, coach, actual, target);
    }

    private static String firstDifference(int[] proposed, int prefix) {
        int line = 1, column = 1;
        for (int i = 0; i < prefix; i++) {
            if (proposed[i] == '\n') { line++; column = 1; }
            else column++;
        }
        return "First difference: line " + line + ", character " + column + ".";
    }

    private static int distance(int[] a, int startA, int endA, int[] b, int startB, int endB) {
        int n = endA - startA, m = endB - startB;
        if (n == 0) return m;
        if (m == 0) return n;
        if (m > n) return distance(b, startB, endB, a, startA, endA);
        int[] previous = new int[m + 1], current = new int[m + 1];
        for (int j = 0; j <= m; j++) previous[j] = j;
        for (int i = 1; i <= n; i++) {
            current[0] = i;
            for (int j = 1; j <= m; j++) {
                int substitution = a[startA + i - 1] == b[startB + j - 1] ? 0 : 1;
                current[j] = Math.min(Math.min(previous[j] + 1, current[j - 1] + 1),
                        previous[j - 1] + substitution);
            }
            int[] swap = previous; previous = current; current = swap;
        }
        return previous[m];
    }

    private static boolean differentNumbers(String actual, String expected) {
        Matcher a = NUMBER.matcher(actual), b = NUMBER.matcher(expected);
        while (true) {
            boolean hasA = a.find(), hasB = b.find();
            if (hasA != hasB) return true;
            if (!hasA) return false;
            if (!sameNumber(a.group(), b.group())) return true;
        }
    }

    private static boolean sameNumber(String a, String b) {
        if (a.equals(b)) return true;
        if (a.length() > 128 || b.length() > 128) return false;
        try {
            BigDecimal x = new BigDecimal(a), y = new BigDecimal(b);
            return Math.abs((long) x.scale()) <= 1000 && Math.abs((long) y.scale()) <= 1000
                    && x.compareTo(y) == 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}