package com.zamcan.codelab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;

/** A short, ungraded practice set. Store only the current round, never the answer text. */
final class MixedPractice {
    static final String KEY = "mixed-practice-v1";
    private final SharedPreferences prefs;
    private final JSONArray bank;
    private final int width;
    private int[] items;
    private int position, score, selection;
    private boolean checked;
    private int[] order;

    static int[] order(SharedPreferences prefs, String key, int count) {
        String name = key + ":order-v1";
        int[] saved = ChoiceOrder.restore(prefs.getString(name, null), count);
        if (saved != null) return saved;
        int[] fresh = ChoiceOrder.shuffled(count);
        prefs.edit().putString(name, ChoiceOrder.encode(fresh)).apply();
        return fresh;
    }

    static void open(Activity activity, SharedPreferences prefs) {
        try {
            JSONObject file = new JSONObject(AssetText.read(activity, "mixed-practice.json"));
            new MixedPractice(file, prefs).show(activity);
        } catch (IOException | JSONException e) {
            Toast.makeText(activity, "Practice could not load.", Toast.LENGTH_LONG).show();
        }
    }

    MixedPractice(JSONObject file, SharedPreferences prefs) throws JSONException {
        this.prefs = prefs;
        bank = file.getJSONArray("items");
        width = file.getInt("perTopic");
        if (!restore()) start();
    }

    private boolean restore() {
        try {
            JSONArray saved = new JSONArray(prefs.getString(KEY, "[]"));
            if (saved.length() != 6) return false;
            JSONArray ids = saved.getJSONArray(0);
            items = new int[5];
            if (ids.length() != items.length) return false;
            boolean[] used = new boolean[bank.length()/width];
            for (int i = 0; i < items.length; i++) {
                int id = ids.getInt(i);
                if (id < 0 || id >= bank.length() || used[id/width]) return false;
                used[id/width] = true;
                items[i] = id;
            }
            position = saved.getInt(1);
            score = saved.getInt(2);
            selection = saved.getInt(3);
            checked = saved.getBoolean(4);
            order = ChoiceOrder.restore(saved.getString(5), 4);
            return order != null && position >= 0 && position <= items.length && score >= 0
                    && (position < items.length || (!checked && selection == -1))
                    && score <= position + (checked ? 1 : 0)
                    && selection >= (checked ? 0 : -1) && selection < 4;
        } catch (JSONException invalid) {
            return false;
        }
    }

    private void save() {
        JSONArray ids = new JSONArray();
        for (int item : items) ids.put(item);
        JSONArray record = new JSONArray().put(ids).put(position).put(score)
                .put(selection).put(checked).put(ChoiceOrder.encode(order));
        prefs.edit().putString(KEY, record.toString()).apply();
    }

    private void start() {
        items = ChoiceOrder.draw(bank.length()/width, width, items);
        score = position = 0;
        resetAnswer();
    }

    private void resetAnswer() {
        order = ChoiceOrder.shuffled(4);
        selection = -1;
        checked = false;
        save();
    }

    void select(int slot) {
        if (checked || position >= items.length) return;
        selection = order[slot];
        save();
    }

    void check() {
        if (selection < 0 || checked || position >= items.length) return;
        checked = true;
        if (selection == bank.optJSONArray(items[position]).optInt(2)) score++;
        save();
    }

    void advance() {
        if (!checked || position >= items.length) return;
        position++;
        resetAnswer();
    }

    private void show(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity);
        if (position == items.length) {
            dialog.setTitle("Practice complete").setMessage(score + " of 5 correct")
                    .setPositiveButton("New round", (d, w) -> { start(); show(activity); })
                    .setNegativeButton("Done", null).show();
            return;
        }
        JSONArray item = bank.optJSONArray(items[position]);
        int right = item.optInt(2);
        dialog.setTitle("Mixed practice  ·  " + (position + 1) + " / 5")
                .setNegativeButton("Save and close", null);
        if (checked) {
            String result = selection == right ? "Correct" : "Review";
            dialog.setMessage(result + "\n\n" + item.optString(0) + "\n\nYour answer: "
                    + item.optJSONArray(1).optString(selection) + "\n\n" + item.optString(3))
                    .setPositiveButton(position == 4 ? "Finish" : "Next", (d, w) -> {
                        advance();
                        show(activity);
                    }).show();
            return;
        }
        String[] options = new String[4];
        int current = -1;
        for (int i = 0; i < 4; i++) {
            options[i] = item.optJSONArray(1).optString(order[i]);
            if (order[i] == selection) current = i;
        }
        TextView question = new TextView(activity);
        int pad = Math.round(20 * activity.getResources().getDisplayMetrics().density);
        question.setPadding(pad, pad, pad, pad / 2);
        question.setTextSize(17);
        question.setText("Mixed practice  ·  " + (position + 1) + " / 5\n\n" + item.optString(0));
        AlertDialog quiz = dialog.setCustomTitle(question)
                .setSingleChoiceItems(options, current, (d, i) -> {
                    select(i);
                    ((AlertDialog)d).getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                }).setPositiveButton("Check", (d, w) -> {
                    check();
                    show(activity);
                }).show();
        quiz.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(selection >= 0);
    }
}
