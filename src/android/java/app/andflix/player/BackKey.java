package app.andflix.player;

import android.provider.Settings;
import android.view.KeyEvent;
import android.view.Window;
import com.termux.x11.LorieView;
import com.termux.x11.MainActivity;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * Android's Back button leads from the video to the menus.
 * During the video the Back swipe does nothing, because it is too easy to trigger while touching the screen.
 */
public class BackKey {
    private static final int ALT = 57;
    private static final int LEFT = 21;
    private static final int SWIPES = 2;

    static boolean isAttached(MainActivity player) { return Proxy.isProxyClass(player.getWindow().getCallback().getClass()); }

    static void attach(MainActivity player) {
        Window.Callback original = player.getWindow().getCallback();
        player.getWindow().setCallback((Window.Callback) Proxy.newProxyInstance(BackKey.class.getClassLoader(),
                new Class<?>[] {Window.Callback.class}, (proxy, method, args) -> {
            if (method.getName().equals("dispatchKeyEvent") && handle(player, (KeyEvent) args[0])) return true;
            try {
                return method.invoke(original, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }));
    }

    private static boolean handle(MainActivity player, KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
        if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled() && (!Page.isVideo() || !isSwipe(player))) goBack(player);
        return true;
    }

    private static boolean isSwipe(MainActivity player) {
        return Settings.Secure.getInt(player.getContentResolver(), "navigation_mode", 0) == SWIPES;
    }

    private static void goBack(MainActivity player) {
        if (!Page.isNetflix()) { Player.leave(); return; }
        LorieView screen = player.getLorieView();
        screen.sendKeyEvent(0, ALT, true);
        screen.sendKeyEvent(0, LEFT, true);
        screen.sendKeyEvent(0, LEFT, false);
        screen.sendKeyEvent(0, ALT, false);
    }
}
