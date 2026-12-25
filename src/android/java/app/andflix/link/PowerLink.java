package app.andflix.link;

import android.content.Context;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import app.andflix.mode.ChrootRest;
import app.andflix.mode.ProotRest;
import app.andflix.mode.Rest;
import app.andflix.player.LoadingCover;
import app.andflix.player.Page;
import app.andflix.player.Player;
import java.io.IOException;

/** Rests Chrome while the player is out of sight. Connected for as long as Chrome runs. */
public class PowerLink extends Link {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int MAX_CLOSING_MS = 10_000;
    private static final int STEP_MS = 100;

    private static volatile Rest rest;
    private static volatile boolean visible;
    private static volatile boolean closing;

    private final Context context;

    public PowerLink(Context context) {
        super(context, "power");
        this.context = context;
    }

    public static boolean isRunning() { return rest != null && !closing; }

    public static void setVisible(boolean now) {
        visible = now;
        Rest current = rest;
        if (current != null) current.setVisible(now);
    }

    /** Closes Chrome however it was started, even if root was allowed or taken away since. Returns false if it was not running. */
    public static boolean shutDown() {
        Rest current = rest;
        if (current == null) return false;
        closing = true;
        current.shutDown();
        awaitClosed();
        closing = false;
        return true;
    }

    public static void awaitClosed() {
        for (int i = 0; closing && rest != null && i < MAX_CLOSING_MS / STEP_MS; i++) SystemClock.sleep(STEP_MS);
    }

    @Override void serve(LocalSocket socket) throws IOException {
        boolean root = socket.getPeerCredentials().getUid() != Process.myUid();
        rest = root ? new ChrootRest(socket) : new ProotRest(context);
        try {
            rest.setVisible(visible);
            while (socket.getInputStream().read() >= 0) Log.d("Andflix", "power");
        } finally {
            rest = null;
            MAIN.post(this::closed);
        }
    }

    private void closed() {
        LoadingCover.reset();
        Page.set(Page.FIRST);
        Player.close(context);
    }
}
