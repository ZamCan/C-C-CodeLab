package com.zamcan.codelab;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Exercise the packaged bank and real persistence without touching a learner's profile. */
@RunWith(AndroidJUnit4.class)
public class MixedPracticeTest {
    private static void findChoices(View view, AcademicBook.Unit unit, java.util.List<Button> choices) {
        if (view instanceof Button button && java.util.Arrays.asList(unit.options).contains(button.getText().toString()))
            choices.add(button);
        if (view instanceof ViewGroup group)
            for (int i = 0; i < group.getChildCount(); i++) findChoices(group.getChildAt(i), unit, choices);
    }

    @Test public void bookRendersSavedOrderAndGradesByAnswerId() {
        var instrumentation = InstrumentationRegistry.getInstrumentation();
        Context base = instrumentation.getTargetContext();
        SharedPreferences prefs = base.getSharedPreferences("book-order-test", Context.MODE_PRIVATE);
        Context isolated = new ContextWrapper(base) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) { return prefs; }
        };
        var unit = AcademicBook.find("problem-analysis");
        try {
            prefs.edit().clear().putString("book:" + unit.id + ":order-v1", "2,1,0")
                    .putBoolean("success_sound", false).putBoolean("success_motion", false)
                    .putBoolean(LearningFeedback.PREF_HAPTICS, false).apply();
            instrumentation.runOnMainSync(() -> {
                for (boolean cpp : new boolean[]{false, true}) {
                    var view = new BookCompanionView(isolated, true, cpp, () -> {}, (a,b,c,d) -> {}, unit.id);
                    var choices = new java.util.ArrayList<Button>();
                    findChoices(view, unit, choices);
                    assertEquals(3, choices.size());
                    var group = (ViewGroup) choices.get(0).getParent();
                    var reason = (TextView) group.getChildAt(group.getChildCount() - 1);
                    for (int i = 0; i < choices.size(); i++) {
                        int id = 2 - i;
                        assertEquals(unit.options[id], choices.get(i).getText().toString());
                        choices.get(i).performClick();
                        assertEquals((id == unit.correct ? "Correct. " : "Review: ") + unit.quizFeedback,
                                reason.getText().toString());
                    }
                }
            });
        } finally {
            prefs.edit().clear().apply();
        }
    }

    private JSONArray record(SharedPreferences prefs) throws JSONException {
        return new JSONArray(prefs.getString(MixedPractice.KEY, "[]"));
    }

    @Test public void resumeBeforeAndAfterGradingCountsEachAnswerOnce() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        JSONObject bank = new JSONObject(AssetText.read(context, "mixed-practice.json"));
        assertEquals(80, bank.getJSONArray("items").length());
        SharedPreferences prefs = context.getSharedPreferences("mixed-practice-test", Context.MODE_PRIVATE);
        try {
            prefs.edit().clear().putString(MixedPractice.KEY, "[broken").apply();
            MixedPractice round = new MixedPractice(bank, prefs);
            for (int step = 0; step < 5; step++) {
                JSONArray saved = record(prefs);
                assertEquals(step, saved.getInt(1));
                assertFalse(saved.getBoolean(4));
                int id = saved.getJSONArray(0).getInt(step);
                int correct = bank.getJSONArray("items").getJSONArray(id).getInt(2);
                int answer = step == 0 ? (correct + 1) % 4 : correct;
                int[] order = ChoiceOrder.restore(saved.getString(5), 4);
                assertNotNull(order);
                for (int i = 0; i < order.length; i++) if (order[i] == answer) round.select(i);
                assertEquals(answer, record(prefs).getInt(3));
                round = new MixedPractice(bank, prefs);
                round.check();
                JSONArray graded = record(prefs);
                assertEquals(saved.getString(5), graded.getString(5));
                assertEquals(step, graded.getInt(2));
                assertTrue(graded.getBoolean(4));
                round = new MixedPractice(bank, prefs);
                round.check();
                assertEquals(graded.toString(), record(prefs).toString());
                round.advance();
            }
            assertEquals(5, record(prefs).getInt(1));
            assertEquals(4, record(prefs).getInt(2));
        } finally {
            prefs.edit().clear().apply();
        }
    }
}
