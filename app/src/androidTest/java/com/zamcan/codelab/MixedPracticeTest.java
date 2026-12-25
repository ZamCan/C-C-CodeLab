package com.zamcan.codelab;

import android.content.Context;
import android.content.SharedPreferences;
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
