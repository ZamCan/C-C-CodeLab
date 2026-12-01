package com.zamcan.codelab;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.Test;

public class ProjectAssessmentTest {
    private static ProjectAssessment.Case c(String input, String expected, ProjectAssessment.Mode mode) {
        return new ProjectAssessment.Case(input, expected, 1, mode, new BigDecimal("0.01"));
    }

    @Test public void exactAndWhitespaceModesRemainStrictEnough() {
        ProjectAssessment.Case exact = c("", "5\n", ProjectAssessment.Mode.EXACT);
        assertEquals(ProjectAssessment.Status.PASS, ProjectAssessment.evaluate(exact, ProjectAssessment.Status.PASS, "5\n"));
        assertEquals(ProjectAssessment.Status.WRONG_OUTPUT, ProjectAssessment.evaluate(exact, ProjectAssessment.Status.PASS, "5\n\n"));
        ProjectAssessment.Case whitespace = c("", "5  +  3\n", ProjectAssessment.Mode.WHITESPACE);
        assertEquals(ProjectAssessment.Status.PASS, ProjectAssessment.evaluate(whitespace, ProjectAssessment.Status.PASS, " 5 + 3\n"));
    }

    @Test public void numericModeHonoursToleranceAndRejectsWrongOutput() {
        ProjectAssessment.Case numeric = c("", "3.14", ProjectAssessment.Mode.NUMERIC);
        assertEquals(ProjectAssessment.Status.PASS, ProjectAssessment.evaluate(numeric, ProjectAssessment.Status.PASS, "3.145"));
        assertEquals(ProjectAssessment.Status.WRONG_OUTPUT, ProjectAssessment.evaluate(numeric, ProjectAssessment.Status.PASS, "3.2"));
    }

    @Test public void executionFailuresAreNeverConvertedToPass() {
        ProjectAssessment.Case test = c("", "ok\n", ProjectAssessment.Mode.EXACT);
        assertEquals(ProjectAssessment.Status.TIMEOUT, ProjectAssessment.evaluate(test, ProjectAssessment.Status.TIMEOUT, "ok\n"));
        assertEquals(ProjectAssessment.Status.COMPILE_ERROR, ProjectAssessment.evaluate(test, ProjectAssessment.Status.COMPILE_ERROR, "ok\n"));
    }

    @Test public void weightedPercentageUsesOnlyPassingCases() {
        ProjectAssessment.Case first = new ProjectAssessment.Case("", "a", 3, ProjectAssessment.Mode.EXACT, BigDecimal.ZERO);
        ProjectAssessment.Case second = new ProjectAssessment.Case("", "b", 1, ProjectAssessment.Mode.EXACT, BigDecimal.ZERO);
        assertEquals(75, ProjectAssessment.percentage(Arrays.asList(first, second), Arrays.asList(ProjectAssessment.Status.PASS, ProjectAssessment.Status.WRONG_OUTPUT)));
    }
}
