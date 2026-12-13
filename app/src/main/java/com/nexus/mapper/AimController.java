package com.nexus.mapper;

/**
 * Maquina de estados da mira (botao Vista), sem nenhuma dependencia do Android para poder ser testada.
 *
 * Como funciona: o primeiro movimento do mouse pousa um dedo virtual (id 0) no centro da Vista e os
 * movimentos seguintes arrastam esse dedo. Quando o dedo chega ao raio maximo, ele e levantado e pousado
 * de novo no centro. A versao anterior descartava o movimento do evento que cruzava o raio; aqui o trecho
 * ate a borda e injetado, o dedo e reposicionado e o EXCEDENTE continua a partir do centro, entao a soma
 * dos movimentos injetados e sempre igual a soma dos movimentos recebidos (ver AimControllerTest).
 */
final class AimController {
    interface Sink {
        void down(int id, float x, float y);
        void move(int id, float x, float y);
        void up(int id);
    }

    static final int POINTER_ID = 0;
    private static final int MAX_REANCHORS_PER_EVENT = 8;

    private final Sink sink;
    private final VistaMath.State st = new VistaMath.State();
    private final float[] mv = new float[2];
    private boolean on;
    private float ax, ay, cx, cy, r = 1f;
    private int reanchors;

    AimController(Sink sink) { this.sink = sink; }

    boolean active() { return on; }

    /** Quantas vezes o dedo foi reposicionado desde o inicio (usado em diagnostico/teste). */
    int reanchorCount() { return reanchors; }

    /** Define centro e raio (em pixels). Vale a partir do proximo toque virtual. */
    void setAnchor(float centerX, float centerY, float radius) {
        cx = centerX; cy = centerY; r = Math.max(1f, radius);
    }

    /** Recebe o movimento relativo do mouse (dx, dy ja somados, em pixels brutos). */
    void onDelta(float dx, float dy, VistaMath.Params p) {
        if (!on) {
            ax = cx; ay = cy;
            sink.down(POINTER_ID, ax, ay);
            on = true;
            st.reset();
        }
        VistaMath.step(st, dx, dy, p, mv);
        float mx = mv[0], my = mv[1];
        int guard = 0;
        while (true) {
            float tx = ax + mx, ty = ay + my;
            float dist = (float) Math.hypot(tx - cx, ty - cy);
            if (dist <= r || guard >= MAX_REANCHORS_PER_EVENT) {
                if (dist > r) {                       // excedente absurdo: prende na borda
                    float k = r / dist;
                    tx = cx + (tx - cx) * k; ty = cy + (ty - cy) * k;
                }
                ax = tx; ay = ty;
                sink.move(POINTER_ID, ax, ay);
                return;
            }
            // Atravessou a borda: injeta o trecho ate a borda, reposiciona o dedo e segue com o que sobrou.
            float k = r / dist;
            float bx = cx + (tx - cx) * k, by = cy + (ty - cy) * k;
            sink.move(POINTER_ID, bx, by);
            sink.up(POINTER_ID);
            sink.down(POINTER_ID, cx, cy);
            reanchors++;
            mx = tx - bx; my = ty - by;
            ax = cx; ay = cy;
            guard++;
        }
    }

    /** Levanta o dedo virtual (ociosidade, solta a seta, perda de foco, fim do servico). */
    void stop() {
        if (on) { sink.up(POINTER_ID); on = false; }
    }
}
