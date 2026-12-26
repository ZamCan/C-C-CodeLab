package com.zamcan.codelab;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Actual Android lesson views with in-memory sessions; no learner preferences or progress are changed. */
@RunWith(AndroidJUnit4.class)
public class LessonFlowTest {
    @Test public void openingHasNoPredictionAndCheckpointRetryPreservesFirstAttempt() {
        run(() -> {
            FakeSession session = new FakeSession();
            LessonScript.Lesson lesson = LessonScript.lessons(false)[0];
            // An older saved prediction attempt must not affect the current knowledge score.
            session.first.put(findBeat(lesson, Beat.Kind.PREDICT), 0);
            BeatPlayer root = player(lesson, session);
            textContaining(root, "LEARNING OBJECTIVE");
            textContaining(root, "METHOD AT A GLANCE");
            assertNull(find(root, v -> v instanceof EditText));
            assertTrue(button(root, "Next").isEnabled());
            click(root, "Next");
            click(root, "Skip");
            assertEquals(Beat.Kind.CHECK, lesson.beats[session.beat()].kind);
            assertFalse(button(root, "Check").isEnabled());
            answer(root, "C is interpreted by the browser");
            assertFalse(button(root, "Check").isEnabled());
            answer(root, "C is compiled and gives direct access to memory");
            click(root, "Next");
            click(root, "Skip");
            textContaining(root, "EXAM PRACTICE");
            assertNull(find(root, v -> v instanceof EditText));
            click(root, "Show worked answer");
            textContaining(root, "Linking (1 mark)");
            click(root, "Finish");
            assertNotNull(session.result);
            assertEquals(0, session.result.correct);
            assertEquals(1, session.result.total);
        });
    }

    @Test public void aSavedLegacyPredictionPositionShowsWorkedReasoningNotAQuestionGate() {
        run(() -> {
            FakeSession session = new FakeSession();
            LessonScript.Lesson lesson = LessonScript.lessons(false)[0];
            int oldPosition = findBeat(lesson, Beat.Kind.PREDICT);
            session.beat(oldPosition);
            BeatPlayer root = player(lesson, session);
            textContaining(root, "WORKED REASONING");
            textContaining(root, "Answer: An object file containing machine code");
            assertNull(find(root, v -> v instanceof EditText));
            assertNull(find(root, v -> v instanceof android.widget.Button
                    && "Check".contentEquals(((TextView) v).getText())));
            click(root, "Next");
            assertEquals(oldPosition + 1, session.beat());
            assertEquals(-1, session.firstAttempt(oldPosition));
        });
    }

    @Test public void realOutputPracticeForwardsCodeAndOptionalPredictionToCompiler() {
        run(() -> {
            LessonScript.Lesson loops = LessonScript.lessons(false)[5];
            FakeSession session = new FakeSession();
            session.beat(findBeat(loops, Beat.Kind.CODE));
            BeatPlayer root = player(loops, session);
            textContaining(root, "WORKED EXAMPLE");
            textContaining(root, "15 (stop)");
            textContaining(root, "At i = 6");

            // No expected/fabricated scoring is displayed before the actual compiler executes.
            assertNull(find(root, v -> v instanceof TextView
                    && ((TextView)v).getText().toString().contains("100% match")));
            EditText predicted = (EditText) control(root, v -> v instanceof EditText);
            predicted.setText("i=1 total=1\n");
            click(root, "Let's run and see");
            assertEquals(loops.codeAsset, session.launchedAsset);
            assertEquals("i=1 total=1\n", session.launchedPrediction);
            assertEquals("", session.launchedInput);
            predicted.setText("");
            click(root, "Let's run and see");
            assertEquals("", session.launchedPrediction);

            LessonScript.Lesson input = LessonScript.lessons(false)[3];
            session.beat(findBeat(input, Beat.Kind.CODE));
            root = player(input, session);
            textContaining(root, "input 21");
            click(root, "Let's run and see");
            assertEquals("21\n", session.launchedInput);
            assertFalse(session.launchedCpp);

            LessonScript.Lesson streams = LessonScript.lessons(true)[1];
            session.beat(findBeat(streams, Beat.Kind.CODE));
            root = player(streams, session);
            textContaining(root, "input 12");
            click(root, "Let's run and see");
            assertEquals("12\n", session.launchedInput);
            assertTrue(session.launchedCpp);

            session.beat(loops.beats.length - 1);
            root = player(loops, session);
            click(root, "Show worked answer");
            textContaining(root, "without adding 4");
            click(root, "Finish");
            assertNotNull(session.result);
            assertEquals(0, session.result.total);
        });
    }

    @Test public void readingIntroDoesNotPromptForCompulsoryReflection() {
        run(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            boolean[] finished = {false};
            ReadingView reading = new ReadingView(context, false, "Introduction",
                    "Why learn algorithms? An algorithm is a precise sequence of steps.\n\nThe sequence ends when the task is complete.",
                    false, 0, offset -> {}, () -> {}, () -> finished[0] = true,
                    null, null, 0, false, new ReadingView.Responses() {
                        public boolean answered(int offset) { throw new AssertionError("Reading must not ask for a saved prediction"); }
                        public void record(int offset, String response) { throw new AssertionError("Reading must not record a prediction"); }
                    });
            measure(reading, context);
            assertNull(find(reading, v -> v instanceof android.widget.Button
                    && "Respond".contentEquals(((TextView)v).getText())));
            int steps = 0;
            while (!finished[0] && steps++ < 10) {
                View next = find(reading, v -> v instanceof android.widget.Button
                        && ("Next".contentEquals(((TextView)v).getText())
                        || "Continue".contentEquals(((TextView)v).getText())));
                assertNotNull(next);
                assertTrue(next.performClick());
            }
            assertTrue(finished[0]);
        });
    }

    private static int findBeat(LessonScript.Lesson lesson, Beat.Kind kind) {
        for (int i = 0; i < lesson.beats.length; i++) if (lesson.beats[i].kind == kind) return i;
        throw new AssertionError("Missing " + kind);
    }

    private static void run(Runnable test) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try { test.run(); } catch (Throwable t) { failure.set(t); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
    }

    private static BeatPlayer player(LessonScript.Lesson lesson, FakeSession session) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        BeatPlayer player = new BeatPlayer(context, false, lesson, lesson.id().startsWith("cpp-"), session);
        measure(player, context);
        return player;
    }

    private static void measure(View view, Context context) {
        int w = Design.dp(context, 320), h = Design.dp(context, 620);
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, w, h);
        assertEquals(w, view.getWidth());
    }

    private static class FakeSession implements BeatPlayer.Session {
        int beat;
        boolean bookmarked;
        long millis;
        BeatPlayer.Result result;
        String launchedAsset, launchedPrediction, launchedInput;
        boolean launchedCpp;
        final Map<Integer, Boolean> correct = new HashMap<>();
        final Map<Integer, Integer> first = new HashMap<>();
        final Map<Integer, String> notes = new HashMap<>();
        public int beat() { return beat; }
        public void beat(int index) { beat = index; }
        public boolean answered(int index) { return Boolean.TRUE.equals(correct.get(index)); }
        public void answered(int index, boolean right) {
            if (!first.containsKey(index)) first.put(index, right ? 1 : 0);
            correct.put(index, right);
        }
        public int firstAttempt(int index) { return first.containsKey(index) ? first.get(index) : -1; }
        public String prediction(int index) { return notes.containsKey(index) ? notes.get(index) : ""; }
        public void prediction(int index, String text) { notes.put(index, text); }
        public long activeMillis() { return millis; }
        public void addActiveMillis(long duration) { millis += duration; }
        public boolean bookmarked() { return bookmarked; }
        public void bookmarked(boolean value) { bookmarked = value; }
        public void openCompiler(String asset, boolean cpp) { }
        public void openCompiler(String asset, boolean cpp, String prediction, String sampleInput) {
            launchedAsset = asset;
            launchedCpp = cpp;
            launchedPrediction = prediction;
            launchedInput = sampleInput;
        }
        public void closed() { }
        public void finished(BeatPlayer.Result result) { this.result = result; }
    }

    private static void answer(View root, String option) {
        control(root,v -> option.contentEquals(String.valueOf(v.getContentDescription()))).performClick();
        click(root,"Check");
    }

    private static View button(View root, String text) {
        return control(root,v -> v instanceof android.widget.Button && text.contentEquals(((TextView)v).getText()));
    }

    private static void click(View root,String text) {
        View action = button(root,text);
        assertTrue(text, action.isEnabled());
        assertTrue(action.performClick());
    }

    private static void textContaining(View root, String text) {
        control(root, v -> v instanceof TextView && ((TextView)v).getText().toString().contains(text));
    }

    private static View control(View root, Predicate<View> test) {
        View result = find(root,test);
        assertNotNull("Missing lesson control",result);
        return result;
    }

    private static View find(View view,Predicate<View> test) {
        if (view.getVisibility()!=View.VISIBLE) return null;
        if (test.test(view)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){
                View result=find(group.getChildAt(i),test);
                if(result!=null)return result;
            }
        }
        return null;
    }
}
