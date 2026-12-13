package com.nexus.mapper;

import android.os.IBinder;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import org.lsposed.hiddenapibypass.HiddenApiBypass;
import rikka.shizuku.ShizukuBinderWrapper;
import rikka.shizuku.SystemServiceHelper;
import java.lang.reflect.Method;
import java.util.ArrayList;

/** Injeta toques multitouch no sistema usando a permissao do Shizuku (shell). */
final class Injector {
    private Object im;
    private Method inject;
    private final ArrayList<Integer> order = new ArrayList<>();
    private final SparseArray<float[]> pos = new SparseArray<>();
    private long downTime;
    private volatile String lastError = "";
    String lastError() { return lastError; }

    boolean init() {
        try {
            HiddenApiBypass.addHiddenApiExemptions("L");
            IBinder b = new ShizukuBinderWrapper(SystemServiceHelper.getSystemService("input"));
            Class<?> iface = Class.forName("android.hardware.input.IInputManager");
            Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
            im = stub.getMethod("asInterface", IBinder.class).invoke(null, b);
            for (Method m : iface.getMethods()) {
                if (m.getName().equals("injectInputEvent") && m.getParameterTypes().length == 2) { inject = m; break; }
            }
            if (inject == null) { lastError = "IInputManager.injectInputEvent não encontrado"; return false; }
            lastError = ""; return true;
        } catch (Throwable t) { lastError = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()); return false; }
    }

    private void send(int action) {
        int n = order.size();
        MotionEvent.PointerProperties[] pp = new MotionEvent.PointerProperties[n];
        MotionEvent.PointerCoords[] pc = new MotionEvent.PointerCoords[n];
        for (int i = 0; i < n; i++) {
            int id = order.get(i);
            pp[i] = new MotionEvent.PointerProperties();
            pp[i].id = id;
            pp[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            pc[i] = new MotionEvent.PointerCoords();
            float[] p = pos.get(id);
            pc[i].x = p[0]; pc[i].y = p[1]; pc[i].pressure = 1f; pc[i].size = 1f;
        }
        MotionEvent e = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, n, pp, pc,
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        try {
            Object result = inject.invoke(im, (InputEvent) e, 0);
            if (result instanceof Boolean && !((Boolean) result)) lastError = "Android recusou o evento de entrada";
            else lastError = "";
        } catch (Throwable t) { lastError = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()); }
        finally { e.recycle(); }
    }

    synchronized void down(int id, float x, float y) {
        if (pos.get(id) != null || inject == null) return;
        boolean first = order.isEmpty();
        if (first) downTime = SystemClock.uptimeMillis();
        order.add(id);
        pos.put(id, new float[]{x, y});
        int idx = order.size() - 1;
        send(first ? MotionEvent.ACTION_DOWN : (MotionEvent.ACTION_POINTER_DOWN | (idx << 8)));
    }

    synchronized void move(int id, float x, float y) {
        float[] p = pos.get(id);
        if (p == null || inject == null) return;
        p[0] = x; p[1] = y;
        send(MotionEvent.ACTION_MOVE);
    }

    synchronized void up(int id) {
        int idx = order.indexOf(id);
        if (idx < 0 || inject == null) return;
        send(order.size() == 1 ? MotionEvent.ACTION_UP : (MotionEvent.ACTION_POINTER_UP | (idx << 8)));
        order.remove(idx);
        pos.remove(id);
    }
}
