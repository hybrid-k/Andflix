package app.andflix.link;

import android.content.Context;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import app.andflix.browse.BrowseActivity;
import app.andflix.player.LoadingCover;
import app.andflix.player.Page;
import app.andflix.settings.Feature;
import com.termux.x11.MainActivity;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.json.JSONObject;

/** Exchanges one-letter codes with the extension through debian/keyboard-host. What to play and the sign-in follow theirs as a line of text. */
public class KeyboardLink extends Link {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean wanted;
    private static volatile OutputStream extension;
    private static volatile String awaited;
    private static volatile String preparation;

    private final Context context;

    public KeyboardLink(Context context) {
        super(context, "keyboard");
        this.context = context;
    }

    public static boolean isWanted() { return wanted; }

    /** Netflix pauses while the player is out of sight. */
    public static void setVisible(boolean visible) {
        send(visible ? "v" : "h");
    }

    /** Turns the extensions in Chrome on or off, as chosen in the settings. */
    public static void applyFeatures(Context context) {
        PowerLink.wake();
        send(features(context));
    }

    /** Plays a title, signed in with the cookies of the menus. */
    public static void play(String title, String session) {
        preparation = null;
        sendWhenReady(line(Map.of("open", "video", "title", title, "session", session)));
    }

    /** Lets Chrome open Netflix behind the menus and load the beginning of these titles, so that they start sooner. */
    public static void prepare(String session, String titles) {
        String message = line(Map.of("open", "waiting", "session", session, "titles", titles));
        if (message.equals(preparation)) return;
        preparation = message;
        PowerLink.wake();
        send(message);
    }

    private static String features(Context context) {
        Map<String, Object> message = Feature.choices(context);
        message.put("open", "features");
        return line(message);
    }

    private static String line(Map<String, ?> message) { return "p" + new JSONObject(message) + "\n"; }

    /** Asks for the cookies that Chrome is signed in with. */
    public static void askForSession() { sendWhenReady("s"); }

    /** Closes the page, so that nothing keeps running behind the menus. */
    public static void closePage() {
        awaited = null;
        send("m");
    }

    /** Kept until Chrome shows a page, because the extension may restart and lose it. */
    private static void sendWhenReady(String message) {
        awaited = message;
        send(message);
    }

    private static void send(String message) {
        OutputStream out = extension;
        if (out == null) return;
        try {
            out.write(message.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            extension = null;
        }
    }

    @Override void serve(LocalSocket socket) throws IOException {
        extension = socket.getOutputStream();
        for (String message : new String[] {features(context), awaited, preparation}) if (message != null) send(message);
        InputStream in = new BufferedInputStream(socket.getInputStream());
        for (int code; (code = in.read()) >= 0; ) {
            if (code == 's') useSession(line(in));
            else handle(code);
        }
    }

    private static String line(InputStream in) throws IOException {
        StringBuilder line = new StringBuilder();
        for (int letter; (letter = in.read()) >= 0 && letter != '\n'; ) line.append((char) letter);
        return line.toString();
    }

    private static void useSession(String session) {
        awaited = null;
        MAIN.post(() -> BrowseActivity.useSession(session));
    }

    private static void handle(int code) {
        switch (code) {
            case '1': show(true); break;
            case '0': show(false); break;
            case Page.NOTHING: case Page.MENUS: case Page.VIDEO: case Page.NETFLIX: showPage((char) code); break;
            case 'r': showReady(); break;
            default: break;
        }
    }

    private static void showReady() {
        if (!PowerLink.isVisible()) setVisible(false); // the page is new and does not know yet
        MAIN.post(LoadingCover::hide);
    }

    private static void showPage(char page) {
        if (page != Page.NOTHING) awaited = null;
        Page.set(page);
    }

    private static void show(boolean show) {
        wanted = show;
        MAIN.post(() -> {
            MainActivity player = MainActivity.getFocusedOrAnyInstance();
            if (player != null && player.getLorieView() != null) player.getLorieView().setKeyboardVisible(show);
        });
    }
}
