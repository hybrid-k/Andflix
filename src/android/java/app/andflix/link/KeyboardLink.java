package app.andflix.link;

import android.content.Context;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import app.andflix.player.BackKey;
import app.andflix.player.LoadingCover;
import com.termux.x11.MainActivity;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Exchanges one-letter codes with the extension through debian/keyboard-host. */
public class KeyboardLink extends Link {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean wanted;
    private static volatile OutputStream extension;

    public KeyboardLink(Context context) { super(context, "keyboard"); }

    public static boolean isWanted() { return wanted; }

    /** Netflix pauses while the player is out of sight. */
    public static void setVisible(boolean visible) {
        OutputStream out = extension;
        if (out == null) return;
        try {
            out.write(visible ? 'v' : 'h');
        } catch (IOException e) {
            extension = null;
        }
    }

    @Override void serve(LocalSocket socket) throws IOException {
        extension = socket.getOutputStream();
        InputStream in = socket.getInputStream();
        for (int code; (code = in.read()) >= 0; ) handle(code);
    }

    private static void handle(int code) {
        switch (code) {
            case '1': show(true); break;
            case '0': show(false); break;
            case 'f': BackKey.setFirstPage(true); break;
            case 'n': BackKey.setFirstPage(false); break;
            case 'r': MAIN.post(LoadingCover::hide); break;
            default: break;
        }
    }

    private static void show(boolean show) {
        wanted = show;
        MAIN.post(() -> {
            MainActivity player = MainActivity.getFocusedOrAnyInstance();
            if (player != null && player.getLorieView() != null) player.getLorieView().setKeyboardVisible(show);
        });
    }
}
