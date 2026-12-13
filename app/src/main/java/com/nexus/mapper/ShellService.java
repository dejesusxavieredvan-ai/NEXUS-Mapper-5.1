package com.nexus.mapper;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Shizuku UserService. Runs only commands filtered by ShizukuEngine. */
public class ShellService extends Binder {
    public static final String DESCRIPTOR = "com.nexus.mapper.IShellService";
    public static final int TRANSACTION_EXEC = IBinder.FIRST_CALL_TRANSACTION;
    private static final long COMMAND_TIMEOUT_MS = 8000L;
    private static final int MAX_OUTPUT_BYTES = 32768;

    public ShellService() { attachInterface(null, DESCRIPTOR); }

    @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == INTERFACE_TRANSACTION) { reply.writeString(DESCRIPTOR); return true; }
        if (code != TRANSACTION_EXEC) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(DESCRIPTOR);
        String command = data.readString();
        String output = "";
        int exitCode = 1;
        Process process = null;
        try {
            if (command == null || command.length() > 512) throw new IllegalArgumentException("Comando vazio ou muito longo.");
            process = new ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start();
            final Process running = process;
            final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            Thread reader = new Thread(() -> {
                try (InputStream in = running.getInputStream()) {
                    byte[] chunk = new byte[2048]; int n;
                    while ((n = in.read(chunk)) != -1) {
                        synchronized (buffer) {
                            int room = MAX_OUTPUT_BYTES - buffer.size();
                            if (room > 0) buffer.write(chunk, 0, Math.min(room, n));
                        }
                    }
                } catch (Exception ignored) { }
            }, "NEXUS-ShellOutput");
            reader.setDaemon(true); reader.start();
            if (!process.waitFor(COMMAND_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                process.destroy();
                if (!process.waitFor(300, TimeUnit.MILLISECONDS)) process.destroyForcibly();
                exitCode = 124; output = "Tempo limite excedido (8 s); comando encerrado.";
            } else {
                exitCode = process.exitValue();
                reader.join(500);
                synchronized (buffer) { output = buffer.toString(StandardCharsets.UTF_8.name()); }
                if (output.length() >= MAX_OUTPUT_BYTES) output += "\n[saída truncada]";
            }
        } catch (Exception e) {
            output = "Falha no serviço Shizuku: " + e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage());
            exitCode = 125;
        } finally { if (process != null && process.isAlive()) process.destroyForcibly(); }
        reply.writeNoException(); reply.writeString(output); reply.writeInt(exitCode); return true;
    }
}
