package com.zamcan.codelab;

/** Device and preference gates for optional feedback; no preference overrides. */
final class FeedbackPolicy {
    private FeedbackPolicy() {}

    static boolean soundAllowed(boolean enabled, boolean audibleRinger,
                                boolean mediaAudible, boolean interruptionsAllowed) {
        return enabled && audibleRinger && mediaAudible && interruptionsAllowed;
    }

    static boolean hapticsAllowed(boolean enabled, boolean notSilent, boolean viewHaptics,
                                  boolean systemHaptics, boolean hasVibrator,
                                  boolean interruptionsAllowed) {
        return enabled && notSilent && viewHaptics && systemHaptics
                && hasVibrator && interruptionsAllowed;
    }
}