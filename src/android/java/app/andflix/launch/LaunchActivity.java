package app.andflix.launch;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import app.andflix.debian.Action;
import app.andflix.debian.Result;
import app.andflix.debian.Runner;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import app.andflix.mode.Mode;
import app.andflix.player.Player;

/** Starts Chrome and hands over to the player. Shows text only for the one-time setup and for problems. */
public class LaunchActivity extends Activity {
    private static final String MAGISK = "com.topjohnwu.magisk";
    private static final String NO_ROOT = "noRoot";

    private LaunchScreen screen;
    private Mode mode;
    private boolean busy;
    private Runnable back = this::finish;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Shortcuts.wantsExtensions(getIntent())) KeyboardLink.showExtensions();
        if (PowerLink.isRunning() && Shortcuts.actionOf(getIntent()) == Action.START) {
            Player.open(this);
            finish();
            return;
        }
        screen = new LaunchScreen(this);
        Shortcuts.publish(this);
        Environment.choose(this);
    }

    void begin(Mode mode) {
        this.mode = mode;
        handle(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        if (Shortcuts.wantsExtensions(intent)) KeyboardLink.showExtensions();
        handle(intent);
    }

    @Override public void onBackPressed() { back.run(); }

    private void handle(Intent intent) {
        if (mode == null) return;
        Action action = Shortcuts.actionOf(intent);
        if (busy) return;
        if (action == Action.REMOVE) confirmRemove();
        else run(action);
    }

    void run(Action action) {
        busy = true;
        back = this::finish;
        screen.working(action.title);
        Runner runner = new Runner(this, mode, action);
        runner.onText(text -> runOnUiThread(() -> screen.working(action.title + "\n\n" + text)));
        runner.onDisplay(() -> runOnUiThread(() -> Player.open(this)));
        new Thread(() -> {
            if (action == Action.REMOVE) PowerLink.shutDown();
            else PowerLink.awaitClosed();
            Result result = runner.run();
            runOnUiThread(() -> finished(action, result));
        }).start();
    }

    private void finished(Action action, Result result) {
        busy = false;
        if (isDestroyed()) return;
        switch (result.status) {
            case OK: succeeded(action); break;
            case ROOT_DENIED: rootDenied(action); break;
            case NOT_SET_UP: askSetup(); break;
            default: screen.ask("Something went wrong.\n\n" + result.text, "Try again", () -> run(action), "Close", this::finish);
        }
    }

    private void succeeded(Action action) {
        if (action.done != null) Notice.show(this, action.done);
        finish();
    }

    void rootDenied(Action action) {
        if (getPreferences(MODE_PRIVATE).getBoolean(NO_ROOT, false)) { withoutRoot(action); return; }
        Intent magisk = getPackageManager().getLaunchIntentForPackage(MAGISK);
        String text = "This device is rooted, and Andflix starts faster with root.\n"
                + "Allow Andflix in your root app (Magisk: Superuser tab, then +), and try again.";
        screen.ask(text, magisk != null ? "Open Magisk" : "Try again", () -> {
            if (magisk == null) { run(action); return; }
            startActivity(magisk);
            finish();
        }, "Continue without root", () -> {
            getPreferences(MODE_PRIVATE).edit().putBoolean(NO_ROOT, true).apply();
            withoutRoot(action);
        });
    }

    private void withoutRoot(Action action) {
        mode = Mode.PROOT;
        run(action);
    }

    private void askSetup() {
        back = Mode.hasSu() ? this::chooseAgain : this::finish;
        screen.ask("One-time setup\n\nDebian and Chrome will be downloaded from their official servers.\n"
                + "This needs 2.5 GB of free space and uses about 1.5 GB afterwards.",
                "Set up", () -> run(Action.SETUP), "Cancel", back);
    }

    private void chooseAgain() {
        back = this::finish;
        getPreferences(MODE_PRIVATE).edit().remove(NO_ROOT).apply();
        screen.ask("Andflix starts faster with root.", "Use root", () -> {
            mode = Mode.CHROOT;
            run(Action.START);
        }, "Continue without root", this::declineRoot);
    }

    private void declineRoot() {
        getPreferences(MODE_PRIVATE).edit().putBoolean(NO_ROOT, true).apply();
        withoutRoot(Action.START);
    }

    private void confirmRemove() {
        screen.ask("Delete Debian, Chrome, and your Netflix sign-in?\nThis cannot be undone.",
                "Delete", () -> run(Action.REMOVE), "Cancel", this::finish);
    }
}
