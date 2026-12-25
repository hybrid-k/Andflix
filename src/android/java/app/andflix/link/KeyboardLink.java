package app.andflix.link;

import android.content.Context;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import app.andflix.player.LoadingCover;
import app.andflix.player.Page;
import com.termux.x11.MainActivity;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Exchanges one-letter codes with the extension through debian/keyboard-host. */
public class KeyboardLink extends Link {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean wanted;
    private static volatile OutputStream extension;
    private static volatile boolean extensionsAwaited;

    public KeyboardLink(Context context) { super(context, "keyboard"); }

    public static boolean isWanted() { return wanted; }

    /** Netflix pauses while the player is out of sight. */
    public static void setVisible(boolean visible) {
        send(visible ? 'v' : 'h');
    }

    /** Opens the list of extensions, or does so as soon as Chrome has started. */
    public static void showExtensions() { extensionsAwaited = !send('e'); }

    public static void goBack() { send('b'); }

    public static void goHome() { send('m'); }

    private static boolean send(char code) {
        OutputStream out = extension;
        if (out == null) return false;
        try {
            out.write(code);
            return true;
        } catch (IOException e) {
            extension = null;
            return false;
        }
    }

    @Override void serve(LocalSocket socket) throws IOException {
        extension = socket.getOutputStream();
        if (extensionsAwaited) showExtensions();
        InputStream in = socket.getInputStream();
        for (int code; (code = in.read()) >= 0; ) handle(code);
    }

    private static void handle(int code) {
        switch (code) {
            case '1': show(true); break;
            case '0': show(false); break;
            case Page.FIRST: case Page.NETFLIX: case Page.OTHER: Page.set((char) code); break;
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
