package com.nexus.mapper;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Shizuku UserService. This class is instantiated by Shizuku in its shell/root
 * process; it is not an Android manifest Service.
 */
public class ShellService extends Binder {
    public static final String DESCRIPTOR = "com.nexus.mapper.IShellService";
    public static final int TRANSACTION_EXEC = IBinder.FIRST_CALL_TRANSACTION;

    public ShellService() {
        attachInterface(null, DESCRIPTOR);
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
            throws RemoteException {
        if (code == INTERFACE_TRANSACTION) {
            reply.writeString(DESCRIPTOR);
            return true;
        }
        if (code != TRANSACTION_EXEC) return super.onTransact(code, data, reply, flags);

        data.enforceInterface(DESCRIPTOR);
        String command = data.readString();
        String output = "";
        int exitCode = 1;

        try {
            Process process = new ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true)
                    .start();
            StringBuilder result = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) result.append(line).append('\n');
            }
            exitCode = process.waitFor();
            output = result.toString();
        } catch (Exception e) {
            output = "Falha no serviço Shizuku: " + e.getMessage();
        }

        reply.writeNoException();
        reply.writeString(output);
        reply.writeInt(exitCode);
        return true;
    }
}
