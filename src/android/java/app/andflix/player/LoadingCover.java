package app.andflix.player;

import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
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

    static void show(MainActivity player) {
        if (ready) return;
        LinearLayout box = new LinearLayout(player);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.BLACK);
        box.setClickable(true);
        box.addView(Spinner.create(player));
        player.addContentView(box, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        cover = box;
        screen = player.getLorieView();
        MAIN.postDelayed(() -> { if (cover == box) hide(); }, GIVE_UP_MS);
    }

    public static void hide() {
        if (!ready) Log.i("Andflix", "Netflix is visible");
        ready = true;
        for (int delay : HIDE_POINTER_MS) MAIN.postDelayed(LoadingCover::nudgePointer, delay);
        if (cover != null) cover.setVisibility(View.GONE);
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
