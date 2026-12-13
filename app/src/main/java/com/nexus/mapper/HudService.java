package com.nexus.mapper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import org.json.JSONObject;

/** HUD flutuante com metricas reais. Arraste pra mover, toque pra recolher, notificacao fecha. */
public class HudService extends Service {
    static boolean running = false;
    private WindowManager wm;
    private TextView tv;
    private WindowManager.LayoutParams lp;
    private HandlerThread ht;
    private Handler bg;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean cpu = true, ram = true, temp = true, hz = true, collapsed = false;
    private int opacity = 85;
    private String last = "";

    @Override public IBinder onBind(Intent i) { return null; }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void cfg(String json) {
        try {
            JSONObject o = new JSONObject(json);
            cpu = o.optBoolean("cpu", true);
            ram = o.optBoolean("ram", true);
            temp = o.optBoolean("temp", true);
            hz = o.optBoolean("hz", true);
            opacity = Math.max(20, Math.min(100, o.optInt("op", 85)));
        } catch (Exception e) { /* mantem o que tinha */ }
        if (tv != null) tv.setAlpha(opacity / 100f);
    }

    @Override
    public int onStartCommand(Intent in, int flags, int id) {
        if (in != null && "STOP".equals(in.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (in != null && in.getStringExtra("cfg") != null) cfg(in.getStringExtra("cfg"));
        if (running) return START_NOT_STICKY;

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("nxhud", "NEXUS HUD", NotificationManager.IMPORTANCE_LOW));
        Intent stop = new Intent(this, HudService.class).setAction("STOP");
        PendingIntent pi = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, "nxhud").setContentTitle("NEXUS HUD ligado")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Fechar HUD", pi).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(2, n);

        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        tv = new TextView(this);
        tv.setTextColor(0xFFEAF1FF);
        tv.setTextSize(12);
        tv.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xCC050A18);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), 0xFF2F7BFF);
        tv.setBackground(g);
        tv.setAlpha(opacity / 100f);
        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = dp(8);
        lp.y = dp(40);
        tv.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy;
            int ox, oy;
            boolean mv;

            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX(); sy = e.getRawY(); ox = lp.x; oy = lp.y; mv = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) mv = true;
                        if (mv) {
                            lp.x = ox - (int) dx;
                            lp.y = oy + (int) dy;
                            wm.updateViewLayout(tv, lp);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (!mv) { collapsed = !collapsed; tv.setText(collapsed ? "●" : last); }
                        return true;
                }
                return false;
            }
        });
        wm.addView(tv, lp);
        running = true;
        ht = new HandlerThread("nexus-hud");
        ht.start();
        bg = new Handler(ht.getLooper());
        bg.post(loop);
        return START_NOT_STICKY;
    }

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            try {
                boolean needCpu = cpu && "ok".equals(ShizukuEngine.state(HudService.this));
                JSONObject m = Metrics.sample(HudService.this, needCpu);
                StringBuilder sb = new StringBuilder();
                if (cpu) {
                    double v = m.optDouble("cpu", -1);
                    sb.append("CPU ").append(v < 0 ? "—" : Math.round(v) + "%").append('\n');
                }
                if (ram) {
                    double t = m.optDouble("memT", 0), a = m.optDouble("memA", 0);
                    sb.append("RAM ").append(t > 0 ? Math.round(100.0 * (t - a) / t) + "%" : "—").append('\n');
                }
                if (temp) {
                    double v = m.optDouble("temp", -1);
                    sb.append("TEMP ").append(v < 0 ? "—" : Math.round(v) + "°C").append('\n');
                }
                if (hz) sb.append("TELA ").append(Math.round(m.optDouble("hz", 0))).append(" Hz (taxa da tela)");
                if (hz) sb.append('\n').append("FPS DO JOGO: indisponivel");
                last = sb.toString().trim();
                ui.post(() -> { if (tv != null && !collapsed) tv.setText(last); });
            } catch (Throwable t) { /* tenta no proximo ciclo */ }
            if (running && bg != null) bg.postDelayed(this, 1000);
        }
    };

    @Override
    public void onDestroy() {
        running = false;
        if (bg != null) bg.removeCallbacksAndMessages(null);
        if (ht != null) ht.quitSafely();
        try { if (tv != null) wm.removeView(tv); } catch (Throwable t) { /* ignora */ }
        super.onDestroy();
    }
}
