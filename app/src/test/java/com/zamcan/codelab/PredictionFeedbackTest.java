package com.zamcan.codelab;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class PredictionFeedbackTest {
    @Test public void normalizedExactOutputIsCorrect() {
        PredictionFeedback.Result result = PredictionFeedback.compare("Hello\r\nworld \t\n", "Hello\nworld");
        assertTrue(result.exact);
        assertTrue(result.compared);
        assertEquals(100, result.percent);
        assertFalse(result.numericMismatch);
        assertTrue(result.headline.contains("Exactly right"));
    }

    @Test public void coachingTiersFollowActualCharacterEdits() {
        assertEquals(50, PredictionFeedback.compare("abxx", "abcd").percent);
        assertTrue(PredictionFeedback.compare("abxx", "abcd").headline.contains("Good start"));
        assertEquals(75, PredictionFeedback.compare("abcx", "abcd").percent);
        assertTrue(PredictionFeedback.compare("abcx", "abcd").headline.contains("close"));
        assertEquals(90, PredictionFeedback.compare("abcdefghix", "abcdefghij").percent);
        assertTrue(PredictionFeedback.compare("abcdefghix", "abcdefghij").headline.contains("Almost right"));
        assertFalse(PredictionFeedback.compare("abcdefghix", "abcdefghij").exact);
        assertEquals(25, PredictionFeedback.compare("axxx", "abcd").percent);
    }

    @Test public void numericDifferencesAreNeverCorrectEvenAtHighSimilarity() {
        PredictionFeedback.Result result = PredictionFeedback.compare("The result is 11", "The result is 10");
        assertTrue(result.percent >= 90);
        assertFalse(result.exact);
        assertTrue(result.numericMismatch);
        assertTrue(result.comment.contains("not a correct numeric answer"));
        assertFalse(PredictionFeedback.compare("1.00", "1").numericMismatch);
        assertFalse(PredictionFeedback.compare("1.00", "1").exact);
    }

    @Test public void insertionDeletionAndUnicodeBehaveAsCharacterEdits() {
        assertEquals(75, PredictionFeedback.compare("abc", "abcd").percent);
        assertEquals(75, PredictionFeedback.compare("axbc", "abc").percent);
        assertEquals(50, PredictionFeedback.compare("a😀", "a🦁").percent);
        assertFalse(PredictionFeedback.compare("1  2", "1 2").exact);
        assertFalse(PredictionFeedback.compare("AB", "ab").exact);
        assertFalse(PredictionFeedback.compare("x\ny", "x y").exact);
    }

    @Test public void noSubmissionAndInputDependentOutputAreNotScored() {
        assertFalse(PredictionFeedback.compare("  \n", "5").submitted);
        assertEquals(-1, PredictionFeedback.compare("", "5").percent);
        assertFalse(PredictionFeedback.compare("anything", null).compared);
        assertFalse(PredictionFeedback.compare("anything", null).exact);
    }

    @Test public void bigMismatchNeverRoundsToPerfectAndLargeComparisonIsBounded() {
        assertEquals(99, PredictionFeedback.compare("a".repeat(1000) + "b", "a".repeat(1000) + "c").percent);
        PredictionFeedback.Result large = PredictionFeedback.compare("a".repeat(5000), "b".repeat(5000));
        assertFalse(large.compared);
        assertFalse(large.exact);
        assertEquals(-1, large.percent);
    }

    @Test public void deterministicBuiltInLabsHaveModelOutputButStdinLabDoesNot() {
        for (List<LabCatalog.Lab> labs : java.util.Arrays.asList(LabCatalog.code(), LabCatalog.math())) {
            for (LabCatalog.Lab lab : labs) {
                String model = LabCatalog.expectedOutput(lab);
                if (lab.title.equals("File-safe parsing")) {
                    assertNull(model);
                } else {
                    assertNotNull(lab.title, model);
                    assertFalse(model.isEmpty());
                    assertEquals(100, PredictionFeedback.compare(model, model).percent);
                }
            }
        }
    }
}