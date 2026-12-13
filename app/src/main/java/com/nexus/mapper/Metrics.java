package com.nexus.mapper;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.BatteryManager;
import org.json.JSONObject;

/** Metricas reais do aparelho. O que nao puder ser lido volta como -1 (a tela mostra "indisponivel"). */
final class Metrics {
    private static long pTotal = -1, pIdle = -1;

    private Metrics() { }

    static synchronized JSONObject sample(Context c, boolean withCpu) {
        JSONObject o = new JSONObject();
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            o.put("memT", mi.totalMem);
            o.put("memA", mi.availMem);

            double temp = -1;
            Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int t = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
                if (t != Integer.MIN_VALUE) temp = t / 10.0;
            }
            o.put("temp", temp);

            DisplayManager dm = (DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE);
            o.put("hz", dm.getDisplay(0).getRefreshRate());

            double cpu = -1;
            if (withCpu) {
                JSONObject r = ShizukuEngine.exec(c, "cat /proc/stat");
                if (r.optBoolean("ok")) cpu = parseCpu(r.optString("out"));
            }
            o.put("cpu", cpu);
        } catch (Exception e) { /* devolve o que deu */ }
        return o;
    }

    /** Uso de CPU (%) entre duas leituras de /proc/stat. A primeira leitura devolve -1. */
    private static double parseCpu(String out) {
        try {
            String line = out.split("\n")[0].trim();
            if (!line.startsWith("cpu")) return -1;
            String[] f = line.split("\\s+");
            long total = 0;
            for (int i = 1; i <= 8 && i < f.length; i++) total += Long.parseLong(f[i]);
            long idle = Long.parseLong(f[4]) + (f.length > 5 ? Long.parseLong(f[5]) : 0);
            double r = -1;
            if (pTotal >= 0 && total > pTotal) {
                r = 100.0 * (1.0 - (double) (idle - pIdle) / (double) (total - pTotal));
                r = Math.max(0, Math.min(100, r));
            }
            pTotal = total;
            pIdle = idle;
            return r;
        } catch (Exception e) {
            return -1;
        }
    }
}
