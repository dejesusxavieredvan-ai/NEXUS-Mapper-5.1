package com.nexus.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DelayPolicyTest {
    @Test public void zeroMeansNoArtificialDelay() {
        assertEquals(0, DelayPolicy.activationMs(true, 0));
        assertEquals(0, DelayPolicy.activationMs(false, 250));
    }

    @Test public void clampKeepsValueInsideConfiguredLimit() {
        assertEquals(0, DelayPolicy.clamp(-5, 1000));
        assertEquals(1000, DelayPolicy.clamp(5000, 1000));
        assertEquals(120, DelayPolicy.clamp(120, 1000));
        assertEquals(5000, DelayPolicy.clamp(9999, 99999));
    }

    @Test public void repeatUsesDefaultWhenOffOrZero() {
        assertEquals(DelayPolicy.DEFAULT_REPEAT_MS, DelayPolicy.repeatMs(false, 30));
        assertEquals(DelayPolicy.DEFAULT_REPEAT_MS, DelayPolicy.repeatMs(true, 0));
        assertEquals(30, DelayPolicy.repeatMs(true, 30));
    }

    @Test public void holdFollowsKeyWhenOff() {
        assertEquals(0, DelayPolicy.holdMs(false, 80));
        assertEquals(80, DelayPolicy.holdMs(true, 80));
    }

    @Test public void debounceBlocksOnlyInsideWindow() {
        assertFalse(DelayPolicy.blocked(0, 1000, 50));
        assertTrue(DelayPolicy.blocked(1000, 1030, 50));
        assertFalse(DelayPolicy.blocked(1000, 1050, 50));
        assertFalse(DelayPolicy.blocked(1000, 1010, 0));
    }
}
