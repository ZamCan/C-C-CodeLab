package com.zamcan.codelab;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/** Real device layout and settings regression tests. Restore user preferences and scratch on exit. */
@RunWith(AndroidJUnit4.class)
public final class ResponsiveWorkspaceSettingsTest {
    private static final String[] KEYS={"scratch_source","scratch_file","practice_source","practice_file","font","appearance_mode","appearance_accent",
            "light_theme","click_sounds","success_sound","success_motion","success_vibration"};
    private static final String TEST_SOURCE="#include <stdio.h>\nint main(void) {\n"
            +"    /* a deliberately long source line to check that the viewport never expands horizontally: "
            +"abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ */\n"
            +"    printf(\"responsive\\n\");\n    return 0;\n}\n";
    private final Instrumentation device=InstrumentationRegistry.getInstrumentation();

    @Test public void compilerStaysUsableWithImeAndRotation() {
        SharedPreferences prefs=device.getTargetContext().getSharedPreferences("academy",Context.MODE_PRIVATE);
        Map<String,?> before=new HashMap<>(prefs.getAll());
        SharedPreferences learner=activeLearnerPrefs(prefs);Map<String,?> learnerBefore=new HashMap<>(learner.getAll());
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            click(scenario,v->v.isClickable() && String.valueOf(v.getContentDescription()).startsWith("Compiler."));
            await(scenario,a->find(a.findViewById(android.R.id.content),v->v instanceof CodeEditor)!=null);
            scenario.onActivity(a->{
                CodeEditor editor=editor(a);editor.setText(TEST_SOURCE);editor.setSelection(TEST_SOURCE.length());
                checkBounds(a,editor,100);
                editor.requestFocus();
                editor.post(()->a.getSystemService(InputMethodManager.class).showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT));
            });
            if(Build.VERSION.SDK_INT>=30)await(scenario,a->ime(a));
            await(scenario,a->editorOrNull(a)!=null&&editor(a).getHeight()>=120*a.getResources().getDisplayMetrics().density);
            scenario.onActivity(a->{checkBounds(a,editor(a),120);assertEquals(TEST_SOURCE,editor(a).getText().toString());});
            hideKeyboardAndWait(scenario);
            scenario.onActivity(a->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            await(scenario,a->a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE && editorOrNull(a)!=null);
            hideKeyboardAndWait(scenario);
            await(scenario,a->(Build.VERSION.SDK_INT<30||!ime(a)) && editorOrNull(a)!=null && editor(a).getHeight()>=80*a.getResources().getDisplayMetrics().density);
            scenario.onActivity(a->{
                CodeEditor editor=editor(a);assertEquals(TEST_SOURCE,editor.getText().toString());
                checkBounds(a,editor,80);editor.requestFocus();
                editor.post(()->a.getSystemService(InputMethodManager.class).showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT));
            });
            if(Build.VERSION.SDK_INT>=30)await(scenario,a->ime(a));
            await(scenario,a->editorOrNull(a)!=null&&editor(a).getHeight()>=36*a.getResources().getDisplayMetrics().density);
            scenario.onActivity(a->{
                checkBounds(a,editor(a),36);
                assertEquals(TEST_SOURCE,editor(a).getText().toString());
            });
            hideKeyboardAndWait(scenario);
            scenario.onActivity(a->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            await(scenario,a->a.getResources().getConfiguration().orientation==Configuration.ORIENTATION_PORTRAIT && editorOrNull(a)!=null);
            scenario.onActivity(a->a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));
        }finally{restore(learner,learnerBefore);restore(prefs,before);}
    }

    @Test public void settingsControlsChangePreviewAndPersist() {
        SharedPreferences prefs=device.getTargetContext().getSharedPreferences("academy",Context.MODE_PRIVATE);
        Map<String,?> before=new HashMap<>(prefs.getAll());
        SharedPreferences learner=activeLearnerPrefs(prefs);Map<String,?> learnerBefore=new HashMap<>(learner.getAll());
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            click(scenario,v->"Settings and more".contentEquals(String.valueOf(v.getContentDescription())));
            await(scenario,a->find(a.findViewById(android.R.id.content),v->v instanceof Button && "Appearance".contentEquals(String.valueOf(v.getContentDescription())))!=null);
            scenario.onActivity(a->assertNotNull(find(a.findViewById(android.R.id.content),
                    v->v instanceof Button && "Appearance".contentEquals(String.valueOf(v.getContentDescription()))).getBackground()));
            click(scenario,v->v instanceof Button && "Appearance".contentEquals(String.valueOf(v.getContentDescription())));
            int chosen=(AppAppearance.choice(prefs)+1)%AppAppearance.COLORS.length;
            String color=AppAppearance.COLORS[chosen];
            click(scenario,v->v instanceof Button && color.contentEquals(String.valueOf(v.getContentDescription())));
            await(scenario,a->AppAppearance.choice(prefs)==chosen &&
                    find(a.findViewById(android.R.id.content),v->(color+", selected").contentEquals(String.valueOf(v.getContentDescription())))!=null);
            String mode=AppAppearance.isLight(device.getTargetContext())?"Dark":"Light";
            click(scenario,v->v instanceof RadioButton && mode.contentEquals(((TextView)v).getText()));
            await(scenario,a->mode.equals(AppAppearance.mode(prefs)) &&
                    find(a.findViewById(android.R.id.content),v->v instanceof RadioButton && ((RadioButton)v).isChecked()&& mode.contentEquals(((TextView)v).getText()))!=null);
            scenario.recreate();
            await(scenario,a->color.equals(AppAppearance.COLORS[AppAppearance.choice(prefs)]) &&
                    find(a.findViewById(android.R.id.content),v->(color+", selected").contentEquals(String.valueOf(v.getContentDescription())))!=null);
            device.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            click(scenario,v->v instanceof Button && "Sound, vibration & motion".contentEquals(String.valueOf(v.getContentDescription())));
            scenario.onActivity(a->{
                View root=a.findViewById(android.R.id.content);
                Switch sounds=(Switch)find(root,v->v instanceof Switch&&"Button click sounds".contentEquals(((Switch)v).getText()));
                Switch tone=(Switch)find(root,v->v instanceof Switch&&"Success sounds".contentEquals(((Switch)v).getText()));
                Switch motion=(Switch)find(root,v->v instanceof Switch&&"Success animation".contentEquals(((Switch)v).getText()));
                Switch vibration=(Switch)find(root,v->v instanceof Switch&&"Celebration vibration".contentEquals(((Switch)v).getText())); assertNotNull(sounds);assertNotNull(tone);assertNotNull(motion);assertNotNull(vibration);vibration.setChecked(false);
                sounds.setChecked(false);tone.setChecked(false);motion.setChecked(false);
                View preview=find(root,v->v instanceof Button&&"Preview celebration".contentEquals(((Button)v).getText()));
                assertNotNull(preview);assertFalse(preview.isSoundEffectsEnabled());preview.performClick();
                assertNotNull(find(root,v->v instanceof TextView&&"Preview: feedback effects are off".contentEquals(((TextView)v).getText())));
            });
            scenario.recreate();
            await(scenario,a->find(a.findViewById(android.R.id.content),v->v instanceof Switch&&"Success animation".contentEquals(((Switch)v).getText())&&!((Switch)v).isChecked())!=null);
            assertFalse(prefs.getBoolean("click_sounds",true));assertFalse(prefs.getBoolean("success_sound",true));assertFalse(prefs.getBoolean("success_motion",true));assertFalse(prefs.getBoolean("success_vibration",true));
            scenario.onActivity(a->{
                View root=a.findViewById(android.R.id.content);
                Switch toggle=(Switch)find(root,v->v instanceof Switch&&"Button click sounds".contentEquals(((Switch)v).getText()));
                toggle.setChecked(true);
                assertTrue(find(root,v->v instanceof Button&&"Preview button click".contentEquals(((Button)v).getText())).isSoundEffectsEnabled());
            });
        }finally{restore(learner,learnerBefore);restore(prefs,before);}
    }

    /** Actual compiled stdout drives the feedback; no model output is marked as execution. */
    @Test public void sampleRunComparesActualOutputAndPreservesScratch() {
        SharedPreferences prefs=device.getTargetContext().getSharedPreferences("academy",Context.MODE_PRIVATE);
        SharedPreferences learner=activeLearnerPrefs(prefs);Map<String,?> learnerBefore=new HashMap<>(learner.getAll());
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            await(scenario,a->find(a.findViewById(android.R.id.content),v->v.isClickable()&&String.valueOf(v.getContentDescription()).startsWith("Compiler."))!=null);
            scenario.onActivity(a->{
                try{
                    java.lang.reflect.Method launch=MainActivity.class.getDeclaredMethod("openSampleAndRun",String.class,String.class,int.class,String.class,String.class);
                    launch.setAccessible(true);
                    launch.invoke(a,"#include <stdio.h>\nint main(void){ puts(\"Answer: 10\"); return 0; }\n","main.c",-1,"Answer: 11","");
                }catch(ReflectiveOperationException e){throw new AssertionError("Sample run entry unavailable",e);}
            });
            await(scenario,a->find(a.findViewById(android.R.id.content),v->v instanceof TextView&&((TextView)v).getText().toString().contains("90% match"))!=null,120000);
            scenario.onActivity(a->{
                View root=a.findViewById(android.R.id.content);
                assertNotNull(find(root,v->v instanceof TextView&&"Answer: 10".equals(((TextView)v).getText().toString().trim())));
                assertNotNull(find(root,v->v instanceof TextView&&((TextView)v).getText().toString().contains("not a correct numeric answer")));
                assertTrue("Normal scratch was changed",java.util.Objects.equals(learnerBefore.get("scratch_source"),learner.getAll().get("scratch_source")));
            });
        }finally{restore(learner,learnerBefore);}
    }

    /** Only executes against an existing verified account. No sign-out or new session. */
    @Test public void profileShowsEmailAndResumesAccountAfterGuestMode() {
        SharedPreferences prefs=device.getTargetContext().getSharedPreferences("academy",Context.MODE_PRIVATE);
        String owner=prefs.getString("last_verified_account",null);
        org.junit.Assume.assumeTrue("Existing signed-in account required",owner!=null&&!prefs.getBoolean("guest_mode",false));
        SharedPreferences owned=device.getTargetContext().getSharedPreferences("academy_user_"+owner,Context.MODE_PRIVATE);
        boolean originalMode=prefs.getBoolean("guest_mode",false);
        Predicate<View> account=v->v.isClickable()&&"Account menu".contentEquals(String.valueOf(v.getContentDescription()));
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            await(scenario,a->find(a.findViewById(android.R.id.content),account)!=null&&!owned.getString("profile_email","").isEmpty());
            scenario.onActivity(a->{
                View root=a.findViewById(android.R.id.content), avatar=find(root,account);
                String email=owned.getString("profile_email","");
                assertNull("Full email should not appear on Home",find(root,v->v instanceof TextView&&((TextView)v).getText().toString().contains(email)));
                assertTrue("Avatar should be compact",avatar.getWidth()<=60*a.getResources().getDisplayMetrics().density);
            });
            click(scenario,account);clickPopup("Settings");
            await(scenario,a->{String email=owned.getString("profile_email","");return !email.isEmpty()&&find(a.findViewById(android.R.id.content),v->v instanceof TextView&&((TextView)v).getText().toString().contains(email))!=null;});
            device.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            click(scenario,account);clickPopup("Continue as guest");
            await(scenario,a->prefs.getBoolean("guest_mode",false)&&find(a.findViewById(android.R.id.content),account)!=null);
            assertEquals("Remembered account was not preserved",owner,prefs.getString("last_verified_account",null));
            scenario.onActivity(a->{View root=a.findViewById(android.R.id.content),avatar=find(root,account);assertNull("Guest avatar must not retain an account photo",find(avatar,v->v instanceof android.widget.ImageView));});
            click(scenario,account);clickPopup("Resume signed-in account");
            await(scenario,a->!prefs.getBoolean("guest_mode",true)&&find(a.findViewById(android.R.id.content),account)!=null);
            assertEquals("Original account was not retained",owner,prefs.getString("last_verified_account",null));
            click(scenario,account);clickPopup("Settings");
            await(scenario,a->{String email=owned.getString("profile_email","");return !email.isEmpty()&&find(a.findViewById(android.R.id.content),v->v instanceof TextView&&((TextView)v).getText().toString().contains(email))!=null;});
        }finally{prefs.edit().putBoolean("guest_mode",originalMode).commit();}
    }

    private void clickPopup(String title){
        long deadline=SystemClock.uptimeMillis()+10000;
        do{
            android.view.accessibility.AccessibilityNodeInfo root=device.getUiAutomation().getRootInActiveWindow();
            if(root!=null){
                for(android.view.accessibility.AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(title)){
                    if(title.contentEquals(String.valueOf(node.getText()))){
                        if(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))return;
                        android.view.accessibility.AccessibilityNodeInfo parent=node.getParent();
                        if(parent!=null&&parent.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))return;
                    }
                }
            }
            SystemClock.sleep(150);
        }while(SystemClock.uptimeMillis()<deadline);
        fail("Expected popup option not accessible");
    }
    private SharedPreferences activeLearnerPrefs(SharedPreferences base){
        String id=base.getString("last_verified_account",null);
        return id!=null&&!base.getBoolean("guest_mode",false)?device.getTargetContext().getSharedPreferences("academy_user_"+id,Context.MODE_PRIVATE):base;
    }

    // API 35 can restore the old IME during rotation. A single hidden frame can
    // precede the end of the hide animation and cancel the next show request.
    private static void hideKeyboardAndWait(ActivityScenario<MainActivity> scenario){
        scenario.onActivity(a->a.getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(editor(a).getWindowToken(),0));
        if(Build.VERSION.SDK_INT<30)return;
        long[] hiddenSince={-1L};
        await(scenario,a->{
            CodeEditor current=editorOrNull(a);
            WindowInsets insets=current==null?null:current.getRootWindowInsets();
            if(insets==null || insets.isVisible(WindowInsets.Type.ime())
                    || insets.getInsets(WindowInsets.Type.ime()).bottom!=0 || current.isLayoutRequested()){
                hiddenSince[0]=-1L;
                return false;
            }
            long now=SystemClock.uptimeMillis();
            if(hiddenSince[0]<0)hiddenSince[0]=now;
            return now-hiddenSince[0]>=400;
        });
    }

    private static boolean ime(MainActivity a){
        WindowInsets insets=a.findViewById(android.R.id.content).getRootWindowInsets();
        return insets!=null&&insets.isVisible(WindowInsets.Type.ime());
    }
    private static CodeEditor editorOrNull(MainActivity a){return (CodeEditor)find(a.findViewById(android.R.id.content),v->v instanceof CodeEditor);}
    private static CodeEditor editor(MainActivity a){CodeEditor e=editorOrNull(a);assertNotNull(e);return e;}
    private static void checkBounds(MainActivity a,CodeEditor editor,int minDp){
        View root=a.findViewById(android.R.id.content);
        View run=find(root,v->v instanceof Button&&"Run".contentEquals(((Button)v).getText()));
        View input=find(root,v->"Program input and build options".contentEquals(String.valueOf(v.getContentDescription())));
        Rect bounds=new Rect(),source=new Rect(),action=new Rect();
        assertTrue(root.getGlobalVisibleRect(bounds));assertTrue(editor.getGlobalVisibleRect(source));
        assertNotNull(run);assertTrue(run.getGlobalVisibleRect(action));assertNotNull(input);assertTrue(input.getGlobalVisibleRect(new Rect()));
        assertTrue("Editor wider than viewport",source.left>=bounds.left&&source.right<=bounds.right&&editor.getWidth()<=bounds.width());
        assertTrue("Run action outside viewport",action.left>=bounds.left&&action.right<=bounds.right&&action.height()==run.getHeight());
        assertTrue("Editor too short: "+source.height(),source.height()>=minDp*a.getResources().getDisplayMetrics().density);
    }
    private static void click(ActivityScenario<MainActivity> scenario,Predicate<View> condition){
        await(scenario,a->find(a.findViewById(android.R.id.content),condition)!=null);
        scenario.onActivity(a->assertTrue(find(a.findViewById(android.R.id.content),condition).performClick()));
    }
    private static void await(ActivityScenario<MainActivity> scenario,Predicate<MainActivity> condition){await(scenario,condition,15000);}
    private static void await(ActivityScenario<MainActivity> scenario,Predicate<MainActivity> condition,long timeoutMillis){
        long deadline=SystemClock.uptimeMillis()+timeoutMillis;AtomicBoolean found=new AtomicBoolean();
        do{
            try{scenario.onActivity(a->found.set(a.hasWindowFocus()&&condition.test(a)));}catch(IllegalStateException transition){found.set(false);}
            if(found.get())return;SystemClock.sleep(150);
        }while(SystemClock.uptimeMillis()<deadline);
        StringBuilder state=new StringBuilder("Timed out waiting for expected device screen");
        scenario.onActivity(a->{
            View root=a.findViewById(android.R.id.content);
            CodeEditor current=editorOrNull(a);
            state.append(" focus=").append(a.hasWindowFocus()).append(" viewport=")
                    .append(root.getWidth()).append('x').append(root.getHeight())
                    .append(" density=").append(a.getResources().getDisplayMetrics().density);
            if(Build.VERSION.SDK_INT>=30 && root.getRootWindowInsets()!=null)
                state.append(" imeBottom=").append(root.getRootWindowInsets().getInsets(WindowInsets.Type.ime()).bottom);
            if(current!=null){
                state.append(" editor=").append(current.getWidth()).append('x').append(current.getHeight());
                for(View child=current;child.getParent() instanceof ViewGroup;){
                    ViewGroup parent=(ViewGroup)child.getParent();
                    state.append(" in ").append(parent.getClass().getSimpleName()).append(':').append(parent.getHeight());
                    for(int i=0;i<parent.getChildCount();i++){
                        View sibling=parent.getChildAt(i);
                        if(sibling!=child && sibling.getVisibility()==View.VISIBLE)
                            state.append(" +").append(sibling.getClass().getSimpleName()).append(':').append(sibling.getHeight());
                    }
                    if(parent==root)break;
                    child=parent;
                }
            }
        });
        fail(state.toString());
    }
    private static View find(View v,Predicate<View> condition){
        if(!v.isShown())return null;
        if(condition.test(v))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View match=find(g.getChildAt(i),condition);if(match!=null)return match;}}
        return null;
    }
    private static void restore(SharedPreferences prefs,Map<String,?> before){
        SharedPreferences.Editor edit=prefs.edit();
        for(String k:KEYS){
            Object v=before.get(k);
            if(v==null)edit.remove(k);else if(v instanceof String)edit.putString(k,(String)v);
            else if(v instanceof Integer)edit.putInt(k,(Integer)v);else if(v instanceof Boolean)edit.putBoolean(k,(Boolean)v);
        }
        edit.commit();
    }
}
