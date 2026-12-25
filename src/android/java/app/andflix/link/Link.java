package app.andflix.link;

import android.content.Context;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Process;
import android.util.Log;
import java.io.IOException;

/** A local socket that programs inside Debian connect to, one at a time. */
abstract class Link {
    private static final int ROOT = 0;
    private static final String TAG = "Andflix";

    private final String address;
    private final String name;

    Link(Context context, String name) {
        address = context.getPackageName() + "." + name;
        this.name = name;
    }

    public void start() { new Thread(this::listen, name).start(); }

    abstract void serve(LocalSocket socket) throws IOException;

    private void listen() {
        try {
            LocalServerSocket server = new LocalServerSocket(address);
            while (true) accept(server);
        } catch (IOException e) {
            Log.w(TAG, name + " link is not available", e);
        }
    }

    private void accept(LocalServerSocket server) {
        try (LocalSocket socket = server.accept()) {
            int uid = socket.getPeerCredentials().getUid();
            if (uid == ROOT || uid == Process.myUid()) serve(socket);
        } catch (IOException e) {
            Log.d(TAG, name + " link closed: " + e.getMessage());
        }
    }
}
