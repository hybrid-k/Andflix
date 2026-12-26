package app.andflix.player;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Choreographer;
import android.view.InputDevice;
import android.view.WindowInsets;
import android.view.WindowManager;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import com.termux.x11.LorieView;
import com.termux.x11.MainActivity;
import java.lang.reflect.Field;

/** Adds the app's own behaviour to the embedded player from outside, so its code stays unchanged. */
public class PlayerHooks implements Application.ActivityLifecycleCallbacks {
    private static final int REFRESH_RATE = 60;

    // Android brings the player back after it has ended the app, but not Chrome. The menus are below.
    @Override public void onActivityCreated(Activity activity, Bundle state) {
        if (state != null && activity instanceof MainActivity && !PowerLink.isRunning()) activity.finish();
    }

    // onActivityCreated would be too early: the player has not built its window yet.
    @Override public void onActivityStarted(Activity activity) {
        if (!(activity instanceof MainActivity)) return;
        MainActivity player = (MainActivity) activity;
        setVisible(true);
        movePointer(player, hasMouse());
        LoadingCover.show(player);
        if (BackKey.isAttached(player)) return;
        BackKey.attach(player);
        limitRefreshRate(player);
        closeUnwantedKeyboard(player);
    }

    @Override public void onActivityStopped(Activity activity) {
        if (!(activity instanceof MainActivity)) return;
        movePointer((MainActivity) activity, false);
        setVisible(false);
    }

    @Override public void onActivityDestroyed(Activity activity) {
        if (activity instanceof MainActivity) stopConnecting((MainActivity) activity);
    }

    private static void setVisible(boolean visible) {
        PowerLink.setVisible(visible);
        KeyboardLink.setVisible(visible);
    }

    private static boolean hasMouse() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && !device.isVirtual() && device.supportsSource(InputDevice.SOURCE_MOUSE)) return true;
        }
        return false;
    }

    // The player places its mouse pointer again on every frame, even without a mouse.
    private static void movePointer(MainActivity player, boolean on) {
        try {
            Choreographer.FrameCallback placer = (Choreographer.FrameCallback) field(LorieView.class, "cursorPlacer").get(player.getLorieView());
            Choreographer.getInstance().removeFrameCallback(placer);
            if (on && player.getLorieView().isAttachedToWindow()) Choreographer.getInstance().postFrameCallback(placer);
        } catch (ReflectiveOperationException e) {
            Log.d("Andflix", "the pointer keeps moving", e);
        }
    }

    // A closed player would go on looking for its screen four times a second, and stay in memory for that.
    private static void stopConnecting(MainActivity player) {
        try {
            field(MainActivity.class, "connectRetry").set(player, (Runnable) () -> { });
        } catch (ReflectiveOperationException e) {
            Log.d("Andflix", "a closed player keeps connecting", e);
        }
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    // Films have 24 to 60 pictures a second. A faster screen would only use more power.
    private static void limitRefreshRate(MainActivity player) {
        WindowManager.LayoutParams window = player.getWindow().getAttributes();
        window.preferredRefreshRate = REFRESH_RATE;
        player.getWindow().setAttributes(window);
    }

    private static void closeUnwantedKeyboard(MainActivity player) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        player.getWindow().getDecorView().setOnApplyWindowInsetsListener((view, insets) -> {
            if (insets.isVisible(WindowInsets.Type.ime()) && !KeyboardLink.isWanted()) player.getLorieView().setKeyboardVisible(false);
            return view.onApplyWindowInsets(insets);
        });
    }

    @Override public void onActivityResumed(Activity activity) { }
    @Override public void onActivityPaused(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
}
