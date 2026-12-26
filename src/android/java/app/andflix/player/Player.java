package app.andflix.player;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import app.andflix.browse.BrowseActivity;
import app.andflix.link.KeyboardLink;
import com.termux.x11.MainActivity;

/** The embedded Termux:X11 screen that shows Chrome. It lies on top of the menus, in the same task. */
public class Player {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION;

    public static void open(Activity from) {
        new Display(from).apply();
        from.startActivity(new Intent(Intent.ACTION_MAIN).setClass(from, MainActivity.class).addFlags(FLAGS));
    }

    public static void openMenus(Context from) { from.startActivity(new Intent(from, BrowseActivity.class).addFlags(FLAGS)); }

    /** Keeps Chrome running while the app is out of sight. That takes a notification, so it is left out if Android would ask for permission. */
    public static void keepRunning(Activity from) {
        if (!wouldAsk(from)) from.startForegroundService(new Intent(from, PlayerService.class));
    }

    private static boolean wouldAsk(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false;
        String permission = Manifest.permission.POST_NOTIFICATIONS;
        return activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED && !activity.shouldShowRequestPermissionRationale(permission);
    }

    /** Goes back to the menus and closes the page in Chrome. */
    static void leave() {
        Page.reset();
        KeyboardLink.closePage();
        MAIN.post(() -> {
            MainActivity player = MainActivity.getFocusedOrAnyInstance();
            if (player != null && player.hasWindowFocus()) openMenus(player);
        });
    }

    public static void close(Context context) {
        context.stopService(new Intent(context, PlayerService.class));
        MainActivity player = MainActivity.getFocusedOrAnyInstance();
        if (player != null) player.finish();
    }
}
