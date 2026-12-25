package app.andflix.launch;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import app.andflix.debian.Action;
import app.andflix.debian.Result;
import app.andflix.debian.Runner;
import app.andflix.link.PowerLink;
import app.andflix.mode.Mode;

/**
 * "Turn off" in the long-press menu. Has no window, so nothing but the toast is seen.
 * Android may hide toasts of closed apps, so this one waits a moment for the result before it closes.
 */
public class TurnOffActivity extends Activity {
    private static final int MAX_WAIT_MS = 3000;

    private volatile String outcome = Action.STOP.title;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Context app = getApplicationContext();
        Thread work = new Thread(() -> outcome = turnOff(app) ? Action.STOP.done : "Could not turn off");
        work.start();
        try {
            work.join(MAX_WAIT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Notice.show(app, outcome);
        finish();
    }

    private static boolean turnOff(Context app) {
        if (PowerLink.shutDown()) return !PowerLink.isRunning();
        Result result = new Runner(app, Mode.hasSu() ? Mode.CHROOT : Mode.PROOT, Action.STOP).run();
        if (result.status == Result.Status.ROOT_DENIED) result = new Runner(app, Mode.PROOT, Action.STOP).run();
        return result.status == Result.Status.OK;
    }
}
