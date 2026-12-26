package app.andflix.player;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.widget.LinearLayout;
import com.termux.x11.LorieView;
import com.termux.x11.MainActivity;

/** Hides the player behind the launch screen's spinner until Netflix has drawn something. Main thread only. */
public class LoadingCover {
    private static final int GIVE_UP_MS = 40_000;
    private static final int[] HIDE_POINTER_MS = {0, 1500};
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static boolean ready;
    private static View cover;
    private static LorieView screen;

    public static View create(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.BLACK);
        box.setClickable(true);
        box.addView(Spinner.create(context));
        return box;
    }

    static void show(MainActivity player) {
        if (ready || cover != null && cover.getContext() == player) return;
        View box = create(player);
        player.addContentView(box, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        cover = box;
        screen = player.getLorieView();
        MAIN.postDelayed(() -> { if (cover == box) hide(); }, GIVE_UP_MS);
    }

    public static void hide() {
        if (!ready) Log.i("Andflix", "Netflix is visible");
        ready = true;
        for (int delay : HIDE_POINTER_MS) MAIN.postDelayed(LoadingCover::nudgePointer, delay);
        if (cover != null) ((ViewGroup) cover.getParent()).removeView(cover);
        cover = null;
    }

    public static void reset() { ready = false; }

    // Chrome hides the mouse pointer only after it has moved over the page.
    private static void nudgePointer() {
        if (screen == null) return;
        screen.sendMouseEvent(2, 2, 0, false, false);
        screen.sendMouseEvent(1, 1, 0, false, false);
    }
}
