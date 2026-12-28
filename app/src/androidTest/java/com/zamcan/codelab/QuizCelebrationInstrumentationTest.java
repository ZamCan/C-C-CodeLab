package com.zamcan.codelab;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

/** Real lesson/quiz completion without changing the signed-in learner's or guest's progress. */
@RunWith(AndroidJUnit4.class)
public class QuizCelebrationInstrumentationTest {
    private static Object read(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static void write(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static void isolatedCompletion(MainActivity activity, LearningStore progress,
            SharedPreferences preferences, LessonScript.Lesson[] lessons, BeatPlayer.Result result) {
        String[] fields={"progress","preferences","learningSync","cpp"};
        Object[] previous=new Object[fields.length];
        for(int i=0;i<fields.length;i++) previous[i]=read(activity,fields[i]);
        try {
            write(activity,"progress",progress);
            write(activity,"preferences",preferences);
            write(activity,"learningSync",null); // No real account sync from an instrumented learner.
            write(activity,"cpp",false);
            Method complete=MainActivity.class.getDeclaredMethod("completeLesson",
                    int.class,LessonScript.Lesson[].class,BeatPlayer.Result.class);
            complete.setAccessible(true);
            complete.invoke(activity,0,lessons,result);
        } catch(InvocationTargetException error) {
            throw new AssertionError("The real completion callback failed",error.getCause());
        } catch(ReflectiveOperationException error) {
            throw new AssertionError(error);
        } finally {
            for(int i=0;i<fields.length;i++) write(activity,fields[i],previous[i]);
        }
    }

    private static final class QuizSession implements BeatPlayer.Session {
        private final Set<Integer> answered=new HashSet<>();
        private final Map<Integer,Integer> first=new HashMap<>();
        private final Map<Integer,String> predictions=new HashMap<>();
        int page, finishes;
        long active;
        boolean bookmark;
        java.util.function.Consumer<BeatPlayer.Result> completion;
        @Override public int beat(){return page;}
        @Override public void beat(int position){page=position;}
        @Override public boolean answered(int position){return answered.contains(position);}
        @Override public void answered(int position,boolean correct){
            if(!first.containsKey(position)) first.put(position,correct?1:0);
            if(correct) answered.add(position);
        }
        @Override public int[] order(int position,int count){
            int[] ids=new int[count];for(int i=0;i<count;i++)ids[i]=i;return ids;
        }
        @Override public int firstAttempt(int position){return first.getOrDefault(position,-1);}
        @Override public String prediction(int position){return predictions.getOrDefault(position,"");}
        @Override public void prediction(int position,String value){predictions.put(position,value);}
        @Override public long activeMillis(){return active;}
        @Override public void addActiveMillis(long duration){active+=duration;}
        @Override public boolean bookmarked(){return bookmark;}
        @Override public void bookmarked(boolean value){bookmark=value;}
        @Override public void openCompiler(String asset,boolean cpp){fail("Unexpected compiler launch");}
        @Override public void closed(){fail("Unexpected lesson close");}
        @Override public void finished(BeatPlayer.Result result){
            assertTrue("At least one real scored checkpoint is required",result.total>0);
            assertEquals(result.total,result.correct);
            finishes++;
            completion.accept(result);
        }
    }

    private static void finishByAnswering(MainActivity activity, LessonScript.Lesson lesson,QuizSession session) {
        BeatPlayer player=new BeatPlayer(activity,false,lesson,false,session);
        activity.setContentView(player);
        int priorFinishes=session.finishes;
        int steps=0;
        while(session.finishes==priorFinishes && steps++<lesson.beats.length*3+6) {
            int i=(Integer)read(player,"index");
            Beat beat=lesson.beats[i];
            if(beat.scored()&&!session.answered(i)){
                View[] options=(View[])read(player,"optionViews");
                assertNotNull(options);
                assertTrue(options[beat.answer].performClick());
            }
            Button next=(Button)read(player,"next");
            assertTrue("The actual Next/Check button must be available at beat "+i,next.isEnabled());
            assertTrue(next.performClick());
        }
        assertEquals(priorFinishes+1,session.finishes);
    }

    @Test public void realFirstCompletionCelebratesOnceWithoutWritingRealProgress() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String id=UUID.randomUUID().toString();
        String prefName="quiz_feedback_test_"+id;
        String database=LearnerDatabaseNames.forVerifiedUser(id);
        LearningStore progress=new LearningStore(context,id);
        SharedPreferences preferences=context.getSharedPreferences(prefName,Context.MODE_PRIVATE);
        LessonScript.Lesson[] lessons=LessonScript.lessons(false);
        QuizSession session=new QuizSession();
        CopyOnWriteArrayList<LearningFeedback.DispatchEvent> celebrations=new CopyOnWriteArrayList<>();
        CountDownLatch first=new CountDownLatch(1);
        LearningFeedback.setDispatchObserverForTesting(event->{
            if(event.celebration){celebrations.add(event);first.countDown();}
        });
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(activity->{
                assertFalse(progress.completed("c-foundation","0"));
                session.completion=result->isolatedCompletion(activity,progress,preferences,lessons,result);
                finishByAnswering(activity,lessons[0],session);
                assertTrue(progress.completed("c-foundation","0"));
            });
            assertTrue("First completion dispatched no celebration",first.await(8,TimeUnit.SECONDS));
            assertEquals(1,celebrations.size());
            SharedPreferences settings=context.getSharedPreferences("academy",Context.MODE_PRIVATE);
            LearningFeedback.DispatchEvent firstEvent=celebrations.get(0);
            assertEquals(settings.getBoolean("success_sound",true),firstEvent.soundEnabled);
            assertEquals(settings.getBoolean("success_motion",true),firstEvent.motionEnabled);
            assertEquals(settings.getBoolean(LearningFeedback.PREF_HAPTICS,true),firstEvent.hapticsEnabled);
            assertFalse(firstEvent.soundAttempted&&!firstEvent.soundEnabled);
            assertFalse(firstEvent.hapticsAttempted&&!firstEvent.hapticsEnabled);
            assertEquals(firstEvent.motionEnabled&&ValueAnimator.areAnimatorsEnabled(),firstEvent.motionStarted);
            if(firstEvent.motionStarted) {
                assertTrue("Celebration must have visible motion",firstEvent.alpha<1f);
                assertTrue(firstEvent.scaleX<.98f);
                assertTrue(firstEvent.translationY>0f);
            }
            scenario.onActivity(activity->{
                session.completion=result->isolatedCompletion(activity,progress,preferences,lessons,result);
                finishByAnswering(activity,lessons[0],session);
                assertTrue(progress.completed("c-foundation","0"));
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals("Reopening and finishing an already-completed topic must not replay the celebration",
                    1,celebrations.size());
        } finally {
            LearningFeedback.setDispatchObserverForTesting(null);
            progress.close();
            context.deleteSharedPreferences(prefName);
            context.deleteDatabase(database);
        }
    }

    @Test public void threeFeedbackChannelsAreIndependent() throws Exception {
        CopyOnWriteArrayList<LearningFeedback.DispatchEvent> events=new CopyOnWriteArrayList<>();
        CountDownLatch finished=new CountDownLatch(4);
        AtomicBoolean soundAllowed=new AtomicBoolean(), hapticsAllowed=new AtomicBoolean();
        LearningFeedback.setDispatchObserverForTesting(event->{events.add(event);finished.countDown();});
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(activity->{
                LinearLayout host=new LinearLayout(activity);
                host.setOrientation(LinearLayout.VERTICAL);
                TextView[] cues=new TextView[4];
                for(int i=0;i<cues.length;i++){
                    cues[i]=new TextView(activity);cues[i].setText("Isolated feedback test "+i);
                    host.addView(cues[i],new LinearLayout.LayoutParams(-1,-2));
                }
                activity.setContentView(host);
                soundAllowed.set(LearningFeedback.soundAvailable(activity,true));
                hapticsAllowed.set(LearningFeedback.hapticsAvailable(activity,cues[2],true));
                LearningFeedback.celebrate(activity,cues[0],true,false,false);
                LearningFeedback.celebrate(activity,cues[1],false,true,false);
                LearningFeedback.celebrate(activity,cues[2],false,false,true);
                LearningFeedback.celebrate(activity,cues[3],false,false,false);
            });
            assertTrue("Not all mounted test views dispatched",finished.await(8,TimeUnit.SECONDS));
            assertEquals(4,events.size());
            // The independent preference flags are not device capability claims.
            assertEquals(soundAllowed.get(),events.get(0).soundAttempted);
            assertTrue(events.get(0).soundEnabled);assertFalse(events.get(0).motionStarted);assertFalse(events.get(0).hapticsAttempted);
            assertFalse(events.get(1).soundAttempted);assertFalse(events.get(1).hapticsAttempted);
            assertEquals(ValueAnimator.areAnimatorsEnabled(),events.get(1).motionStarted);
            if(events.get(1).motionStarted)assertTrue(events.get(1).alpha<1f);
            assertEquals(hapticsAllowed.get(),events.get(2).hapticsAttempted);
            assertTrue(events.get(2).hapticsEnabled);assertFalse(events.get(2).soundAttempted);assertFalse(events.get(2).motionStarted);
            assertFalse(events.get(3).soundAttempted);assertFalse(events.get(3).hapticsAttempted);assertFalse(events.get(3).motionStarted);
        } finally {
            LearningFeedback.setDispatchObserverForTesting(null);
        }
    }
}
