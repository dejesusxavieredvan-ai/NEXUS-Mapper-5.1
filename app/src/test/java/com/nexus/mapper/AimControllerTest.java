package com.nexus.mapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AimControllerTest {
    /** Registra o que seria injetado e soma o deslocamento real do dedo virtual. */
    static final class Rec implements AimController.Sink {
        int downs, ups, moves;
        boolean down;
        float x, y;          // posicao atual do dedo
        double sumX, sumY;   // deslocamento total injetado (so conta movimentos com o dedo pousado)
        float maxDist;       // maior distancia ao centro vista pelo jogo
        float cx, cy;

        public void down(int id, float px, float py) { downs++; down = true; x = px; y = py; }
        public void move(int id, float px, float py) {
            moves++;
            if (!down) throw new AssertionError("move sem dedo pousado");
            sumX += px - x; sumY += py - y; x = px; y = py;
            maxDist = Math.max(maxDist, (float) Math.hypot(x - cx, y - cy));
        }
        public void up(int id) { ups++; if (!down) throw new AssertionError("up sem dedo"); down = false; }
    }

    private static VistaMath.Params neutral() { return new VistaMath.Params(); }

    @Test public void firstMovePlacesFingerAtCenter() {
        Rec r = new Rec(); r.cx = 100; r.cy = 100;
        AimController a = new AimController(r); a.setAnchor(100, 100, 50);
        a.onDelta(1, 0, neutral());
        assertEquals(1, r.downs); assertTrue(a.active());
    }

    @Test public void totalInjectedEqualsTotalInputAcrossManyWraps() {
        Rec r = new Rec(); r.cx = 500; r.cy = 300;
        AimController a = new AimController(r); a.setAnchor(500, 300, 60);
        VistaMath.Params p = neutral();
        double expX = 0, expY = 0;
        float[] o = new float[2]; VistaMath.State s = new VistaMath.State();
        // movimento circular longo, deltas pequenos, cruza a borda muitas vezes
        for (int i = 0; i < 5000; i++) {
            float dx = (float) (7 * Math.cos(i * 0.01) + 3), dy = (float) (5 * Math.sin(i * 0.013) + 1);
            a.onDelta(dx, dy, p);
            VistaMath.step(s, dx, dy, p, o); expX += o[0]; expY += o[1];
        }
        assertTrue("deveria ter reposicionado varias vezes", a.reanchorCount() > 10);
        // Conservacao: o deslocamento injetado (trecho ate a borda + excedente depois do re-pouso)
        // tem que ser igual ao movimento calculado pela matematica da Vista, evento a evento.
        assertEquals("soma X injetada x esperada", expX, r.sumX, 0.05);
        assertEquals("soma Y injetada x esperada", expY, r.sumY, 0.05);
        assertEquals(r.downs, r.ups + 1);
        assertTrue(r.maxDist <= 60.01f);
    }

    @Test public void largeSingleDeltaNeverLeavesRadiusAndDoesNotLoop() {
        Rec r = new Rec(); r.cx = 0; r.cy = 0;
        AimController a = new AimController(r); a.setAnchor(0, 0, 30);
        a.onDelta(100000f, -100000f, neutral());
        assertTrue(r.maxDist <= 30.01f);
        assertTrue(a.reanchorCount() <= 8);
    }

    @Test public void stopLiftsFingerOnce() {
        Rec r = new Rec(); r.cx = 10; r.cy = 10;
        AimController a = new AimController(r); a.setAnchor(10, 10, 20);
        a.onDelta(2, 2, neutral());
        a.stop(); a.stop();
        assertEquals(1, r.ups); assertFalse(a.active()); assertFalse(r.down);
    }

    @Test public void thousandsOfCaptureReleaseCyclesDoNotDrift() {
        Rec r = new Rec(); r.cx = 700; r.cy = 400;
        AimController a = new AimController(r); a.setAnchor(700, 400, 80);
        VistaMath.Params p = neutral();
        float first = -1;
        for (int cycle = 0; cycle < 5000; cycle++) {
            a.onDelta(4, 0, p);                    // mesmo gesto em todos os ciclos
            if (cycle == 0) first = r.x - 700;
            else assertEquals("deslocamento do 1o movimento mudou no ciclo " + cycle, first, r.x - 700, 1e-3);
            a.stop();                              // solta a seta
        }
        assertEquals(r.downs, r.ups);
        assertFalse(r.down);
    }

    @Test public void smoothingStateSurvivesWrapButResetsAfterIdle() {
        Rec r = new Rec(); r.cx = 0; r.cy = 0;
        AimController a = new AimController(r); a.setAnchor(0, 0, 10);
        VistaMath.Params p = neutral(); p.smooth = 50f;
        a.onDelta(30, 0, p);                        // cruza o raio no meio de um gesto suavizado
        assertTrue(a.reanchorCount() >= 1);
        a.stop();
        a.onDelta(0, 0, p);                         // novo gesto: sem sobra do anterior
        assertEquals(0.0, r.x - 0, 1e-4);
    }
}
