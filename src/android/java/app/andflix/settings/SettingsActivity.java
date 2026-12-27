package app.andflix.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager.LayoutParams;
import app.andflix.browse.BrowseActivity;
import app.andflix.debian.Action;
import app.andflix.debian.Result;
import app.andflix.debian.Runner;
import app.andflix.launch.Anchor;
import app.andflix.launch.LaunchActivity;
import app.andflix.launch.Notice;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import app.andflix.player.LoadingCover;

/** Opened with the button that menus.js adds to Netflix's menus. */
public class SettingsActivity extends Activity {
    private static final String GITHUB = "github.com/hybrid-k/Andflix";

    public static void open(Activity from) { from.startActivity(new Intent(from, SettingsActivity.class)); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(LayoutParams.FLAG_FULLSCREEN);
        getWindow().setNavigationBarColor(SettingsList.BACKGROUND);
        SettingsList list = new SettingsList(this, "Settings", this::finish);
        list.section("Playback");
        for (Feature feature : Feature.values()) {
            list.toggle(feature.title, feature.text, feature.isOn(this), on -> turn(feature, on));
        }
        list.section("App");
        list.button("Turn off", "Closes Chrome and the app. Andflix does this by itself 30 minutes after you leave it.", this::turnOff);
        list.button("Delete all data", "Deletes Debian, Chrome and your Netflix sign-in.", this::confirmRemove);
        list.section("About");
        list.button("GitHub", GITHUB, this::openGitHub);
        list.text("Version", version());
        setContentView(list.view());
    }

    private void turn(Feature feature, boolean on) {
        feature.turn(this, on);
        KeyboardLink.applyFeatures(this);
    }

    private void turnOff() {
        setContentView(LoadingCover.create(this));
        BrowseActivity.close();
        Anchor.lift();
        new Thread(() -> {
            String outcome = isTurnedOff() ? Action.STOP.done : "Could not turn off";
            runOnUiThread(() -> {
                Notice.show(this, outcome);
                finishAndRemoveTask();
            });
        }).start();
    }

    private boolean isTurnedOff() {
        if (PowerLink.shutDown()) return !PowerLink.isRunning();
        return new Runner(getApplicationContext(), Action.STOP).run().status == Result.Status.OK;
    }

    private void confirmRemove() {
        AlertDialog question = new AlertDialog.Builder(this)
                .setMessage("Delete Debian, Chrome and your Netflix sign-in?\nThis cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> remove())
                .setNegativeButton("Cancel", null)
                .show();
        for (int button : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE}) {
            question.getButton(button).setTextColor(Color.WHITE);
        }
    }

    private void remove() {
        LaunchActivity.removeAll(this);
        finish();
    }

    private void openGitHub() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://" + GITHUB)));
        } catch (ActivityNotFoundException e) {
            Notice.show(this, "No browser");
        }
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new AssertionError(e);
        }
    }
}
