package com.nexus.mapper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.InputDevice;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private WebView web;
    private String injectProbe = null;

    private static final int SHIZUKU_REQUEST_CODE = 1001;

    private final Shizuku.OnRequestPermissionResultListener permissionResultListener =
            (requestCode, grantResult) -> {
                if (requestCode != SHIZUKU_REQUEST_CODE) return;
                injectProbe = null;
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    toast("Permissão do Shizuku concedida ao NEXUS Mapper.");
                } else {
                    toast("Permissão do Shizuku não foi concedida. Confira em Aplicativos autorizados.");
                }
                notifyShizukuChanged();
            };

    private SharedPreferences prefs() { return getSharedPreferences("nx", Context.MODE_PRIVATE); }

    private void toast(String m) { runOnUiThread(() -> Toast.makeText(MainActivity.this, m, Toast.LENGTH_LONG).show()); }

    /** Ponte entre a interface (HTML) e o Android. Cada metodo devolve texto simples ou JSON. */
    class Bridge {
        // ---------- Shizuku ----------
        @JavascriptInterface public String shizukuState() { return ShizukuEngine.state(MainActivity.this); }

        @JavascriptInterface public void shizukuAsk() {
            runOnUiThread(() -> {
                try {
                    String st = ShizukuEngine.state(MainActivity.this);
                    if (st.equals("needperm")) {
                        Shizuku.requestPermission(SHIZUKU_REQUEST_CODE);
                    } else if (st.equals("notinstalled")) {
                        Toast.makeText(MainActivity.this, "Instale o app Shizuku primeiro.", Toast.LENGTH_LONG).show();
                    } else {
                        Intent i = getPackageManager().getLaunchIntentForPackage(ShizukuEngine.PKG);
                        if (i != null) startActivity(i);
                    }
                } catch (Throwable t) {
                    Toast.makeText(MainActivity.this, "Shizuku: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface public String shizukuExec(String cmd) { return ShizukuEngine.exec(MainActivity.this, cmd).toString(); }

        @JavascriptInterface public String shizukuLog() { return ShizukuEngine.logJson(); }

        @JavascriptInterface public void shizukuDisconnect() { ShizukuEngine.disconnect(); }

        @JavascriptInterface public String injectState() {
            if (!"ok".equals(ShizukuEngine.state(MainActivity.this))) return "perm";
            if (injectProbe == null) injectProbe = new Injector().init() ? "ok" : "err";
            return injectProbe;
        }

        // ---------- permissoes ----------
        @JavascriptInterface public String overlay() { return Settings.canDrawOverlays(MainActivity.this) ? "ok" : "off"; }

        @JavascriptInterface public void overlayAsk() {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                } catch (Throwable t) {
                    Toast.makeText(MainActivity.this, "Abra Configuracoes > Apps > NEXUS Mapper > Sobrepor a outros apps.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface public String notif() {
            if (Build.VERSION.SDK_INT < 33) return "ok";
            return checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED ? "ok" : "off";
        }

        @JavascriptInterface public void notifAsk() {
            if (Build.VERSION.SDK_INT >= 33) runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7));
        }

        // ---------- mapa de teclas (perfil ativo) ----------
        @JavascriptInterface public void saveMap(String j) { prefs().edit().putString("map", j).apply(); }

        @JavascriptInterface public String getMap() { return prefs().getString("map", ""); }

        @JavascriptInterface public long mapRev() { return prefs().getLong("rev", 0); }

        @JavascriptInterface public boolean running() { return OverlayService.running; }

        /** ok | overlay | shizuku | engine */
        @JavascriptInterface public String start(String pkg) {
            if (!Settings.canDrawOverlays(MainActivity.this)) return "overlay";
            if (!"ok".equals(ShizukuEngine.state(MainActivity.this))) return "shizuku";
            if (!"ok".equals(injectState())) return "engine";
            runOnUiThread(() -> {
                startForegroundService(new Intent(MainActivity.this, OverlayService.class));
                if (pkg != null && !pkg.isEmpty()) {
                    Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                    if (i != null) startActivity(i);
                    else Toast.makeText(MainActivity.this, "App do jogo não encontrado: " + pkg, Toast.LENGTH_LONG).show();
                }
            });
            return "ok";
        }

        @JavascriptInterface public void stop() { runOnUiThread(() -> stopService(new Intent(MainActivity.this, OverlayService.class))); }

        // ---------- HUD e metricas ----------
        @JavascriptInterface public String hudStart(String cfg) {
            if (!Settings.canDrawOverlays(MainActivity.this)) return "overlay";
            runOnUiThread(() -> startForegroundService(new Intent(MainActivity.this, HudService.class).putExtra("cfg", cfg)));
            return "ok";
        }

        @JavascriptInterface public void hudStop() { runOnUiThread(() -> stopService(new Intent(MainActivity.this, HudService.class))); }

        @JavascriptInterface public boolean hudOn() { return HudService.running; }

        @JavascriptInterface public String metrics() {
            return Metrics.sample(MainActivity.this, "ok".equals(ShizukuEngine.state(MainActivity.this))).toString();
        }

        // ---------- dispositivo ----------
        @JavascriptInterface public String device() {
            JSONObject o = new JSONObject();
            try {
                DisplayMetrics dm = new DisplayMetrics();
                getWindowManager().getDefaultDisplay().getRealMetrics(dm);
                o.put("w", dm.widthPixels);
                o.put("h", dm.heightPixels);
                o.put("dpi", dm.densityDpi);
                o.put("land", getResources().getConfiguration().orientation == 2);
                o.put("sdk", Build.VERSION.SDK_INT);
                o.put("rel", Build.VERSION.RELEASE);
                o.put("man", Build.MANUFACTURER);
                o.put("model", Build.MODEL);
                JSONArray kbd = new JSONArray(), mouse = new JSONArray();
                for (int id : InputDevice.getDeviceIds()) {
                    InputDevice d = InputDevice.getDevice(id);
                    if (d == null || d.isVirtual()) continue;
                    int s = d.getSources();
                    if ((s & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
                            && d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) kbd.put(d.getName());
                    if ((s & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) mouse.put(d.getName());
                }
                o.put("kbd", kbd);
                o.put("mouse", mouse);
            } catch (Exception e) { /* devolve o que deu */ }
            return o.toString();
        }

        /** Taxas de atualizacao que a tela deste aparelho realmente suporta. */
        @JavascriptInterface public String refreshRates() {
            java.util.TreeSet<Integer> set = new java.util.TreeSet<>();
            try {
                for (android.view.Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) set.add(Math.round(m.getRefreshRate()));
            } catch (Throwable t) { /* devolve o que deu */ }
            JSONArray a = new JSONArray();
            for (int v : set) a.put(v);
            return a.toString();
        }

        /** Limpa processos em segundo plano (am kill-all) e devolve a RAM livre medida antes e depois. */
        @JavascriptInterface public String freeRam() {
            JSONObject o = new JSONObject();
            try {
                JSONObject b = Metrics.sample(MainActivity.this, false);
                JSONObject r = ShizukuEngine.exec(MainActivity.this, "am kill-all");
                try { Thread.sleep(1500); } catch (InterruptedException e) { /* segue */ }
                JSONObject a = Metrics.sample(MainActivity.this, false);
                o.put("before", b.optLong("memA"));
                o.put("after", a.optLong("memA"));
                o.put("ok", r.optBoolean("ok"));
                o.put("out", r.optString("out"));
            } catch (Exception e) { /* devolve o que deu */ }
            return o.toString();
        }

        @JavascriptInterface public String version() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "?"; }
        }

        // ---------- utilidades ----------
        @JavascriptInterface public void share(String text, String title) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, title));
            });
        }

        @JavascriptInterface public void vibrate(int ms) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(ms, 200)), VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Throwable t) { /* ignora */ }
        }

        @JavascriptInterface public void toast(String m) { MainActivity.this.toast(m); }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFF050A18);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                notifyShizukuChanged();
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        Shizuku.addRequestPermissionResultListener(permissionResultListener);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void notifyShizukuChanged() {
        runOnUiThread(() -> {
            if (web != null) {
                web.evaluateJavascript(
                        "if (window.nexusShizukuChanged) window.nexusShizukuChanged();",
                        null
                );
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        notifyShizukuChanged();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionResultListener);
        ShizukuEngine.disconnect();
        if (web != null) {
            web.removeJavascriptInterface("Android");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.nexusBack ? window.nexusBack() : false", v -> {
            if (!"true".equals(v)) super.onBackPressed();
        });
    }
}
