package com.zamcan.codelab;

import org.junit.Test;
import static org.junit.Assert.*;

public class FeedbackPolicyTest {
    @Test public void successSoundRespectsEveryIndependentGate() {
        assertTrue(FeedbackPolicy.soundAllowed(true,true,true,true));
        assertFalse(FeedbackPolicy.soundAllowed(false,true,true,true));
        assertFalse(FeedbackPolicy.soundAllowed(true,false,true,true));
        assertFalse(FeedbackPolicy.soundAllowed(true,true,false,true));
        assertFalse(FeedbackPolicy.soundAllowed(true,true,true,false));
    }

    @Test public void vibrationRespectsEveryIndependentGate() {
        assertTrue(FeedbackPolicy.hapticsAllowed(true,true,true,true,true,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(false,true,true,true,true,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(true,false,true,true,true,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(true,true,false,true,true,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(true,true,true,false,true,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(true,true,true,true,false,true));
        assertFalse(FeedbackPolicy.hapticsAllowed(true,true,true,true,true,false));
    }
}