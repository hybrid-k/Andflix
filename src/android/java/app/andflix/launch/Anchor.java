package app.andflix.launch;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/** An empty screen that stays hidden below the others. Android ends an app that is swiped away unless another of its screens is left. */
public class Anchor extends Activity {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int DROP_MS = 1000; // Android's animation from one screen to the next would stop for it

    private static Anchor current;
    private static Activity shown;

    public static void lift() {
        shown = null;
        if (current != null) current.finish();
    }

    private static void dropSoon() {
        MAIN.removeCallbacksAndMessages(null);
        MAIN.postDelayed(Anchor::drop, DROP_MS);
    }

    private static void drop() {
        if (shown == null || current != null) return;
        Intent anchor = new Intent(shown, Anchor.class).addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT);
        shown.startActivity(anchor, ActivityOptions.makeTaskLaunchBehind().toBundle());
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        current = this;
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (current != this) return;
        current = null;
        dropSoon();
    }

    /** Android also removes hidden screens when others are opened, so the app drops a new one whenever it is shown without. */
    public static class Hooks implements Application.ActivityLifecycleCallbacks {
        @Override public void onActivityResumed(Activity activity) {
            if (activity instanceof LaunchActivity || activity instanceof Anchor) return;
            shown = activity;
            dropSoon();
        }

        @Override public void onActivityPaused(Activity activity) { if (shown == activity) shown = null; }

        @Override public void onActivityCreated(Activity activity, Bundle state) { }
        @Override public void onActivityStarted(Activity activity) { }
        @Override public void onActivityStopped(Activity activity) { }
        @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
        @Override public void onActivityDestroyed(Activity activity) { }
    }
}
