package com.nexus.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VistaMathTest {
    private static float[] run(VistaMath.Params p, float dx, float dy) {
        return VistaMath.step(new VistaMath.State(), dx, dy, p);
    }

    @Test public void defaultIsNeutralTimesBase() {
        float[] o = run(new VistaMath.Params(), 10f, 5f);
        assertEquals(10f * VistaMath.BASE, o[0], 0.001f);
        assertEquals(5f * VistaMath.BASE, o[1], 0.001f);
    }

    @Test public void xAndYAreIndependent() {
        VistaMath.Params p = new VistaMath.Params();
        p.sx = 100f; p.sy = 25f;
        float[] o = run(p, 10f, 10f);
        assertEquals(2f * 10f * VistaMath.BASE, o[0], 0.001f);
        assertEquals(0.5f * 10f * VistaMath.BASE, o[1], 0.001f);
    }

    @Test public void invertYFlipsOnlyVertical() {
        VistaMath.Params p = new VistaMath.Params();
        p.invY = true;
        float[] o = run(p, 4f, 4f);
        assertTrue(o[0] > 0f);
        assertTrue(o[1] < 0f);
    }

    @Test public void accelerationIncreasesFastMovement() {
        VistaMath.Params p = new VistaMath.Params();
        p.accel = 100f;
        float[] slow = run(p, 1f, 0f);
        float[] fast = run(p, 24f, 0f);
        assertTrue(fast[0] / 24f > slow[0] / 1f);
    }

    @Test public void smoothingDelaysTheResponse() {
        VistaMath.Params p = new VistaMath.Params();
        p.smooth = 80f;
        VistaMath.State s = new VistaMath.State();
        float first = VistaMath.step(s, 10f, 0f, p)[0];
        float second = VistaMath.step(s, 10f, 0f, p)[0];
        assertTrue(first < 10f * VistaMath.BASE);
        assertTrue(second > first);
    }

    @Test public void clampRejectsOutOfRangeValues() {
        VistaMath.Params p = new VistaMath.Params();
        p.sx = 500f; p.sy = -3f; p.smooth = 200f; p.accel = -1f; p.gain = 99f;
        VistaMath.clamp(p);
        assertEquals(100f, p.sx, 0f);
        assertEquals(1f, p.sy, 0f);
        assertEquals(90f, p.smooth, 0f);
        assertEquals(0f, p.accel, 0f);
        assertEquals(5f, p.gain, 0f);
    }
}
