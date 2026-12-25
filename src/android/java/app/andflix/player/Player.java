package app.andflix.player;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import com.termux.x11.MainActivity;

/** The embedded Termux:X11 screen that shows Chrome. */
public class Player {
    public static void open(Activity from) {
        new Display(from).apply();
        from.startActivity(new Intent(Intent.ACTION_MAIN).setClass(from, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        from.overridePendingTransition(0, 0);
        from.startForegroundService(new Intent(from, PlayerService.class));
    }

    public static void close(Context context) {
        context.stopService(new Intent(context, PlayerService.class));
        MainActivity player = MainActivity.getFocusedOrAnyInstance();
        if (player != null) player.finishAndRemoveTask();
    }
}
