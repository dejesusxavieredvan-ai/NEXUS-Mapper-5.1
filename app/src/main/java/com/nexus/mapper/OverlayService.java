package com.nexus.mapper;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import rikka.shizuku.Shizuku;
import java.util.ArrayList;

public class OverlayService extends Service {
    static boolean running = false;
    private WindowManager wm;
    private final Injector inj = new Injector();
    private final ArrayList<Btn> btns = new ArrayList<>();
    private float mx = 1, my = 1;
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    private final ArrayList<View> tviews = new ArrayList<>();
    private LinearLayout bubble;
    private TextView bt, bSusp, bView, bShow;
    private WindowManager.LayoutParams bp;
    private View capture, editor;
    private boolean suspended = false;
    private boolean vis = true, viewOn = true;
    private Btn awaitTarget;

    static class Btn {
        String l = "", k = "", t = "tap", ku = "W", kd = "S", kl = "A", kr = "D";
        float x, y, s = 44, tx = Float.NaN, ty = Float.NaN;
        boolean v, held, turbo, su, sd, sl, sr;
        Runnable loop;
        JSONObject dl, vs;                       // atrasos e Vista (guardados como vieram)
        boolean actOn, repOn, holdOn, debOn;
        boolean lookHold;                        // Vista: true = segurar a tecla inverte a seta enquanto estiver apertada
        int actMs, repMs, holdMs, debMs;
        long lastAct;
        VistaMath.Params vp = new VistaMath.Params();

        void readExtras(JSONObject j) {
            dl = j.optJSONObject("dl");
            vs = j.optJSONObject("vs");
            if (dl != null) {
                JSONObject a = dl.optJSONObject("act"), r = dl.optJSONObject("rep"), h = dl.optJSONObject("hold"), d = dl.optJSONObject("deb");
                if (a != null) { actOn = a.optBoolean("on"); actMs = a.optInt("ms"); }
                if (r != null) { repOn = r.optBoolean("on"); repMs = r.optInt("ms"); }
                if (h != null) { holdOn = h.optBoolean("on"); holdMs = h.optInt("ms"); }
                if (d != null) { debOn = d.optBoolean("on"); debMs = d.optInt("ms"); }
            }
            if (vs != null) {
                vp.sx = (float) vs.optDouble("sx", 50); vp.sy = (float) vs.optDouble("sy", 50);
                vp.smooth = (float) vs.optDouble("smooth", 0); vp.accel = (float) vs.optDouble("accel", 0);
                vp.gain = (float) vs.optDouble("gain", 1); vp.invY = vs.optBoolean("invY", false);
                VistaMath.clamp(vp);
                lookHold = "hold".equals(vs.optString("mode", "click"));
            }
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private int[] scrCache;

    /** Tamanho real da tela em pixels. Fica em cache (antes era recalculado a cada evento do mouse). */
    private int[] scr() {
        int[] c = scrCache;
        if (c == null) {
            DisplayMetrics d = new DisplayMetrics();
            ((DisplayManager) getSystemService(Context.DISPLAY_SERVICE)).getDisplay(0).getRealMetrics(d);
            c = scrCache = new int[]{d.widthPixels, d.heightPixels};
        }
        return c;
    }

    @Override public void onConfigurationChanged(Configuration cfg) {
        super.onConfigurationChanged(cfg);
        scrCache = null;                                   // rotacao / mudanca de tamanho
        if (capture != null) { removeTouch(); addTouch(); capture.invalidate(); }
    }

    /** Adiciona uma camada sobre o jogo sem derrubar o app se o Android recusar (permissao revogada etc.). */
    private boolean addWin(View v, WindowManager.LayoutParams lp) {
        try { wm.addView(v, lp); return true; }
        catch (Throwable t) {
            toast("Nao consegui abrir a camada sobre o jogo (" + t.getClass().getSimpleName() + "). Confira a permissao de sobreposicao.");
            return false;
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

    @Override
    public int onStartCommand(Intent in, int f, int id) {
        if (running) return START_NOT_STICKY;
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("nx", "NEXUS", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "nx").setContentTitle("NEXUS Mapper ativo")
                .setSmallIcon(android.R.drawable.ic_menu_manage).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        try {
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                toast("Ative o Shizuku e permita o NEXUS."); stopSelf(); return START_NOT_STICKY;
            }
        } catch (Throwable t) { toast("Shizuku indisponivel"); stopSelf(); return START_NOT_STICKY; }
        if (!inj.init()) { toast("Nao consegui ligar a injecao de toques (Android bloqueou)."); stopSelf(); return START_NOT_STICKY; }
        running = true;
        load();
        if (!addBubble()) { running = false; stopSelf(); return START_NOT_STICKY; }
        addCapture();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        removeCapture();
        try { if (editor != null) wm.removeView(editor); } catch (Throwable t) { }
        try { if (bubble != null) wm.removeView(bubble); } catch (Throwable t) { }
        running = false;
        super.onDestroy();
    }

    // ---- mapa ----
    private void load() {
        btns.clear();
        try {
            JSONObject o = new JSONObject(getSharedPreferences("nx", 0).getString("map", "{}"));
            mx = (float) o.optDouble("mx", 1); my = (float) o.optDouble("my", 1);
            vis = o.optBoolean("vis", true);
            JSONArray a = o.optJSONArray("b");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Btn b = new Btn();
                b.l = j.optString("l"); b.k = j.optString("k");
                b.x = (float) j.optDouble("x"); b.y = (float) j.optDouble("y"); b.s = (float) j.optDouble("s", 44);
                b.t = j.optString("t", "tap"); b.ku = j.optString("ku", "W"); b.kd = j.optString("kd", "S");
                b.kl = j.optString("kl", "A"); b.kr = j.optString("kr", "D"); b.v = j.optBoolean("v", false);
                if (j.has("tx")) { b.tx = (float) j.optDouble("tx"); b.ty = (float) j.optDouble("ty"); }
                b.readExtras(j);
                btns.add(b);
            }
        } catch (Exception e) { toast("Nao consegui ler o mapa de teclas salvo (" + e.getClass().getSimpleName() + ")."); }
    }

    private void persist() {
        try {
            JSONObject o = new JSONObject(getSharedPreferences("nx", 0).getString("map", "{}"));
            JSONArray a = new JSONArray();
            for (Btn b : btns) {
                JSONObject j = new JSONObject();
                j.put("l", b.l); j.put("k", b.k); j.put("x", b.x); j.put("y", b.y); j.put("s", b.s);
                j.put("t", b.t); j.put("ku", b.ku); j.put("kd", b.kd); j.put("kl", b.kl); j.put("kr", b.kr); j.put("v", b.v);
                if (!Float.isNaN(b.tx)) { j.put("tx", b.tx); j.put("ty", b.ty); }
                if (b.dl != null) j.put("dl", b.dl);
                if (b.vs != null) j.put("vs", b.vs);
                a.put(j);
            }
            o.put("b", a);
            android.content.SharedPreferences sp = getSharedPreferences("nx", 0);
            sp.edit().putString("map", o.toString()).putLong("rev", sp.getLong("rev", 0) + 1).apply();
        } catch (Exception e) { toast("Nao consegui salvar as teclas (" + e.getClass().getSimpleName() + ")."); }
    }

    static String keyName(int k) {
        if (k >= KeyEvent.KEYCODE_A && k <= KeyEvent.KEYCODE_Z) return String.valueOf((char) ('A' + k - KeyEvent.KEYCODE_A));
        if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) return String.valueOf((char) ('0' + k - KeyEvent.KEYCODE_0));
        if (k >= KeyEvent.KEYCODE_F1 && k <= KeyEvent.KEYCODE_F12) return "F" + (1 + k - KeyEvent.KEYCODE_F1);
        switch (k) {
            case KeyEvent.KEYCODE_SPACE: return "Espaço";
            case KeyEvent.KEYCODE_SHIFT_LEFT: case KeyEvent.KEYCODE_SHIFT_RIGHT: return "Shift";
            case KeyEvent.KEYCODE_CTRL_LEFT: case KeyEvent.KEYCODE_CTRL_RIGHT: return "Ctrl";
            case KeyEvent.KEYCODE_ALT_LEFT: case KeyEvent.KEYCODE_ALT_RIGHT: return "Alt";
            case KeyEvent.KEYCODE_TAB: return "Tab";
            case KeyEvent.KEYCODE_ESCAPE: return "Esc";
            case KeyEvent.KEYCODE_ENTER: return "Enter";
            case KeyEvent.KEYCODE_DEL: return "Backspace";
            case KeyEvent.KEYCODE_CAPS_LOCK: return "Caps";
            case KeyEvent.KEYCODE_DPAD_UP: return "↑";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "↓";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "←";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "→";
        }
        return null;
    }

    // ---- bolinha flutuante ----
    private TextView tv(String t, int color, float radiusDp) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextColor(0xFFFFFFFF); v.setTextSize(14); v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp)); g.setStroke(dp(1), 0xFFFFFFFF);
        v.setBackground(g);
        return v;
    }

    private void paintBubble(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(23)); g.setStroke(dp(2), 0xFFFFFFFF);
        bt.setBackground(g);
    }

    private boolean addBubble() {
        bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bt = tv("N", 0xCC8B5CF6, 23);
        bt.setTextSize(18);
        bubble.addView(bt, new LinearLayout.LayoutParams(dp(46), dp(46)));
        final LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setVisibility(View.GONE);
        TextView be = tv("✎ Editar teclas", 0xDD1E1033, 12);
        bSusp = tv("⏸ Suspender", 0xDD1E1033, 12);
        bView = tv("🖱 Soltar seta", 0xDD1E1033, 12);
        bShow = tv(vis ? "👁 Ocultar teclas" : "👁 Mostrar teclas", 0xDD1E1033, 12);
        TextView bc = tv("✕ Fechar", 0xDD1E1033, 12);
        for (TextView v : new TextView[]{be, bView, bShow, bSusp, bc}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(40));
            lp.topMargin = dp(4);
            menu.addView(v, lp);
        }
        bubble.addView(menu);
        be.setOnClickListener(v -> { menu.setVisibility(View.GONE); startEdit(); });
        bSusp.setOnClickListener(v -> { menu.setVisibility(View.GONE); toggleSuspend(); });
        bc.setOnClickListener(v -> stopSelf());
        bView.setOnClickListener(v -> { menu.setVisibility(View.GONE); setView(!viewOn); });
        bShow.setOnClickListener(v -> {
            menu.setVisibility(View.GONE);
            vis = !vis; saveVis();
            bShow.setText(vis ? "👁 Ocultar teclas" : "👁 Mostrar teclas");
            if (capture != null) { capture.invalidate(); removeTouch(); addTouch(); }
        });
        bp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bp.gravity = Gravity.TOP | Gravity.START; bp.x = dp(8); bp.y = dp(110);
        bt.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy; boolean mv;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN: sx = e.getRawX(); sy = e.getRawY(); ox = bp.x; oy = bp.y; mv = false; return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) mv = true;
                        if (mv) { bp.x = ox + (int) dx; bp.y = oy + (int) dy; wm.updateViewLayout(bubble, bp); }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (!mv) menu.setVisibility(menu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                        return true;
                }
                return false;
            }
        });
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        return addWin(bubble, bp);
    }

    private void toggleSuspend() {
        suspended = !suspended;
        if (suspended) { removeCapture(); bt.setText("⏸"); paintBubble(0xCCEF4444); bSusp.setText("▶ Retomar"); }
        else { addCapture(); bt.setText("N"); paintBubble(0xCC8B5CF6); bSusp.setText("⏸ Suspender"); }
    }

    // ---- captura de teclado e mouse (modo jogo) ----
    private void addCapture() {
        if (capture != null) return;
        capture = new Cap(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        if (!addWin(capture, p)) { capture = null; return; }
        capture.requestFocus();
        addTouch();
    }

    private void removeCapture() {
        removeTouch();
        if (capture == null) return;
        try { wm.removeView(capture); } catch (Throwable t) { }
        capture = null;
    }

    private void drawBtns(Canvas c, Paint p, int alpha) {
        int[] s = scr();
        for (Btn b : btns) {
            float cx = b.x / 100f * s[0], cy = b.y / 100f * s[1], r = dp(b.s) * 0.55f;
            p.setStyle(Paint.Style.FILL); p.setColor(0x8B5CF6); p.setAlpha(alpha);
            p.setColor(((alpha & 0xFF) << 24) | 0x8B5CF6);
            c.drawCircle(cx, cy, r, p);
            p.setColor(((Math.min(255, alpha + 80)) << 24) | 0xFFFFFF);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f));
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(dp(10));
            c.drawText(b.t.equals("stick") ? b.ku + b.kl + b.kd + b.kr : b.t.equals("look") ? "VISTA" : b.k, cx, cy + dp(4), p);
        }
    }

    static final String[] KEYS_K = {"W", "A", "S", "D", "Q", "E", "R", "F", "G", "C", "V", "X", "Z", "B", "Espaço", "Shift", "Ctrl", "Alt", "Tab", "1", "2", "3", "4", "5", "↑", "↓", "←", "→"};
    static final String[] KEYS_M = {"Mouse Esq", "Mouse Dir", "Mouse Meio", "Mouse Lat 1", "Mouse Lat 2", "Scroll ↑", "Scroll ↓"};

    private void dlg(String title, String[] items, android.content.DialogInterface.OnClickListener l) {
        AlertDialog d = new AlertDialog.Builder(new ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault_Dialog_Alert))
                .setTitle(title).setItems(items, l).create();
        d.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        try { d.show(); } catch (Throwable t) { toast("Nao consegui abrir o menu (" + t.getClass().getSimpleName() + ")."); }
    }

    private void chooseType(final Btn b) {
        final String[] it = {"Tecla ou botão do mouse", "Alternar (liga/desliga)", "Turbo (repete)", "Joystick (WASD)",
                "Vista (prende/solta a seta)", "Botão na tela (toque)", "Remover botão"};
        dlg("O que esse botão faz?", it, (d, w) -> {
            if (w == 6) { btns.remove(b); }
            else if (w <= 2) { b.t = w == 0 ? "tap" : w == 1 ? "toggle" : "turbo"; if (b.k.equals("?") || b.k.equals("(toque)")) b.k = "?"; chooseKey(b, false); }
            else if (w == 3) { b.t = "stick"; b.k = ""; }
            else if (w == 4) { b.t = "look"; b.k = "?"; chooseKey(b, true); }
            else { b.v = true; b.t = "tap"; b.k = "(toque)"; awaitTarget = b; toast("Toque onde fica o botão do jogo (alvo)"); }
            if (editor != null) editor.invalidate();
        });
    }

    private void chooseKey(final Btn b, final boolean kbOnly) {
        ArrayList<String> l = new ArrayList<>();
        if (kbOnly) l.add("(sem tecla: seta sempre presa)");
        for (String k : KEYS_K) l.add(k);
        if (!kbOnly) for (String k : KEYS_M) l.add(k);
        final String[] it = l.toArray(new String[0]);
        dlg(kbOnly ? "Tecla que prende/solta a seta" : "Qual tecla ou botão?", it, (d, w) -> {
            b.k = (kbOnly && w == 0) ? "Mouse Mover" : it[w];
            if (editor != null) editor.invalidate();
        });
    }

    /** Configuracao individual do item selecionado no editor do jogo (engrenagem). So altera este item. */
    private void configBtn(final Btn b) {
        final ArrayList<String> names = new ArrayList<>();
        final ArrayList<Runnable> acts = new ArrayList<>();
        if (b.t.equals("look")) {
            names.add("Tecla que prende/solta a seta"); acts.add(() -> chooseKey(b, true));
            names.add(b.lookHold ? "Modo: SEGURAR (tocar para usar CLIQUE)" : "Modo: CLIQUE (tocar para usar SEGURAR)");
            acts.add(() -> setLookMode(b, !b.lookHold));
        } else if (!b.t.equals("stick")) {
            names.add("Trocar tecla ou botão"); acts.add(() -> chooseKey(b, false));
        }
        names.add("Tamanho maior"); acts.add(() -> { b.s = Math.min(110, b.s + 6); });
        names.add("Tamanho menor"); acts.add(() -> { b.s = Math.max(28, b.s - 6); });
        names.add("Tipo do botão…"); acts.add(() -> chooseType(b));
        names.add("Remover este botão"); acts.add(() -> { int i = btns.indexOf(b); if (i >= 0) btns.remove(i); });
        names.add("(Atrasos e sensibilidade: ⚙ do mesmo controle no app)"); acts.add(() -> { });
        dlg("Configurar: " + b.l, names.toArray(new String[0]), (d, w) -> { acts.get(w).run(); if (editor != null) editor.invalidate(); });
    }

    private void setLookMode(Btn b, boolean hold) {
        try {
            JSONObject v = b.vs != null ? b.vs : new JSONObject();
            v.put("mode", hold ? "hold" : "click");
            b.vs = v; b.lookHold = hold;
            toast(hold ? "Vista: SEGURAR a tecla inverte a seta enquanto apertada." : "Vista: CLIQUE alterna presa/solta.");
        } catch (Exception e) { toast("Nao consegui mudar o modo."); }
    }

    private void setView(boolean on) { setView(on, false); }

    private void setView(boolean on, boolean quiet) {
        viewOn = on;
        if (capture instanceof Cap) {
            Cap c = (Cap) capture;
            if (on) c.requestPointerCapture(); else { c.releasePointerCapture(); c.stopAim(); }
        }
        if (bView != null) bView.setText(on ? "🖱 Soltar seta" : "🖱 Prender seta");
        if (!quiet) toast(on ? "Seta presa: o mouse move a câmera" : "Seta solta: clique nos ícones");
    }

    private void saveVis() {
        try {
            JSONObject o = new JSONObject(getSharedPreferences("nx", 0).getString("map", "{}"));
            o.put("vis", vis);
            getSharedPreferences("nx", 0).edit().putString("map", o.toString()).apply();
        } catch (Exception e) { }
    }

    private float[] pos(Btn b) {
        int[] s = scr();
        float px = Float.isNaN(b.tx) ? b.x : b.tx, py = Float.isNaN(b.ty) ? b.y : b.ty;
        return new float[]{px / 100f * s[0], py / 100f * s[1]};
    }

    /** Aplica debounce e atraso de ativacao por tecla e entao executa a acao. */
    private void act(final int i, final boolean down) {
        final Btn b = btns.get(i);
        long now = android.os.SystemClock.uptimeMillis();
        if (down && b.debOn && DelayPolicy.blocked(b.lastAct, now, b.debMs)) return;
        if (down) b.lastAct = now;
        int d = DelayPolicy.activationMs(b.actOn, b.actMs);
        if (d > 0) h.postDelayed(() -> doAct(i, down), d); else doAct(i, down);
    }

    private void doAct(final int i, boolean down) {
        if (i >= btns.size()) return;
        final Btn b = btns.get(i);
        final int id = 1 + i;
        float[] p = pos(b);
        final float px = p[0], py = p[1];
        final int hold = DelayPolicy.holdMs(b.holdOn, b.holdMs);
        final int rep = DelayPolicy.repeatMs(b.repOn, b.repMs);
        switch (b.t) {
            case "toggle":
                if (down) { if (b.held) inj.up(id); else inj.down(id, px, py); b.held = !b.held; }
                break;
            case "turbo":
                if (down && !b.turbo) {
                    b.turbo = true;
                    b.loop = new Runnable() {
                        @Override public void run() {
                            if (!b.turbo) return;
                            inj.down(id, px, py);
                            h.postDelayed(() -> inj.up(id), Math.max(1, Math.min(35, rep / 2)));
                            h.postDelayed(this, rep);
                        }
                    };
                    h.post(b.loop);
                } else if (!down) {
                    b.turbo = false;
                    if (b.loop != null) h.removeCallbacks(b.loop);
                    inj.up(id);
                }
                break;
            default:
                if (down) {
                    inj.down(id, px, py);
                    if (hold > 0) h.postDelayed(() -> inj.up(id), hold);
                } else if (hold <= 0) {
                    inj.up(id);
                }
        }
    }

    private void stick(int i) {
        Btn b = btns.get(i);
        int id = 1 + i;
        float dx = (b.sr ? 1 : 0) - (b.sl ? 1 : 0), dy = (b.sd ? 1 : 0) - (b.su ? 1 : 0);
        int[] s = scr();
        float cx = b.x / 100f * s[0], cy = b.y / 100f * s[1];
        if (dx == 0 && dy == 0) { inj.up(id); b.held = false; return; }
        float len = (float) Math.hypot(dx, dy), r = dp(b.s) * 0.9f;
        float x = cx + dx / len * r, y = cy + dy / len * r;
        if (!b.held) inj.down(id, cx, cy);
        inj.move(id, x, y);
        b.held = true;
    }

    private void resetAll() {
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            b.turbo = false;
            if (b.loop != null) h.removeCallbacks(b.loop);
            b.held = false; b.su = b.sd = b.sl = b.sr = false;
        }
        h.removeCallbacksAndMessages(null);
        for (int i = 0; i <= btns.size(); i++) inj.up(i);
    }

    private void addTouch() {
        removeTouch();
        int[] s = scr();
        for (int i = 0; i < btns.size(); i++) {
            final int idx = i;
            Btn b = btns.get(i);
            if (!b.v) continue;
            int size = Math.round(dp(b.s) * 1.1f);
            TextView v = tv(b.l, 0xAA8B5CF6, size / 2f / getResources().getDisplayMetrics().density);
            v.setTextSize(11);
            v.setPadding(0, 0, 0, 0);
            if (!vis) v.setAlpha(0.03f);
            v.setOnTouchListener((view, e) -> {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) act(idx, true);
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) act(idx, false);
                return true;
            });
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START;
            p.x = Math.round(b.x / 100f * s[0] - size / 2f);
            p.y = Math.round(b.y / 100f * s[1] - size / 2f);
            if (addWin(v, p)) tviews.add(v);
        }
    }

    private void removeTouch() {
        for (View v : tviews) { try { wm.removeView(v); } catch (Throwable t) { } }
        tviews.clear();
    }

    private static final String[] MB_NAMES = {"Mouse Esq", "Mouse Dir", "Mouse Meio", "Mouse Lat 1", "Mouse Lat 2"};
    private static final int[] MB_BITS = {1, 2, 4, 8, 16};

    class Cap extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int last = 0;
        private boolean holdActive = false, holdPrev = true;
        private VistaMath.Params aimParams = new VistaMath.Params();
        private final AimController ctl = new AimController(new AimController.Sink() {
            @Override public void down(int id, float x, float y) { inj.down(id, x, y); }
            @Override public void move(int id, float x, float y) { inj.move(id, x, y); }
            @Override public void up(int id) { inj.up(id); }
        });
        private final Runnable idle = () -> ctl.stop();

        Cap(Context c) { super(c); setFocusable(true); setFocusableInTouchMode(true); }

        @Override public void onWindowFocusChanged(boolean f) {
            super.onWindowFocusChanged(f);
            if (f) { if (viewOn) requestPointerCapture(); }
            else releaseAll();            // sem foco o Android nao entrega mais o "soltar": nada pode ficar preso
        }

        /** O Android tirou ou devolveu a captura do ponteiro: solta a mira e os botoes do mouse que estavam apertados. */
        @Override public void onPointerCaptureChanged(boolean has) {
            super.onPointerCaptureChanged(has);
            if (has) return;
            ctl.stop(); removeCallbacks(idle);
            for (int i = 0; i < MB_NAMES.length; i++) if ((last & MB_BITS[i]) != 0) press(MB_NAMES[i], false);
            last = 0;
        }

        @Override protected void onDraw(Canvas c) { if (vis) drawBtns(c, p, 60); }
        @Override protected void onDetachedFromWindow() {
            releaseAll(); removeCallbacks(idle); super.onDetachedFromWindow();
        }

        private void releaseAll() {
            ctl.stop(); removeCallbacks(idle); last = 0;
            if (holdActive) {                 // estava no modo "segurar": volta ao estado anterior da seta
                holdActive = false; viewOn = holdPrev;
                if (bView != null) bView.setText(viewOn ? "🖱 Soltar seta" : "🖱 Prender seta");
            }
            resetAll();
        }

        private void stopAim() { ctl.stop(); removeCallbacks(idle); }

        private boolean has(String n) {
            for (Btn b : btns) {
                if (b.t.equals("stick") ? (n.equals(b.ku) || n.equals(b.kd) || n.equals(b.kl) || n.equals(b.kr)) : b.k.equals(n)) return true;
            }
            return false;
        }

        private void press(String n, boolean down) {
            for (int i = 0; i < btns.size(); i++) {
                Btn b = btns.get(i);
                if (b.t.equals("stick")) {
                    boolean hit = false;
                    if (n.equals(b.ku)) { b.su = down; hit = true; }
                    if (n.equals(b.kd)) { b.sd = down; hit = true; }
                    if (n.equals(b.kl)) { b.sl = down; hit = true; }
                    if (n.equals(b.kr)) { b.sr = down; hit = true; }
                    if (hit) stick(i);
                } else if (b.t.equals("look")) {
                    if (!b.k.equals(n)) continue;
                    if (b.lookHold) {         // segurar: inverte enquanto a tecla estiver apertada, solta = volta ao anterior
                        if (down && !holdActive) { holdActive = true; holdPrev = viewOn; setView(!viewOn, true); }
                        else if (!down && holdActive) { holdActive = false; setView(holdPrev, true); }
                    } else if (down) setView(!viewOn);
                } else if (b.k.equals(n)) act(i, down);
            }
        }

        @Override public boolean onKeyDown(int kc, KeyEvent e) {
            String n = keyName(kc);
            if (n == null || !has(n)) return false;
            if (e.getRepeatCount() == 0) press(n, true);
            return true;
        }

        @Override public boolean onKeyUp(int kc, KeyEvent e) {
            String n = keyName(kc);
            if (n == null || !has(n)) return false;
            press(n, false);
            return true;
        }

        /** Le o centro, o raio e os ajustes da Vista (so quando um novo toque virtual vai comecar). */
        private void refreshAim() {
            int[] s = scr();
            float cx = 0.72f * s[0], cy = 0.46f * s[1];
            VistaMath.Params vp = new VistaMath.Params();
            for (Btn b : btns) if (b.k.equals("Mouse Mover") || b.t.equals("look")) { cx = b.x / 100f * s[0]; cy = b.y / 100f * s[1]; vp = b.vp; }
            ctl.setAnchor(cx, cy, Math.min(s[0], s[1]) * 0.2f);
            aimParams = vp;
        }

        private void aim(float dx, float dy) {
            if (!ctl.active()) refreshAim();
            ctl.onDelta(dx, dy, aimParams);
            removeCallbacks(idle); postDelayed(idle, 140);
        }

        @Override public boolean onCapturedPointerEvent(MotionEvent e) {
            int bs = e.getButtonState(), ch = bs ^ last;
            for (int i = 0; i < MB_NAMES.length; i++) if ((ch & MB_BITS[i]) != 0) press(MB_NAMES[i], (bs & MB_BITS[i]) != 0);
            last = bs;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_HOVER_MOVE) {
                // Com ponteiro capturado cada amostra e um deslocamento relativo. O Android junta varias amostras
                // num evento so quando o app demora; somar o historico evita perder movimento.
                float sx = e.getX(), sy = e.getY();
                for (int i = 0, n = e.getHistorySize(); i < n; i++) { sx += e.getHistoricalX(i); sy += e.getHistoricalY(i); }
                aim(sx, sy);
            }
            if (a == MotionEvent.ACTION_SCROLL) {
                final String n = e.getAxisValue(MotionEvent.AXIS_VSCROLL) > 0 ? "Scroll ↑" : "Scroll ↓";
                press(n, true); postDelayed(() -> press(n, false), 70);
            }
            return true;
        }
    }

    // ---- editor das teclas por cima do jogo ----
    private void startEdit() {
        removeCapture();
        editor = new Edt(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        if (!addWin(editor, p)) { editor = null; if (!suspended) addCapture(); return; }
        editor.requestFocus();
    }

    private void closeEdit() {
        awaitTarget = null;
        int before = btns.size();
        btns.removeIf(b -> b.k.equals("?"));
        if (before != btns.size()) toast((before - btns.size()) + " botao(oes) sem tecla escolhida nao foi(ram) salvo(s).");
        persist();
        try { wm.removeView(editor); } catch (Throwable t) { }
        editor = null;
        if (!suspended) addCapture();
    }

    class Edt extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int sel = -1;
        private long lastUp = 0;
        private float ux, uy, lx, ly;
        private boolean moved, swallow;

        Edt(Context c) { super(c); setFocusable(true); setFocusableInTouchMode(true); }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(0x66000000);
            drawBtns(c, p, 170);
            int[] s = scr();
            p.setTextAlign(Paint.Align.CENTER);
            for (Btn b : btns) if (b.v && !Float.isNaN(b.tx)) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFEC4899); p.setTextSize(dp(22));
                c.drawText("⌖", b.tx / 100f * s[0], b.ty / 100f * s[1] + dp(7), p);
            }
            if (sel >= 0 && sel < btns.size()) {
                Btn b = btns.get(sel);
                p.setStyle(Paint.Style.STROKE); p.setColor(0xFFEC4899); p.setStrokeWidth(dp(3));
                c.drawCircle(b.x / 100f * s[0], b.y / 100f * s[1], dp(b.s) * 0.62f, p);
                // engrenagem (configurar) e X (remover) ao lado do item selecionado
                float[] g = badge(b, true), xx = badge(b, false);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFF59E0B); c.drawCircle(g[0], g[1], dp(15), p);
                p.setColor(0xFFEF4444); c.drawCircle(xx[0], xx[1], dp(15), p);
                p.setColor(0xFFFFFFFF); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(dp(17));
                c.drawText("⚙", g[0], g[1] + dp(6), p);
                c.drawText("✕", xx[0], xx[1] + dp(6), p);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF8B5CF6);
            c.drawRoundRect(s[0] - dp(130), dp(8), s[0] - dp(8), dp(52), dp(12), dp(12), p);
            p.setColor(0xFFFFFFFF); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(dp(15));
            c.drawText("✓ Salvar", s[0] - dp(69), dp(36), p);
            p.setTextAlign(Paint.Align.LEFT); p.setTextSize(dp(13));
            c.drawText(awaitTarget != null ? "Toque onde fica o botão do jogo (alvo)"
                    : "Toque 2x numa área vazia: nova tecla  ·  toque numa tecla: ⚙ configurar / ✕ remover", dp(16), dp(36), p);
        }

        /** Posicao da engrenagem (gear=true) ou do X ao lado do item selecionado, sempre dentro da tela. */
        private float[] badge(Btn b, boolean gear) {
            int[] s = scr();
            float cx = b.x / 100f * s[0], cy = b.y / 100f * s[1], r = dp(b.s) * 0.62f;
            float x = cx + (gear ? 1 : -1) * r * 0.8f, y = cy - r * 0.8f;
            return new float[]{Math.max(dp(16), Math.min(s[0] - dp(16), x)), Math.max(dp(60), Math.min(s[1] - dp(16), y))};
        }

        private int hitIndex(float x, float y) {
            int[] s = scr();
            for (int i = btns.size() - 1; i >= 0; i--) {
                Btn b = btns.get(i);
                if (Math.hypot(x - b.x / 100f * s[0], y - b.y / 100f * s[1]) < dp(b.s) * 0.7f) return i;
            }
            return -1;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int[] s = scr();
            float x = e.getX(), y = e.getY();
            if (swallow) {                                   // gesto que comecou numa engrenagem / X
                int am = e.getActionMasked();
                if (am == MotionEvent.ACTION_UP || am == MotionEvent.ACTION_CANCEL) swallow = false;
                return true;
            }
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (x > s[0] - dp(130) && y < dp(56)) { closeEdit(); return true; }
                    if (awaitTarget != null) {
                        awaitTarget.tx = x / s[0] * 100f; awaitTarget.ty = y / s[1] * 100f;
                        awaitTarget = null; invalidate(); return true;
                    }
                    if (sel >= 0 && sel < btns.size()) {
                        Btn cur = btns.get(sel);
                        float[] g = badge(cur, true), xx = badge(cur, false);
                        if (Math.hypot(x - g[0], y - g[1]) < dp(22)) { swallow = true; configBtn(cur); invalidate(); return true; }
                        if (Math.hypot(x - xx[0], y - xx[1]) < dp(22)) { swallow = true; btns.remove(sel); sel = -1; invalidate(); return true; }
                    }
                    sel = hitIndex(x, y); moved = false; lx = x; ly = y;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (sel >= 0) {
                        if (Math.hypot(x - lx, y - ly) > dp(8)) moved = true;
                        if (moved) {
                            Btn b = btns.get(sel);
                            b.x = Math.max(2, Math.min(98, x / s[0] * 100f));
                            b.y = Math.max(4, Math.min(96, y / s[1] * 100f));
                        }
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    if (!moved) {
                        long now = android.os.SystemClock.uptimeMillis();
                        if (now - lastUp < 350 && Math.hypot(x - ux, y - uy) < dp(40)) {
                            lastUp = 0;
                            if (sel >= 0) chooseType(btns.get(sel));
                            else {
                                Btn nb = new Btn();
                                nb.l = "Tecla"; nb.k = "?"; nb.x = x / s[0] * 100f; nb.y = y / s[1] * 100f; nb.s = 44;
                                btns.add(nb); sel = btns.size() - 1;
                                chooseType(nb);
                            }
                        } else { lastUp = now; ux = x; uy = y; }
                    }
                    break;
            }
            invalidate();
            return true;
        }

        @Override public boolean onKeyDown(int kc, KeyEvent e) {
            String n = keyName(kc);
            if (sel >= 0 && sel < btns.size() && n != null && !btns.get(sel).t.equals("stick")) {
                btns.get(sel).k = n; invalidate(); return true;
            }
            return false;
        }
    }
}
