package com.zamcan.codelab;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

/** All foundation lessons have authored academic guidance, without adding scored beat indexes. */
public class CourseGuideTest {
    @Test public void everyFoundationLessonHasASpecificWellFormedGuide() {
        Set<String> objectives = new HashSet<>();
        Set<String> examPrompts = new HashSet<>();
        int checked = 0;
        for (boolean cpp : new boolean[]{false, true}) {
            for (LessonScript.Lesson lesson : LessonScript.lessons(cpp)) {
                CourseGuide guide = CourseGuide.forLesson(lesson.id());
                assertNotNull(lesson.id(), guide);
                assertTrue("Distinct objective: " + lesson.id(), objectives.add(guide.objective));
                assertTrue("Distinct exam prompt: " + lesson.id(), examPrompts.add(guide.examPrompt));
                assertEquals(3, guide.flow.length);
                assertTrue(guide.headers.length >= 2 && guide.headers.length <= 3);
                assertTrue(guide.rows.length >= 2);
                assertFalse(guide.takeaway.trim().isEmpty());
                assertFalse(guide.solution.trim().isEmpty());
                assertTrue(guide.examPrompt.contains("marks"));
                for (String step : guide.flow) assertFalse(step.trim().isEmpty());
                for (String header : guide.headers) assertFalse(header.trim().isEmpty());
                for (String[] row : guide.rows) {
                    assertEquals("Trace width: " + lesson.id(), guide.headers.length, row.length);
                    for (String cell : row) assertFalse(cell.trim().isEmpty());
                }
                if (guide.expected != null) {
                    assertFalse(guide.expected.trim().isEmpty());
                    assertTrue(PredictionFeedback.compare(guide.expected, guide.expected).exact);
                }
                checked++;
            }
        }
        assertEquals(23, checked);
    }

    @Test public void loopsShowAllStatesAndASeparateExamVariant() {
        CourseGuide loops = CourseGuide.forLesson("loops");
        assertArrayEquals(new String[]{"1","0","1"}, loops.rows[0]);
        assertArrayEquals(new String[]{"5","10","15"}, loops.rows[4]);
        assertArrayEquals(new String[]{"6","15","15 (stop)"}, loops.rows[5]);
        assertEquals("6", loops.expected);
        assertTrue(loops.examPrompt.contains("i < 4"));
        assertTrue(loops.solution.contains("without adding 4"));
    }

    @Test public void writtenReasoningIsNotCharacterGraded() {
        CourseGuide files = CourseGuide.forLesson("files");
        assertNull(files.expected);
        assertTrue(files.solution.contains("buffered"));
        assertNull(CourseGuide.forLesson("cpp-raii").expected);
    }
}
