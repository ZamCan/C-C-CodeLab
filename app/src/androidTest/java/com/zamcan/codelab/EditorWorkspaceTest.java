package com.zamcan.codelab;

import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.View;
import android.view.Choreographer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Real Android home navigation, keyboard typing and accepting a completion in the scratch editor. */
@RunWith(AndroidJUnit4.class)
public final class EditorWorkspaceTest {
    @Test public void disconnectedSessionCheckPreservesLocalAccess() {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        android.net.ConnectivityManager connectivity=context.getSystemService(android.net.ConnectivityManager.class);
        org.junit.Assume.assumeTrue("Requires an offline device",connectivity.getActiveNetwork()==null);
        AtomicBoolean unavailable=new AtomicBoolean();
        CodeLabAccount.shared(context).verify(new CodeLabAccount.Result() {
            @Override public void authenticated(String id){fail("Offline identity cannot authorize cloud access");}
            @Override public void unauthenticated(String reason){fail("Network loss must not expire a local account");}
            @Override public void unavailable(String reason){unavailable.set(true);}
        });
        assertTrue("Offline verification must finish without scheduling a remote lookup",unavailable.get());
    }

    @Test public void systemBackReturnsFromCoursesToHome() {
        Instrumentation device = InstrumentationRegistry.getInstrumentation();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            Predicate<View> learn = view -> view.isClickable()
                    && String.valueOf(view.getContentDescription()).startsWith("Learn C/C++.");
            awaitVisible(scenario, learn);
            scenario.onActivity(activity -> assertTrue(
                    find(activity.findViewById(android.R.id.content), learn).performClick()));
            awaitVisible(scenario, view -> view instanceof android.widget.TextView
                    && "C foundations".contentEquals(((android.widget.TextView)view).getText()));
            device.waitForIdleSync();
            device.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            awaitVisible(scenario, learn);
        }
    }

    @Test public void homeOpensBothLearningTracks() throws IOException {
        Instrumentation device = InstrumentationRegistry.getInstrumentation();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            Predicate<View> learn = view -> view.isClickable()
                    && String.valueOf(view.getContentDescription()).startsWith("Learn C/C++.");
            awaitVisible(scenario, learn);
            scenario.onActivity(activity -> assertTrue(find(activity.findViewById(android.R.id.content), learn).performClick()));
            for (String track : new String[]{"C foundations", "C++ foundations"}) {
                awaitVisible(scenario, view -> view instanceof android.widget.TextView
                        && track.contentEquals(((android.widget.TextView)view).getText()));
            }
            capture(device, "courses");
            Predicate<View> practice = view -> view instanceof Button && "Practice".contentEquals(((Button)view).getText());
            scenario.onActivity(activity -> {
                View root=activity.findViewById(android.R.id.content);
                View tab=find(root,practice);
                android.graphics.Rect bounds=new android.graphics.Rect();
                assertTrue(tab.getGlobalVisibleRect(bounds));
                assertEquals(tab.getHeight(),bounds.height());
                assertTrue(tab.performClick());
            });
            awaitVisible(scenario, view -> practice.test(view) && view.isSelected());
            capture(device, "practice");
            scenario.onActivity(activity -> {
                View root=activity.findViewById(android.R.id.content);
                assertNotNull(find(root,v -> "Search courses and labs".contentEquals(String.valueOf(v.getContentDescription()))));
                assertTrue(find(root,v -> String.valueOf(v.getContentDescription()).startsWith("Achievements.")).performClick());
                int total=LessonScript.lessons(activity.getSharedPreferences("academy", Context.MODE_PRIVATE)
                        .getBoolean("cpp",false)).length;
                assertNotNull(find(root,v -> v instanceof android.widget.TextView
                        && ((android.widget.TextView)v).getText().toString().endsWith(" / "+total)));
            });
        }
    }

    @Test public void homeOpensCompilerAndCompletesPrintf() throws IOException {
        Instrumentation device = InstrumentationRegistry.getInstrumentation();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            Predicate<View> compilerTile = view -> view.isClickable()
                    && String.valueOf(view.getContentDescription()).startsWith("Compiler.");
            awaitVisible(scenario, compilerTile);
            capture(device, "home");
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertTrue(find(root, compilerTile).performClick());
                CodeEditor editor = (CodeEditor)find(root, view -> view instanceof CodeEditor);
                assertNotNull(editor);
                editor.setText("");
                assertTrue(editor.requestFocusFromTouch());
            });

            device.waitForIdleSync();
            scenario.onActivity(activity -> {
                CodeEditor editor = (CodeEditor)find(activity.findViewById(android.R.id.content), view -> view instanceof CodeEditor);
                android.view.inputmethod.InputConnection keyboard = editor.onCreateInputConnection(new android.view.inputmethod.EditorInfo());
                assertNotNull(keyboard);
                assertTrue(keyboard.commitText("pri", 1));
                assertEquals("pri", editor.getText().toString());
            });
            Predicate<View> printf = view -> view instanceof Button
                    && "Insert printf".contentEquals(String.valueOf(view.getContentDescription()));
            awaitVisible(scenario, printf);
            capture(device, "editor");
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertTrue(find(root, printf).performClick());
                CodeEditor editor = (CodeEditor)find(root, view -> view instanceof CodeEditor);
                assertEquals("printf", editor.getText().toString());
                assertEquals(6, editor.getSelectionStart());
            });
        }
    }

    private static void awaitVisible(ActivityScenario<MainActivity> scenario, Predicate<View> match) {
        long deadline = SystemClock.uptimeMillis() + 10000;
        AtomicBoolean visible = new AtomicBoolean();
        do {
            scenario.onActivity(activity -> visible.set(activity.hasWindowFocus()
                    && find(activity.findViewById(android.R.id.content), match) != null));
            if (visible.get()) return;
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Expected editor workspace control to be visible");
    }

    private static View find(View view, Predicate<View> match) {
        if (!view.isShown()) return null;
        if (match.test(view)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View candidate = find(group.getChildAt(i), match);
                if (candidate != null) return candidate;
            }
        }
        return null;
    }

    private static void capture(Instrumentation device, String name) throws IOException {
        // The view hierarchy changes before the window compositor presents the frame.
        CountDownLatch presented=new CountDownLatch(1);
        device.runOnMainSync(() -> {
            Choreographer frames=Choreographer.getInstance();
            frames.postFrameCallback(first -> frames.postFrameCallback(second ->
                    frames.postFrameCallback(third -> presented.countDown())));
        });
        try {
            assertTrue("Timed out waiting for "+name, presented.await(5,TimeUnit.SECONDS));
        } catch(InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while capturing "+name,interrupted);
        }
        device.waitForIdleSync();
        Bitmap bitmap = device.getUiAutomation().takeScreenshot();
        assertNotNull("Emulator screenshot unavailable", bitmap);
        Context app = device.getTargetContext();
        File external = app.getExternalFilesDir(null);
        assertNotNull(external);
        File directory = new File(external, "ui-smoke");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try {
            try (OutputStream file = new FileOutputStream(new File(directory, name + ".png"))) {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, file));
            }
            // connectedDebugAndroidTest can uninstall the app before Actions pulls the PNGs.
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name + ".png");
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CodeLabTest");
                Uri output = app.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                assertNotNull(output);
                try (OutputStream image = app.getContentResolver().openOutputStream(output)) {
                    assertNotNull(image);
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, image));
                }
            }
        } finally {
            bitmap.recycle();
        }
    }
}
