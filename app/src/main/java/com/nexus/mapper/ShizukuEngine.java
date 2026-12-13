package com.nexus.mapper;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Parcel;
import org.json.JSONArray;
import org.json.JSONObject;
import rikka.shizuku.Shizuku;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Motor Shizuku do NEXUS: estado real da autorizacao, servico de shell (ShellService)
 * e lista segura de comandos. Nada fora da lista e executado. Nada aqui e root.
 */
final class ShizukuEngine {
    static final String PKG = "moe.shizuku.privileged.api";

    /** Unicos comandos permitidos (todos leem informacao ou sao reversiveis). */
    private static final Pattern[] ALLOW = {
            Pattern.compile("^id$"),
            Pattern.compile("^getprop [A-Za-z0-9_.]+$"),
            Pattern.compile("^cat /proc/(stat|meminfo)$"),
            Pattern.compile("^wm (size|density)$"),
            Pattern.compile("^wm size ([0-9]{3,4}x[0-9]{3,4}|reset)$"),
            Pattern.compile("^wm density ([0-9]{2,3}|reset)$"),
            Pattern.compile("^cmd game (mode|list-modes) [A-Za-z0-9_.]+$"),
            Pattern.compile("^cmd game set --mode (standard|performance|battery) [A-Za-z0-9_.]+$"),
            Pattern.compile("^am kill-all$"),
            Pattern.compile("^settings (get|delete) system (min_refresh_rate|peak_refresh_rate)$"),
            Pattern.compile("^settings put system (min_refresh_rate|peak_refresh_rate) [0-9]{2,3}(\\.[0-9])?$")
    };

    private static final ArrayList<String[]> LOG = new ArrayList<>();
    private static volatile IBinder shell;
    private static volatile CountDownLatch latch;
    private static Shizuku.UserServiceArgs args;

    private static final ServiceConnection CONN = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            shell = b;
            CountDownLatch l = latch;
            if (l != null) l.countDown();
        }

        @Override public void onServiceDisconnected(ComponentName n) {
            shell = null;
            add("(serviço desconectado)", -4, "o Shizuku encerrou a conexão; tente novamente");
        }
    };

    private ShizukuEngine() { }

    /** notinstalled | notstarted | needperm | denied | ok | unavailable */
    static String state(Context c) {
        try {
            try {
                c.getPackageManager().getPackageInfo(PKG, 0);
            } catch (PackageManager.NameNotFoundException e) {
                return "notinstalled";
            }
            if (Shizuku.isPreV11()) return "unavailable";
            if (!Shizuku.pingBinder()) return "notstarted";
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return "ok";
            return Shizuku.shouldShowRequestPermissionRationale() ? "denied" : "needperm";
        } catch (Throwable t) {
            return "unavailable";
        }
    }

    private static synchronized boolean ensure(Context c) {
        IBinder b = shell;
        if (b != null && b.pingBinder()) return true;
        try {
            latch = new CountDownLatch(1);
            args = new Shizuku.UserServiceArgs(new ComponentName(c.getPackageName(), ShellService.class.getName()))
                    .processNameSuffix("nexus_shell").tag("com.nexus.mapper.shell").daemon(false).version(2);
            Shizuku.bindUserService(args, CONN);
            return latch.await(4, TimeUnit.SECONDS) && shell != null;
        } catch (Throwable t) {
            add("(conectar)", -4, t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
            return false;
        }
    }

    static synchronized void disconnect() {
        try {
            if (args != null) Shizuku.unbindUserService(args, CONN, true);
        } catch (Throwable t) { /* ignora */ }
        shell = null;
        add("(desconectar)", 0, "serviço de shell encerrado pelo usuário");
    }

    static boolean allowed(String cmd) {
        if (cmd == null) return false;
        for (Pattern p : ALLOW) if (p.matcher(cmd).matches()) return true;
        return false;
    }

    private static JSONObject res(boolean ok, int code, String out) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", ok);
            o.put("code", code);
            o.put("out", out == null ? "" : out);
        } catch (Exception e) { /* ignora */ }
        return o;
    }

    /** Executa um comando da lista segura. Chamar sempre fora da thread principal. */
    static synchronized JSONObject exec(Context c, String cmd) {
        try {
            if (!allowed(cmd)) {
                add(String.valueOf(cmd), -2, "bloqueado: fora da lista segura");
                return res(false, -2, "Comando bloqueado: fora da lista segura do NEXUS.");
            }
            if (!"ok".equals(state(c))) return res(false, -3, "Shizuku não autorizado.");
            if (!ensure(c)) {
                add(cmd, -4, "serviço de shell indisponível");
                return res(false, -4, "Não consegui conectar ao serviço do Shizuku.");
            }
            Parcel d = Parcel.obtain();
            Parcel r = Parcel.obtain();
            try {
                d.writeInterfaceToken(ShellService.DESCRIPTOR);
                d.writeString(cmd);
                shell.transact(ShellService.TRANSACTION_EXEC, d, r, 0);
                r.readException();
                String out = r.readString();
                int code = r.readInt();
                add(cmd, code, out);
                return res(code == 0, code, out);
            } finally {
                d.recycle();
                r.recycle();
            }
        } catch (Throwable t) {
            add(String.valueOf(cmd), -5, String.valueOf(t.getMessage()));
            return res(false, -5, "Erro: " + t.getMessage());
        }
    }

    private static synchronized void add(String cmd, int code, String out) {
        String first = out == null ? "" : out.trim();
        int nl = first.indexOf('\n');
        if (nl > 0) first = first.substring(0, nl);
        if (first.length() > 120) first = first.substring(0, 120);
        String t = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        LOG.add(new String[]{t, cmd, String.valueOf(code), first});
        while (LOG.size() > 60) LOG.remove(0);
    }

    static synchronized String logJson() {
        JSONArray a = new JSONArray();
        for (String[] e : LOG) {
            JSONArray row = new JSONArray();
            for (String s : e) row.put(s);
            a.put(row);
        }
        return a.toString();
    }
}
