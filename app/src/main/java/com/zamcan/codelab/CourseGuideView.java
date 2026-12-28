package com.zamcan.codelab;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

/** Compact academic study cards. Content wraps within the viewport, including trace-table cells. */
final class CourseGuideView {
    private CourseGuideView() {}

    static View preview(Context context, boolean light, CourseGuide guide) {
        LinearLayout card = card(context, light);
        label(card, light, "LEARNING OBJECTIVE");
        text(card, guide.objective, 16, Design.ink(light), true, 8);
        label(card, light, "METHOD AT A GLANCE");
        for (int i = 0; i < guide.flow.length; i++) {
            LinearLayout step = new LinearLayout(context);
            step.setGravity(Gravity.CENTER_VERTICAL);
            step.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
            step.setBackground(Design.outlined(context, Design.surfaceHigh(light), 10, Design.line(light)));
            TextView number = Design.text(context, Integer.toString(i + 1), 13, Design.accent(context,light), true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(Design.fill(context, Design.accentSoft(context,light), 16));
            step.addView(number, new LinearLayout.LayoutParams(dp(context, 30), dp(context, 30)));
            TextView description = Design.text(context, guide.flow[i], 14, Design.ink(light), true);
            description.setPadding(dp(context, 10), 0, 0, 0);
            step.addView(description, new LinearLayout.LayoutParams(0, -2, 1));
            card.addView(step, new LinearLayout.LayoutParams(-1, -2));
            if (i < guide.flow.length - 1) {
                TextView arrow = Design.text(context, "\u2193", 18, Design.accent(context,light), true);
                arrow.setGravity(Gravity.CENTER);
                arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                card.addView(arrow, new LinearLayout.LayoutParams(-1, dp(context, 22)));
            }
        }
        return card;
    }

    static View workedTrace(Context context, boolean light, CourseGuide guide) {
        LinearLayout card = card(context, light);
        label(card, light, "WORKED EXAMPLE");
        text(card, "Follow the actual example, one state at a time.", 14, Design.muted(light), false, 10);
        tableRow(card, light, guide.headers, true, 0);
        for (int i = 0; i < guide.rows.length; i++)
            tableRow(card, light, guide.rows[i], false, i);
        TextView key = Design.text(context, "Key reasoning", 12, Design.accent(context,light), true);
        key.setPadding(0, dp(context, 12), 0, dp(context, 5));
        card.addView(key);
        text(card, guide.takeaway, 14, Design.ink(light), false, 0);
        return card;
    }

    private static void tableRow(LinearLayout card, boolean light, String[] cells, boolean header, int index) {
        Context context = card.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setBaselineAligned(false);
        row.setBackgroundColor(header ? Design.accentSoft(context,light)
                : index % 2 == 0 ? Design.surfaceHigh(light) : Design.surface(light));
        for (int i = 0; i < cells.length; i++) {
            TextView label = Design.text(context, cells[i], header ? 12 : 13,
                    header ? Design.ink(light) : (i == 0 ? Design.accent(context,light) : Design.ink(light)), header || i == 0);
            label.setPadding(dp(context, 7), dp(context, 8), dp(context, 7), dp(context, 8));
            label.setMinWidth(0);
            label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);
            float weight = cells.length == 2 ? (i == 0 ? .9f : 1.6f) : i == 0 ? .9f : 1.15f;
            row.addView(label, new LinearLayout.LayoutParams(0, -2, weight));
        }
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    static View exam(Context context, boolean light, CourseGuide guide) {
        LinearLayout card = card(context, light);
        label(card, light, "EXAM PRACTICE \u00B7 OPTIONAL");
        text(card, guide.examPrompt, 16, Design.ink(light), true, 10);
        text(card, "Try it on paper, then reveal the worked marking guide. No answer is required to finish the lesson.",
                13, Design.muted(light), false, 12);
        TextView solution = Design.text(context, "", 14, Design.ink(light), false);
        solution.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10));
        solution.setBackground(Design.outlined(context, Design.surfaceHigh(light), 12, Design.line(light)));
        solution.setVisibility(View.GONE);
        solution.setText("Worked answer / marking guide\n\n" + guide.solution);
        solution.setTextIsSelectable(true);
        Button reveal = Design.ghost(context, light, "Show worked answer");
        reveal.setMinWidth(0);
        reveal.setOnClickListener(v -> {
            boolean show = solution.getVisibility() != View.VISIBLE;
            solution.setVisibility(show ? View.VISIBLE : View.GONE);
            reveal.setText(show ? "Hide worked answer" : "Show worked answer");
        });
        addSpaced(card, reveal, 10);
        addSpaced(card, solution, 8);
        return card;
    }

    private static LinearLayout card(Context context, boolean light) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14));
        card.setBackground(Design.outlined(context, Design.surface(light), 14, Design.line(light)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(context, 8);
        params.bottomMargin = dp(context, 14);
        card.setLayoutParams(params);
        return card;
    }

    private static void label(LinearLayout card, boolean light, String label) {
        TextView view = Design.eyebrow(card.getContext(), label, Design.accent(card.getContext(),light));
        view.setPadding(0, 0, 0, dp(card.getContext(), 6));
        card.addView(view, new LinearLayout.LayoutParams(-1, -2));
    }

    private static void text(LinearLayout card, String value, float size, int color, boolean medium, int bottom) {
        TextView view = Design.text(card.getContext(), value, size, color, medium);
        view.setPadding(0, 0, 0, dp(card.getContext(), bottom));
        card.addView(view, new LinearLayout.LayoutParams(-1, -2));
    }

    private static void addSpaced(LinearLayout card, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(card.getContext(), top);
        card.addView(view, params);
    }

    private static int dp(Context context, int n) { return Design.dp(context, n); }
}
