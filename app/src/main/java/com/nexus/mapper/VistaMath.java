package com.nexus.mapper;

/** Conta da camera (botao Vista): sensibilidade X/Y, inversao, aceleracao, suavizacao e ganho. */
public final class VistaMath {
    public static final float BASE = 1.2f;

    public static final class Params {
        public float sx = 50f, sy = 50f, smooth = 0f, accel = 0f, gain = 1f;
        public boolean invY = false;
    }

    public static final class State {
        float fx, fy;
        public void reset() { fx = 0f; fy = 0f; }
    }

    private VistaMath() { }

    private static float cl(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    /** Garante que os valores ficam dentro dos limites suportados. */
    public static Params clamp(Params p) {
        p.sx = cl(p.sx, 1f, 100f);
        p.sy = cl(p.sy, 1f, 100f);
        p.smooth = cl(p.smooth, 0f, 90f);
        p.accel = cl(p.accel, 0f, 100f);
        p.gain = cl(p.gain, 0.1f, 5f);
        return p;
    }

    /** Converte o movimento bruto do mouse (dx, dy) em movimento da camera (aloca um array novo). */
    public static float[] step(State s, float dx, float dy, Params p) {
        float[] out = new float[2];
        step(s, dx, dy, p, out);
        return out;
    }

    /** Mesma conta, mas escreve em 'out' (2 posicoes) para nao alocar memoria a cada evento do mouse. */
    public static void step(State s, float dx, float dy, Params p, float[] out) {
        float speed = (float) Math.hypot(dx, dy);
        float a = 1f + (p.accel / 100f) * Math.min(speed / 12f, 2f);
        float ox = dx * (p.sx / 50f) * p.gain * a * BASE;
        float oy = dy * (p.sy / 50f) * p.gain * a * BASE * (p.invY ? -1f : 1f);
        if (p.smooth > 0f) {
            float k = 1f - 0.9f * (p.smooth / 100f);
            s.fx += (ox - s.fx) * k;
            s.fy += (oy - s.fy) * k;
            out[0] = s.fx; out[1] = s.fy;
            return;
        }
        out[0] = ox; out[1] = oy;
    }
}
