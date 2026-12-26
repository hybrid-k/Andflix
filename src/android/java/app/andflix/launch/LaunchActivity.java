package app.andflix.launch;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ShortcutManager;
import android.os.Bundle;
import app.andflix.browse.BrowseActivity;
import app.andflix.debian.Action;
import app.andflix.debian.Result;
import app.andflix.debian.Runner;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import app.andflix.player.Page;
import app.andflix.player.Player;

/** Starts Chrome and hands over to the menus or the player. Shows text only for the one-time setup and for problems. */
public class LaunchActivity extends Activity {
    private static final String PLAYER = "app.andflix.PLAYER";
    private static final String REMOVE = "app.andflix.REMOVE";

    private LaunchScreen screen;
    private boolean busy;
    private boolean displayed;

    /** Shows what Chrome plays, and starts Chrome first if it was turned off meanwhile. */
    public static void openPlayer(Activity from) {
        if (PowerLink.isRunning()) Player.open(from);
        else open(from, PLAYER);
    }

    /** Deletes Debian, Chrome and the sign-in. */
    public static void removeAll(Activity from) { open(from, REMOVE); }

    private static void open(Activity from, String action) { from.startActivity(new Intent(action).setClass(from, LaunchActivity.class)); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (PowerLink.isRunning() && !isFor(REMOVE)) {
            openScreen();
            finish();
            return;
        }
        getSystemService(ShortcutManager.class).removeAllDynamicShortcuts(); // Andflix 1.1 had its settings there
        screen = new LaunchScreen(this);
        begin();
    }

    @Override protected void onNewIntent(Intent intent) {
        setIntent(intent);
        if (!busy) begin();
        else if (displayed) openScreen();
    }

    private boolean isFor(String action) { return action.equals(getIntent().getAction()); }

    private void begin() { run(isFor(REMOVE) ? Action.REMOVE : Action.START); }

    private void openScreen() {
        if (isFor(PLAYER) || Page.isOpen()) Player.open(this);
        else Player.openMenus(this);
    }

    private void display() {
        displayed = true;
        Player.keepRunning(this);
        openScreen();
    }

    private void run(Action action) {
        busy = true;
        displayed = false;
        screen.working(action.title);
        Runner runner = new Runner(this, action);
        runner.onText(text -> runOnUiThread(() -> screen.working(action.title + "\n\n" + text)));
        runner.onDisplay(() -> runOnUiThread(this::display));
        new Thread(() -> {
            if (action == Action.REMOVE) PowerLink.shutDown();
            else PowerLink.awaitClosed();
            Result result = runner.run();
            runOnUiThread(() -> finished(action, result));
        }).start();
        if (action == Action.REMOVE) BrowseActivity.signOut();
        else if (!isFor(PLAYER)) BrowseActivity.startOver();
    }

    private void finished(Action action, Result result) {
        busy = false;
        if (isDestroyed()) return;
        switch (result.status) {
            case OK: succeeded(action); break;
            case NOT_SET_UP: askSetup(); break;
            default: screen.ask("Something went wrong.\n\n" + result.text, "Try again", () -> run(action), "Close", this::giveUp);
        }
    }

    private void giveUp() {
        KeyboardLink.closePage();
        finish();
    }

    private void succeeded(Action action) {
        if (action.done != null) Notice.show(this, action.done);
        finish();
    }

    private void askSetup() {
        screen.ask("One-time setup\n\nDebian and Chrome will be downloaded from their official servers.\n"
                + "This needs 2.5 GB of free space and uses about 1.5 GB afterwards.",
                "Set up", () -> run(Action.SETUP), "Cancel", this::finish);
    }
}
