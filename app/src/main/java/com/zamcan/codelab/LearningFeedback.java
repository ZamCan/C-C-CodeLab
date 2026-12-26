package com.zamcan.codelab;

import android.animation.ValueAnimator;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;

/**
 * Audible and tactile feedback for a newly answered checkpoint or first completion.
 * Respects app preferences, phone media volume, silent mode, DND and touch vibration settings.
 */
public final class LearningFeedback {
    public static final String PREF_HAPTICS = "success_vibration";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // Package-private instrumentation seam. No listener or data collection in normal use.
    interface DispatchObserver { void dispatched(DispatchEvent event); }
    static final class DispatchEvent {
        final boolean celebration,soundEnabled,motionEnabled,hapticsEnabled;
        final boolean soundAttempted,motionStarted,hapticsAttempted;
        final float alpha,scaleX,translationY;
        DispatchEvent(boolean celebration,boolean soundEnabled,boolean motionEnabled,boolean hapticsEnabled,
                boolean soundAttempted,boolean motionStarted,boolean hapticsAttempted,float alpha,float scaleX,float translationY){
            this.celebration=celebration;this.soundEnabled=soundEnabled;this.motionEnabled=motionEnabled;
            this.hapticsEnabled=hapticsEnabled;this.soundAttempted=soundAttempted;
            this.motionStarted=motionStarted;this.hapticsAttempted=hapticsAttempted;this.alpha=alpha;this.scaleX=scaleX;this.translationY=translationY;
        }
    }
    private static volatile DispatchObserver dispatchObserverForTesting;
    static void setDispatchObserverForTesting(DispatchObserver observer){dispatchObserverForTesting=observer;}

    private LearningFeedback() {}

    public static void configureClicks(View view, boolean enabled) {
        view.setSoundEffectsEnabled(enabled);
        if(view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++) configureClicks(group.getChildAt(i),enabled);
        }
    }

    /** Compatible with older visual/audio callers that haven't opted into vibration. */
    public static void success(Context context, View feedback, boolean sound, boolean motion) {
        success(context,feedback,sound,motion,false);
    }

    /** One positive response; do not call when merely displaying a saved correct answer. */
    public static void success(Context context, View feedback, boolean sound, boolean motion, boolean haptics) {
        dispatch(context,feedback,sound,motion,haptics,false);
    }

    /** Distinct celebration for a genuinely completed topic, lesson or explicitly requested preview. */
    public static void celebrate(Context context, View feedback, boolean sound, boolean motion, boolean haptics) {
        dispatch(context,feedback,sound,motion,haptics,true);
    }

    private static void dispatch(Context context, View feedback, boolean sound, boolean motion,
                                 boolean haptics, boolean celebration) {
        if(feedback==null) return;
        // Post after the correct/complete state is mounted. Never play a cue from a detached result.
        feedback.post(()->{
            if(!feedback.isAttachedToWindow() || !feedback.isShown()) return;
            boolean motionStarted=motion && ValueAnimator.areAnimatorsEnabled();
            if(motionStarted) {
                feedback.animate().cancel();
                feedback.setAlpha(celebration?.45f:.55f);
                feedback.setScaleX(celebration?.94f:.98f);
                feedback.setScaleY(celebration?.94f:.98f);
                if(celebration) feedback.setTranslationY(10f*feedback.getResources().getDisplayMetrics().density);
            }
            float startingAlpha=feedback.getAlpha(),startingScale=feedback.getScaleX(),
                    startingTranslation=feedback.getTranslationY();
            if(motionStarted) {
                android.view.ViewPropertyAnimator transition=feedback.animate().alpha(1f).scaleX(1f).scaleY(1f)
                        .setDuration(celebration?480:260);
                if(celebration) transition.translationY(0f).setInterpolator(new android.view.animation.DecelerateInterpolator());
                transition.start();
            }
            boolean soundAttempted=soundAvailable(context,sound);
            boolean hapticsAttempted=hapticsAvailable(context,feedback,haptics);
            if(soundAttempted) playTone(context,celebration);
            if(hapticsAttempted) vibrate(context,feedback,celebration);
            DispatchObserver observer=dispatchObserverForTesting;
            if(observer!=null) observer.dispatched(new DispatchEvent(celebration,sound,motion,haptics,
                    soundAttempted,motionStarted,hapticsAttempted,startingAlpha,startingScale,startingTranslation));
        });
    }

    private static boolean interruptionsAllowed(Context context) {
        NotificationManager notification=context.getSystemService(NotificationManager.class);
        if(notification==null) return false;
        try {
            // Learning feedback is optional. Do not sidestep any active DND filter.
            return notification.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL;
        } catch(RuntimeException unavailable) {
            return false;
        }
    }

    public static boolean soundAvailable(Context context, boolean enabled) {
        if(!enabled) return false;
        try {
            AudioManager audio=context.getSystemService(AudioManager.class);
            return audio!=null && FeedbackPolicy.soundAllowed(true,
                    audio.getRingerMode()==AudioManager.RINGER_MODE_NORMAL,
                    !audio.isStreamMute(AudioManager.STREAM_MUSIC)
                            && audio.getStreamVolume(AudioManager.STREAM_MUSIC)>0,
                    interruptionsAllowed(context));
        } catch(RuntimeException unavailable) {
            return false;
        }
    }

    private static int systemHaptics(Context context) {
        // -1 means unknown: semantic View haptics may still decide, but a waveform may not.
        try {
            return Settings.System.getInt(context.getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,-1);
        } catch(RuntimeException unavailable) {
            return -1;
        }
    }

    @SuppressWarnings("deprecation")
    private static Vibrator deviceVibrator(Context context) {
        if(Build.VERSION.SDK_INT>=31) {
            VibratorManager manager=context.getSystemService(VibratorManager.class);
            if(manager!=null) return manager.getDefaultVibrator();
        }
        return context.getSystemService(Vibrator.class);
    }

    public static boolean hapticsAvailable(Context context, View view, boolean enabled) {
        if(!enabled || view==null) return false;
        try {
            AudioManager audio=context.getSystemService(AudioManager.class);
            Vibrator vibrator=deviceVibrator(context);
            return audio!=null && FeedbackPolicy.hapticsAllowed(true,
                    audio.getRingerMode()!=AudioManager.RINGER_MODE_SILENT,
                    view.isHapticFeedbackEnabled(), systemHaptics(context)!=0,
                    vibrator!=null && vibrator.hasVibrator(),interruptionsAllowed(context));
        } catch(RuntimeException unavailable) {
            return false;
        }
    }

    private static void playTone(Context context, boolean celebration) {
        // Media volume is user-adjustable on all modern phones; STREAM_SYSTEM is often inaudible.
        final ToneGenerator tone;
        try {
            tone=new ToneGenerator(AudioManager.STREAM_MUSIC,65);
        } catch(RuntimeException unavailable) {
            return;
        }
        try {
            tone.startTone(ToneGenerator.TONE_PROP_ACK,150);
            if(celebration) MAIN.postDelayed(()->{
                try {
                    if(soundAvailable(context,true)) tone.startTone(ToneGenerator.TONE_PROP_BEEP2,170);
                } catch(RuntimeException ignored) {
                    // The first cue or no cue is fine; always release the tone resource.
                }
            },190);
        } catch(RuntimeException unavailable) {
            // Never interrupt learning because a cue is unavailable.
        } finally {
            MAIN.postDelayed(()->{
                try { tone.release(); } catch(RuntimeException ignored) {}
            },celebration?480:240);
        }
    }

    @SuppressWarnings("deprecation")
    private static void vibrate(Context context,View view,boolean celebration) {
        // A short two-pulse waveform distinguishes completion from an ordinary correct answer.
        // Only use it when the system touch-vibration switch is explicitly enabled.
        if(celebration && systemHaptics(context)==1) {
            try {
                Vibrator vibrator=deviceVibrator(context);
                if(vibrator!=null && vibrator.hasVibrator()) {
                    AudioAttributes touch=new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
                    vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0,55,45,95},-1),touch);
                    return;
                }
            } catch(RuntimeException ignored) {
                // Fall back to the platform's semantic confirmation if a waveform is unavailable.
            }
        }
        try {
            int semantic=Build.VERSION.SDK_INT>=30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
            if(!view.performHapticFeedback(semantic) && semantic!=HapticFeedbackConstants.LONG_PRESS)
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } catch(RuntimeException ignored) {
            // No ignore-global-setting flags: the framework controls touch-feedback consent.
        }
    }
}