package app.andflix.player;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowManager;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import com.termux.x11.MainActivity;

/** Adds the app's own behaviour to the embedded player from outside, so its code stays unchanged. */
public class PlayerHooks implements Application.ActivityLifecycleCallbacks {
    private static final int REFRESH_RATE = 60;

    // onActivityCreated would be too early: the player has not built its window yet.
    @Override public void onActivityStarted(Activity activity) {
        if (!(activity instanceof MainActivity)) return;
        MainActivity player = (MainActivity) activity;
        setVisible(true);
        if (BackKey.isAttached(player)) return;
        BackKey.attach(player);
        limitRefreshRate(player);
        HomeButton.attach(player);
        LoadingCover.show(player);
        closeUnwantedKeyboard(player);
    }

    @Override public void onActivityStopped(Activity activity) {
        if (!(activity instanceof MainActivity)) return;
        if (Page.isOther()) KeyboardLink.goHome();
        setVisible(false);
    }

    private static void setVisible(boolean visible) {
        PowerLink.setVisible(visible);
        KeyboardLink.setVisible(visible);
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

    @Override public void onActivityCreated(Activity activity, Bundle state) { }
    @Override public void onActivityResumed(Activity activity) { }
    @Override public void onActivityPaused(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
    @Override public void onActivityDestroyed(Activity activity) { }
}
